package io.github.nikwenk.zpltoimage.draw;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.awt.image.DataBufferInt;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Arrays;

import javax.imageio.ImageIO;

import io.github.nikwenk.zpltoimage.RenderOptions;
import io.github.nikwenk.zpltoimage.ZplRenderException;
import io.github.nikwenk.zpltoimage.model.Barcode128;
import io.github.nikwenk.zpltoimage.model.Barcode2of5;
import io.github.nikwenk.zpltoimage.model.Barcode39;
import io.github.nikwenk.zpltoimage.model.BarcodeAztec;
import io.github.nikwenk.zpltoimage.model.BarcodeDatamatrix;
import io.github.nikwenk.zpltoimage.model.BarcodeEan13;
import io.github.nikwenk.zpltoimage.model.BarcodeMaxicode;
import io.github.nikwenk.zpltoimage.model.BarcodePdf417;
import io.github.nikwenk.zpltoimage.model.BarcodeQr;
import io.github.nikwenk.zpltoimage.model.GraphicBox;
import io.github.nikwenk.zpltoimage.model.GraphicCircle;
import io.github.nikwenk.zpltoimage.model.GraphicDiagonalLine;
import io.github.nikwenk.zpltoimage.model.GraphicEllipse;
import io.github.nikwenk.zpltoimage.model.GraphicField;
import io.github.nikwenk.zpltoimage.model.LabelElement;
import io.github.nikwenk.zpltoimage.model.LabelInfo;
import io.github.nikwenk.zpltoimage.model.LabelPosition;
import io.github.nikwenk.zpltoimage.model.TextField;

/**
 * Renders a LabelInfo into a PNG byte array using Java2D.
 *
 * <p>This class owns only the pipeline — canvas setup, ^FR reverse-print compositing,
 * ^PW width handling, label inversion and PNG encoding. The elements themselves are
 * drawn by {@link TextRenderer}, {@link ShapeRenderer} and {@link BarcodeRenderer}.
 *
 * <p>Elements are rasterised with anti-aliasing and only reduced to black and white when
 * the PNG is encoded, so the threshold sees the finished composite rather than each
 * element in isolation.
 */
public final class LabelDrawer {

  /** Alpha at or above which a reverse-print element counts as covering a pixel. */
  private static final int REVERSE_ALPHA_THRESHOLD = 30;

  /** Grey level splitting black from white when producing monochrome output. */
  private static final int MONOCHROME_THRESHOLD = 128;

  /** Grey level below which a pixel counts as content when measuring in autoSize mode. */
  private static final int INK_THRESHOLD = 250;

  /**
   * Whitespace kept past the content in autoSize mode. Not configurable: the rounding to whole
   * centimetres already leaves an arbitrary 0 to 10 mm there, so all this decides is that
   * content never ends up flush against the edge.
   */
  private static final double AUTO_SIZE_MARGIN_MM = 2;

  /** How far past the last field origin the first autoSize canvas reaches, in dots. */
  private static final int AUTO_SIZE_INITIAL_SLACK = 512;

  /**
   * ZPL coordinates stop at 32000 dots. Once the canvas is capped here on both axes, a
   * further doubling paints the identical image, so the growth loop always terminates.
   */
  private static final int AUTO_SIZE_MAX_DOTS = 32000;

  private LabelDrawer() {
  }

  /** Rendered label: the encoded image plus the size it ended up with. */
  public record Rendered(byte[] png, int widthDots, int heightDots) {
  }

