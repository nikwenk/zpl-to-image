package io.github.nikwenk.zpltoimage.draw;

import java.awt.*;
import java.awt.font.FontRenderContext;
import java.awt.font.TextLayout;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

import com.google.zxing.common.BitMatrix;

import io.github.nikwenk.zpltoimage.model.Barcode128;
import io.github.nikwenk.zpltoimage.model.Barcode2of5;
import io.github.nikwenk.zpltoimage.model.Barcode39;
import io.github.nikwenk.zpltoimage.model.BarcodeAztec;
import io.github.nikwenk.zpltoimage.model.BarcodeDatamatrix;
import io.github.nikwenk.zpltoimage.model.BarcodeEan13;
import io.github.nikwenk.zpltoimage.model.BarcodePdf417;
import io.github.nikwenk.zpltoimage.model.BarcodeQr;
import io.github.nikwenk.zpltoimage.model.FontOrientation;
import io.github.nikwenk.zpltoimage.model.LabelPosition;

/**
 * Draws all barcode symbologies. Encoding itself lives in {@link Barcodes} / {@link Code128};
 * this class turns the resulting modules into pixels and places the human-readable line.
 */
final class BarcodeRenderer {

  private BarcodeRenderer() {
  }

  // ------------------------------------------------------------------
  // 1D symbologies

  static void drawCode128(Graphics2D g, Barcode128 bc) {
    Barcodes.Code128Result r = Barcodes.code128(bc.data(), bc.mode());
    if (r == null) {
      return;
    }
    drawBars(g, r.bars(), bc.position(), bc.orientation(), bc.moduleWidth(), bc.height(),
        bc.line(), bc.lineAbove(), r.text());
  }

  static void drawCode39(Graphics2D g, Barcode39 bc) {
    boolean[] bars = Barcodes.code39(bc.data(), bc.widthRatio(), bc.mod43());
    if (bars == null) {
      return;
    }
    // The check character appears in the interpretation line as well, inside the asterisks.
    String line = "*" + bc.data()
        + (bc.mod43() ? String.valueOf(Barcodes.code39CheckChar(bc.data())) : "") + "*";
    drawBars(g, bars, bc.position(), bc.orientation(), bc.moduleWidth(), bc.height(),
        bc.line(), bc.lineAbove(), line);
  }

  static void draw2of5(Graphics2D g, Barcode2of5 bc) {
    boolean[] bars = Barcodes.interleaved2of5(bc.data(), bc.widthRatio(), bc.checkDigit());
    if (bars == null) {
      return;
    }
    drawBars(g, bars, bc.position(), bc.orientation(), bc.moduleWidth(), bc.height(),
        bc.line(), bc.lineAbove(), bc.data());
  }

  /** Shared path for the 1D symbologies: build the bar image, place it, add the text line. */
  private static void drawBars(Graphics2D g, boolean[] bars, LabelPosition pos,
      FontOrientation orient, int moduleWidth, int height,
      boolean line, boolean lineAbove, String lineText) {
    int mw = Math.max(moduleWidth, 1);
    int h = Math.max(height, 1);
    BufferedImage img = new BufferedImage(bars.length * mw, h, BufferedImage.TYPE_INT_ARGB);
    Graphics2D bg = img.createGraphics();
    try {
      bg.setColor(Color.BLACK);
      for (int i = 0; i < bars.length; i++) {
        if (bars[i]) {
          bg.fillRect(i * mw, 0, mw, h);
        }
      }
    } finally {
      bg.dispose();
    }

    int[] p = Placement.adjustPosition(img.getWidth(), img.getHeight(), pos, orient);
    AffineTransform saved = g.getTransform();
    Placement.applyRotation(g, p[0], p[1], img.getWidth(), img.getHeight(), orient);

    g.drawImage(img, p[0], p[1], null);
    if (line && lineText != null && !lineText.isEmpty()) {
      drawLineText(g, lineText, p[0], p[1], img.getWidth(), img.getHeight(), mw, lineAbove);
    }

    g.setTransform(saved);
  }

