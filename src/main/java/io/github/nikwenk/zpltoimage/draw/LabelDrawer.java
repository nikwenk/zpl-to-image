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
import io.github.nikwenk.zpltoimage.model.GraphicField;
import io.github.nikwenk.zpltoimage.model.LabelElement;
import io.github.nikwenk.zpltoimage.model.LabelInfo;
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

  private LabelDrawer() {
  }

  public static byte[] drawAsPng(LabelInfo label, RenderOptions options) throws ZplRenderException {
    int labelWidth = (int) Math.ceil(options.labelWidthMm() * options.dpmm());
    int imageHeight = (int) Math.ceil(options.labelHeightMm() * options.dpmm());
    // ^PW narrows the printable area; the label itself keeps its configured width.
    int imageWidth = label.printWidth() > 0 ? Math.min(labelWidth, label.printWidth()) : labelWidth;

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
        drawElement(g, element, state, options.dpmm());
      } finally {
        g.dispose();
      }

      if (reverse) {
        applyReversePrint(reverseBuffer, canvas);
      }
    }

    boolean invert = options.enableInvertedLabels() && label.inverted();
    if (imageWidth != labelWidth || invert) {
      BufferedImage full = newCanvas(labelWidth, imageHeight, true);
      Graphics2D g = full.createGraphics();
      try {
        if (invert) {
          g.translate(labelWidth, imageHeight);
          g.scale(-1, -1);
        }
        g.drawImage(canvas, (labelWidth - imageWidth) / 2, 0, null);
      } finally {
        g.dispose();
      }
      canvas = full;
    }

    return encode(canvas, options.grayscaleOutput());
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
      case GraphicDiagonalLine d -> ShapeRenderer.drawDiagonalLine(g, d);
      case GraphicField gf -> ShapeRenderer.drawField(g, gf);
      case Barcode128 bc -> BarcodeRenderer.drawCode128(g, bc);
      case BarcodeEan13 bc -> BarcodeRenderer.drawEan13(g, bc);
      case Barcode39 bc -> BarcodeRenderer.drawCode39(g, bc);
      case Barcode2of5 bc -> BarcodeRenderer.draw2of5(g, bc);
      case BarcodePdf417 bc -> BarcodeRenderer.drawPdf417(g, bc);
      case BarcodeAztec bc -> BarcodeRenderer.drawAztec(g, bc);
      case BarcodeDatamatrix bc -> BarcodeRenderer.drawDatamatrix(g, bc);
      case BarcodeQr bc -> BarcodeRenderer.drawQr(g, bc);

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