  public static Rendered drawAsPng(LabelInfo label, RenderOptions options) throws ZplRenderException {
    if (options.autoSize()) {
      return drawAutoSized(label, options);
    }

    int labelWidth = (int) Math.ceil(options.labelWidthMm() * options.dpmm());
    int imageHeight = (int) Math.ceil(options.labelHeightMm() * options.dpmm());
    // ^PW narrows the printable area; the label itself keeps its configured width.
    int imageWidth = label.printWidth() > 0 ? Math.min(labelWidth, label.printWidth()) : labelWidth;

    BufferedImage canvas = paint(label, options, imageWidth, imageHeight);

    if (imageWidth != labelWidth) {
      // ^PW only says how many dots the printer may use (guide p. 329); it does not move the
      // label home position that ^FO measures from, so the configured width cannot shift content.
      BufferedImage full = newCanvas(labelWidth, imageHeight, true);
      Graphics2D g = full.createGraphics();
      try {
        g.drawImage(canvas, 0, 0, null);
      } finally {
        g.dispose();
      }
      canvas = full;
    }
    if (options.enableInvertedLabels() && label.inverted()) {
      canvas = invert(canvas);
    }

    return new Rendered(encode(canvas, options.grayscaleOutput()), labelWidth, imageHeight);
  }

  /**
   * Sizes the output from how far the label draws past its origin. Rendering onto an oversized
   * canvas and trimming it is pixel-identical to rendering at the final size, so no measuring
   * pass is needed.
   *
   * <p>Only the right and bottom edges are trimmed. ^FO coordinates are absolute, so the empty
   * space above and left of the content is label the printer has to feed: cropping it away
   * would report a size the format does not fit on and move every field off its coordinates.
   *
   * <p>Field origins only bound where an element starts, not how far it reaches, so the
   * canvas grows until a larger one yields the same ink bounds. Since a bigger canvas can
   * only reveal content, equal bounds prove nothing was cut off — whereas "ink stops short
   * of the edge" would not: a gap between two glyphs can land exactly on the boundary.
   *
   * <p>Each axis grows independently, anchored at the last observed ink bound. Growing both
   * in lockstep would square the cost of a label that is merely tall: a 6000-dot column
   * would end up on a gigabyte-sized square canvas before its height converges.
   */
  private static Rendered drawAutoSized(LabelInfo label, RenderOptions options)
      throws ZplRenderException {
    BufferedImage canvas = paintAuto(label, options, AUTO_SIZE_INITIAL_SLACK);
    int[] ink = inkBounds(canvas);

    int slackX = AUTO_SIZE_INITIAL_SLACK;
    int slackY = AUTO_SIZE_INITIAL_SLACK;
    boolean growX = true;
    boolean growY = true;

    while (ink != null && (growX || growY)) {
      if (growX) {
        slackX *= 2;
      }
      if (growY) {
        slackY *= 2;
      }
      int width = Math.max(Math.min(ink[2] + 1 + slackX, AUTO_SIZE_MAX_DOTS), canvas.getWidth());
      int height = Math.max(Math.min(ink[3] + 1 + slackY, AUTO_SIZE_MAX_DOTS), canvas.getHeight());
      if (width == canvas.getWidth() && height == canvas.getHeight()) {
        break;   // capped at the coordinate limit: growing further paints the same image
      }

      BufferedImage grown = paint(label, options, width, height);
      int[] grownInk = inkBounds(grown);

      // A moved min bound means new content appeared somewhere unexpected, so neither
      // axis may settle yet. A max bound touching the edge is clipped by definition.
      boolean revealed = grownInk[0] != ink[0] || grownInk[1] != ink[1];
      growX = revealed || grownInk[2] != ink[2] || grownInk[2] >= width - 1;
      growY = revealed || grownInk[3] != ink[3] || grownInk[3] >= height - 1;
      canvas = grown;
      ink = grownInk;
    }

    // A label whose elements all draw nothing still has to produce an image.
    int centimetre = 10 * options.dpmm();
    if (ink == null) {
      BufferedImage blank = newCanvas(centimetre, centimetre, true);
      return new Rendered(encode(blank, options.grayscaleOutput()), centimetre, centimetre);
    }

    int margin = (int) Math.ceil(AUTO_SIZE_MARGIN_MM * options.dpmm());

    // The rounding surplus falls to the right and bottom, so it never moves content.
    int finalWidth = roundUpTo(ink[2] + 1 + margin, centimetre);
    int finalHeight = roundUpTo(ink[3] + 1 + margin, centimetre);

    BufferedImage out = newCanvas(finalWidth, finalHeight, true);
    Graphics2D g = out.createGraphics();
    try {
      // A larger canvas is clipped by the destination, a smaller one leaves the white fill.
      g.drawImage(canvas, 0, 0, null);
    } finally {
      g.dispose();
    }

    // ^PO turns the whole label rigidly and autoSize has no media size to turn it about, so
    // the trimmed canvas is turned as a unit: the content ends up flush at the bottom right.
    if (options.enableInvertedLabels() && label.inverted()) {
      out = invert(out);
    }

    return new Rendered(encode(out, options.grayscaleOutput()), finalWidth, finalHeight);
  }