  /** Human-readable line under (or above) a 1D barcode. */
  private static void drawLineText(Graphics2D g, String text, int x, int y,
      int width, int height, int moduleWidth, boolean lineAbove) {
    float fontSize = Math.max(moduleWidth, 1) * 10f;
    Font savedFont = g.getFont();

    Font textFont = Fonts.MONO.deriveFont(fontSize);
    g.setFont(textFont);
    g.setColor(Color.BLACK);

    float textWidth = new TextLayout(text, textFont, g.getFontRenderContext()).getAdvance();
    // Above the code the baseline only has to clear the descenders. A larger gap such as half
    // a font size leaves dead space above the bars and pushes the glyph tops off the label
    // whenever the field origin sits less than ~1.25 font sizes from the top edge.
    float textY = lineAbove ? y - g.getFontMetrics().getDescent() : y + height + fontSize;

    g.drawString(text, x + width / 2f - textWidth / 2f, textY);
    g.setFont(savedFont);
  }

  // ------------------------------------------------------------------
  // EAN-13: guard bars extend below the data bars to make room for the digits

  static void drawEan13(Graphics2D g, BarcodeEan13 bc) {
    boolean[] bars = Barcodes.ean13(bc.data());
    if (bars == null) {
      return;
    }

    int mw = Math.max(bc.moduleWidth(), 1);
    int height = Math.max(bc.height(), 1);
    int guardExtension = Math.min(mw * 5, 20);
    int totalHeight = height + guardExtension;

    BufferedImage img = new BufferedImage(bars.length * mw, totalHeight, BufferedImage.TYPE_INT_ARGB);
    Graphics2D bg = img.createGraphics();
    try {
      bg.setColor(Color.BLACK);
      for (int i = 0; i < bars.length; i++) {
        if (!bars[i]) {
          continue;
        }
        // Guard bars run the full height; data bars stop above the digit row.
        bg.fillRect(i * mw, 0, mw, isGuardBar(i) ? totalHeight : height);
      }
    } finally {
      bg.dispose();
    }

    int[] p = Placement.adjustPosition(img.getWidth(), img.getHeight(), bc.position(), bc.orientation());
    if (!bc.position().calculateFromBottom()) {
      switch (bc.orientation()) {
        case R -> p[0] -= guardExtension;
        case I -> p[1] -= guardExtension;
        default -> {
        }
      }
    }

    AffineTransform saved = g.getTransform();
    Placement.applyRotation(g, p[0], p[1], img.getWidth(), img.getHeight(), bc.orientation());

    g.drawImage(img, p[0], p[1], null);
    if (bc.line()) {
      drawEan13Text(g, Barcodes.sanitizeEan13(bc.data()), p[0], p[1],
          img.getWidth(), totalHeight, mw, guardExtension, bc.lineAbove());
    }

    g.setTransform(saved);
  }

  // EAN-13 module layout: start 0-2, middle 45-49, end 92-94 of 95 modules.
  private static boolean isGuardBar(int x) {
    return x <= 2 || (x >= 45 && x <= 49) || (x >= 92 && x <= 94);
  }

  private static void drawEan13Text(Graphics2D g, String text, int x, int y, int width,
      int totalHeight, int mw, int guardExtension, boolean lineAbove) {
    float fontSize = Math.round(width / 13f);
    Font savedFont = g.getFont();
    Font textFont = Fonts.HELVETICA_BOLD_CONDENSED.deriveFont(fontSize);
    g.setFont(textFont);
    g.setColor(Color.BLACK);

    FontRenderContext frc = g.getFontRenderContext();

    if (text.length() == 13 && !lineAbove) {
      float textY = y + totalHeight + fontSize - guardExtension;
      // Leading digit sits left of the start guard, the two groups under their data bars.
      g.drawString(text.substring(0, 1), x - mw * 10f, textY);
      drawCentered(g, text.substring(1, 7), x + mw * 3 + mw * 42 / 2f, textY, frc);
      drawCentered(g, text.substring(7, 13), x + mw * 50 + mw * 42 / 2f, textY, frc);
    } else {
      float textY = lineAbove ? y - guardExtension / 2f : y + totalHeight + fontSize - guardExtension;
      drawCentered(g, text, x + width / 2f, textY, frc);
    }

    g.setFont(savedFont);
  }