  /** Rasterises the label onto a canvas reaching {@code slack} dots past the last origin. */
  private static BufferedImage paintAuto(LabelInfo label, RenderOptions options, int slack) {
    int maxX = 0;
    int maxY = 0;
    for (LabelElement element : label.elements()) {
      LabelPosition p = element.position();
      maxX = Math.max(maxX, p.x());
      maxY = Math.max(maxY, p.y());
    }
    return paint(label, options,
        Math.min(maxX + slack, AUTO_SIZE_MAX_DOTS),
        Math.min(maxY + slack, AUTO_SIZE_MAX_DOTS));
  }

  /** Bounding box {minX, minY, maxX, maxY} of everything darker than the white background. */
  private static int[] inkBounds(BufferedImage img) {
    int[] px = pixels(img);
    int w = img.getWidth();
    int minX = Integer.MAX_VALUE;
    int minY = Integer.MAX_VALUE;
    int maxX = -1;
    int maxY = -1;

    for (int i = 0; i < px.length; i++) {
      if ((px[i] & 0xFF) >= INK_THRESHOLD) {
        continue;
      }
      int x = i % w;
      int y = i / w;
      minX = Math.min(minX, x);
      maxX = Math.max(maxX, x);
      minY = Math.min(minY, y);
      maxY = Math.max(maxY, y);
    }
    return maxX < 0 ? null : new int[] { minX, minY, maxX, maxY };
  }

  private static BufferedImage invert(BufferedImage canvas) {
    BufferedImage out = newCanvas(canvas.getWidth(), canvas.getHeight(), true);
    Graphics2D g = out.createGraphics();
    try {
      g.translate(canvas.getWidth(), canvas.getHeight());
      g.scale(-1, -1);
      g.drawImage(canvas, 0, 0, null);
    } finally {
      g.dispose();
    }
    return out;
  }

  private static int roundUpTo(int value, int step) {
    return (value + step - 1) / step * step;
  }

  /** Rasterises every element onto a fresh canvas of the given size. */
  private static BufferedImage paint(LabelInfo label, RenderOptions options,
      int imageWidth, int imageHeight) {
    BufferedImage canvas = newCanvas(imageWidth, imageHeight, true);
    BufferedImage reverseBuffer = null;
    DrawerState state = new DrawerState();

    for (LabelElement element : label.elements()) {
      boolean reverse = element.reversePrint();

      BufferedImage target = canvas;
      if (reverse) {
        // Reverse-print elements are rasterised alone, then used as a mask that
        // inverts whatever is already on the canvas underneath them.
        if (reverseBuffer == null) {
          reverseBuffer = newCanvas(imageWidth, imageHeight, false);
        } else {
          clear(reverseBuffer);
        }
        target = reverseBuffer;
      }

      Graphics2D g = target.createGraphics();
      try {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        // ZPL coordinates name exact dot positions, so strokes must land where they are put
        // instead of being nudged onto pixel centres.
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        drawElement(g, element, state, options.dpmm());
      } finally {
        g.dispose();
      }

      if (reverse) {
        applyReversePrint(reverseBuffer, canvas);
      }
    }

    return canvas;
  }

  /**
   * Routes an element to its renderer.
   *
   * <p>{@link LabelElement} is sealed and this switch has no {@code default}, so adding
   * an element type without a renderer here is a compile error rather than a silently
   * blank spot on the label.
   */
  private static void drawElement(Graphics2D g, LabelElement element, DrawerState state, int dpmm) {
    switch (element) {
      case TextField tf -> TextRenderer.draw(g, tf, state);
      case GraphicBox gb -> ShapeRenderer.drawBox(g, gb);
      case GraphicCircle gc -> ShapeRenderer.drawCircle(g, gc);
      case GraphicEllipse ge -> ShapeRenderer.drawEllipse(g, ge);
      case GraphicDiagonalLine d -> ShapeRenderer.drawDiagonalLine(g, d);
      case GraphicField gf -> ShapeRenderer.drawField(g, gf);
      case Barcode128 bc -> BarcodeRenderer.drawCode128(g, bc);
      case BarcodeEan13 bc -> BarcodeRenderer.drawEan13(g, bc);
      case Barcode39 bc -> BarcodeRenderer.drawCode39(g, bc);
      case Barcode2of5 bc -> BarcodeRenderer.draw2of5(g, bc);
      case BarcodePdf417 bc -> BarcodeRenderer.drawPdf417(g, bc);
      case BarcodeAztec bc -> BarcodeRenderer.drawAztec(g, bc, dpmm);
      case BarcodeDatamatrix bc -> BarcodeRenderer.drawDatamatrix(g, bc);
      case BarcodeQr bc -> BarcodeRenderer.drawQr(g, bc, dpmm);

      case BarcodeMaxicode bc -> MaxicodeRenderer.draw(g, bc, dpmm);
    }
  }

  // ------------------------------------------------------------------
  // Canvas and output

  private static BufferedImage newCanvas(int width, int height, boolean white) {
    BufferedImage img = new BufferedImage(Math.max(width, 1), Math.max(height, 1),
        BufferedImage.TYPE_INT_ARGB);
    if (white) {
      Graphics2D g = img.createGraphics();
      try {
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, img.getWidth(), img.getHeight());
      } finally {
        g.dispose();
      }
    }
    return img;
  }

  private static void clear(BufferedImage img) {
    Arrays.fill(pixels(img), 0);
  }

  /** Inverts every canvas pixel that the mask covers. */
  private static void applyReversePrint(BufferedImage mask, BufferedImage canvas) {
    int[] m = pixels(mask);
    int[] c = pixels(canvas);
    for (int i = 0; i < m.length; i++) {
      if (((m[i] >>> 24) & 0xFF) < REVERSE_ALPHA_THRESHOLD) {
        continue;
      }
      c[i] = (c[i] & 0xFF000000) | (~c[i] & 0x00FFFFFF);
    }
  }

  private static int[] pixels(BufferedImage img) {
    return ((DataBufferInt) img.getRaster().getDataBuffer()).getData();
  }

  /**
   * Zebra printers are 1-bit devices, so the anti-aliased buffer is thresholded to pure
   * black and white unless the caller explicitly asked to keep the grey levels.
   */
  private static byte[] encode(BufferedImage canvas, boolean grayscale) throws ZplRenderException {
    int w = canvas.getWidth(), h = canvas.getHeight();
    BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_BYTE_GRAY);
    int[] src = pixels(canvas);
    byte[] dst = ((DataBufferByte) out.getRaster().getDataBuffer()).getData();

    for (int i = 0; i < src.length; i++) {
      int value = (src[i] >>> 16) & 0xFF; // red channel — all drawing is greyscale, so any channel works
      dst[i] = (byte) (grayscale ? value : (value > MONOCHROME_THRESHOLD ? 255 : 0));
    }

    try (ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
      ImageIO.write(out, "PNG", bytes);
      return bytes.toByteArray();
    } catch (IOException e) {
      throw new ZplRenderException("Failed to encode PNG", e);
    }
  }
}