  private static void drawCentered(Graphics2D g, String text, float cx, float y, FontRenderContext frc) {
    float w = new TextLayout(text, g.getFont(), frc).getAdvance();
    g.drawString(text, cx - w / 2f, y);
  }

  // ------------------------------------------------------------------
  // 2D symbologies

  static void drawPdf417(Graphics2D g, BarcodePdf417 bc) {
    boolean[][] modules = Barcodes.pdf417(bc.data(), bc.securityLevel(), bc.dataColumns(),
        bc.rows(), bc.truncated());
    if (modules == null || modules.length == 0) {
      return;
    }

    // ^B7 height is the height of a single row; ^BY module width scales horizontally.
    BufferedImage img = Placement.gridToImage(modules,
        Math.max(bc.moduleWidth(), 1), Math.max(bc.height(), 1));
    Placement.drawImage(g, img, bc.position(), bc.orientation());
  }

  static void drawAztec(Graphics2D g, BarcodeAztec bc, int dpmm) {
    int mag = bc.magnification() > 0 ? bc.magnification() : defaultMagnification(dpmm);
    BufferedImage img = Barcodes.aztec(bc.data(), bc.size(), mag);
    if (img == null) {
      return;
    }
    Placement.drawImage(g, img, bc.position(), bc.orientation());
  }

  static void drawDatamatrix(Graphics2D g, BarcodeDatamatrix bc) {
    // ^BX height is the per-module scale, not a pixel dimension.
    int scale = Math.max(bc.height(), 1);
    drawMatrix(g, Barcodes.dataMatrix(bc.data(), bc.columns(), bc.rows(), bc.gs1()),
        bc.position(), bc.orientation(), scale, scale);
  }

  static void drawQr(Graphics2D g, BarcodeQr bc, int dpmm) {
    BarcodeQr.QrInput input = bc.parseInput();
    if (input == null) {
      return;
    }

    BitMatrix m = Barcodes.qr(input.data(), input.errorLevel());
    if (m == null) {
      return;
    }

    int mag = bc.magnification() > 0 ? bc.magnification() : defaultMagnification(dpmm);
    BufferedImage img = matrixToImage(m, mag, mag);

    // ^BY height shifts the code vertically, but only when positioned via ^FO.
    int x = bc.position().x();
    int y;
    if (!bc.position().calculateFromBottom()) {
      y = bc.position().y() + bc.height();
    } else {
      y = Math.max(bc.position().y() - img.getHeight(), 0) - mag * 7;
    }
    g.drawImage(img, x, y, null);
  }

  /**
   * ^BQ and ^BO leave their magnification to the print resolution: 1 at 150 dpi, 2 at
   * 200, 3 at 300 and 6 at 600 (guide p. 128), which is dpmm / 4 for every standard
   * Zebra resolution.
   */
  private static int defaultMagnification(int dpmm) {
    return Math.max(dpmm / 4, 1);
  }

  private static void drawMatrix(Graphics2D g, BitMatrix m, LabelPosition pos,
      FontOrientation orient, int scaleX, int scaleY) {
    if (m == null) {
      return;
    }
    Placement.drawImage(g, matrixToImage(m, scaleX, scaleY), pos, orient);
  }

  private static BufferedImage matrixToImage(BitMatrix m, int scaleX, int scaleY) {
    int w = m.getWidth(), h = m.getHeight();
    boolean[][] grid = new boolean[h][w];
    for (int y = 0; y < h; y++) {
      for (int x = 0; x < w; x++) {
        grid[y][x] = m.get(x, y);
      }
    }
    return Placement.gridToImage(grid, scaleX, scaleY);
  }
}
