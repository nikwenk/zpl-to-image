package io.github.nikwenk.zpltoimage.draw;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.Map;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.datamatrix.DataMatrixWriter;
import com.google.zxing.datamatrix.encoder.SymbolShapeHint;
import com.google.zxing.oned.EAN13Writer;
import com.google.zxing.pdf417.encoder.PDF417;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import uk.org.okapibarcode.backend.AztecCode;
import uk.org.okapibarcode.backend.Symbol;
import uk.org.okapibarcode.graphics.Color;
import uk.org.okapibarcode.output.Java2DRenderer;

/**
 * Turns barcode elements into module patterns.
 *
 * <p>1D symbologies whose module widths depend on the ^BY wide/narrow ratio (Code 39,
 * Interleaved 2 of 5) are encoded here directly, because ZXing hard-codes a 1:3 ratio.
 * The remaining symbologies delegate to ZXing and are always encoded at one module per
 * cell — scaling is the drawer's job.
 */
final class Barcodes {

  private static final char FNC1 = Code128.ESCAPE_FNC_1;

  /** Okapi has its own Color type; a null "paper" keeps the background transparent. */
  private static final Color OKAPI_BLACK = new Color(0, 0, 0);

  private Barcodes() {
  }

  // ------------------------------------------------------------------
  // Code 128 — ZPL mode handling (^BC parameter 6)

  /** Encoded bar pattern plus the human-readable line, which may differ from the payload. */
  record Code128Result(boolean[] bars, String text) {
  }

  static Code128Result code128(String data, char mode) {
    String content = data;
    String text = data;

    switch (mode) {
      case 'D' -> {
        Code128Content c = eanMode(data);
        content = c.content();
        text = c.text();
      }
      case 'U' -> content = uccMode(data);
      // 'A' (automatic) and 'N' (none) leave the payload untouched here.
      default -> {
      }
    }

    // Mode N derives both the symbol and the printed line from the invocation codes.
    if (mode == 'N') {
      Code128.Result r = Code128.encodeNoMode(content);
      return r == null ? null : new Code128Result(r.bars(), r.text());
    }

    boolean[] bars = Code128.encodeAuto(content);
    return bars == null ? null : new Code128Result(bars, text);
  }

  private record Code128Content(String content, String text) {
  }

  /**
   * UCC/EAN mode: parentheses and spaces are stripped for encoding but kept in the
   * human-readable line; {@code >8} marks an FNC1, and the code always starts with one.
   */
  private static Code128Content eanMode(String data) {
    String text = data.replace(">8", "");
    String content = data.replaceAll("[()\\s]", "").replace(">8", String.valueOf(FNC1));
    if (!content.startsWith(String.valueOf(FNC1))) {
      content = FNC1 + content;
    }
    return new Code128Content(content, text);
  }

  /** UCC case mode: exactly 19 digits, zero-padded on the left, plus a check digit. */
  private static String uccMode(String data) {
    StringBuilder sb = new StringBuilder(data);
    while (sb.length() < 19) {
      sb.insert(0, '0');
    }
    String content = sb.substring(0, 19);

    int checksum = 0;
    for (int i = 0; i < 19; i++) {
      checksum += (content.charAt(i) - '0') * (i % 2 * 2 + 7);
    }
    return FNC1 + content + (checksum % 10);
  }

  // ------------------------------------------------------------------
  // Code 39 — narrow/wide patterns, 5 bars + 4 spaces per character

  private static final String CODE39_CHARS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ-. $/+%*";
  private static final String[] CODE39_PATTERNS = {
      "nnnwwnwnn", "wnnwnnnnw", "nnwwnnnnw", "wnwwnnnnn", "nnnwwnnnw",
      "wnnwwnnnn", "nnwwwnnnn", "nnnwnnwnw", "wnnwnnwnn", "nnwwnnwnn",
      "wnnnnwnnw", "nnwnnwnnw", "wnwnnwnnn", "nnnnwwnnw", "wnnnwwnnn",
      "nnwnwwnnn", "nnnnnwwnw", "wnnnnwwnn", "nnwnnwwnn", "nnnnwwwnn",
      "wnnnnnnww", "nnwnnnnww", "wnwnnnnwn", "nnnnwnnww", "wnnnwnnwn",
      "nnwnwnnwn", "nnnnnnwww", "wnnnnnwwn", "nnwnnnwwn", "nnnnwnwwn",
      "wwnnnnnnw", "nwwnnnnnw", "wwwnnnnnn", "nwnnwnnnw", "wwnnwnnnn",
      "nwwnwnnnn", "nwnnnnwnw", "wwnnnnwnn", "nwwnnnwnn", "nwnwnwnnn",
      "nwnwnnnwn", "nwnnnwnwn", "nnnwnwnwn", "nwnnwnwnn"
  };

  /** Mod-43 check character over the payload (^B3 parameter e, guide p. 70-71). */
  static char code39CheckChar(String data) {
    int sum = 0;
    for (char c : data.toUpperCase().toCharArray()) {
      int idx = CODE39_CHARS.indexOf(c);
      if (idx >= 0 && idx < 43) {  // '*' is the delimiter, not a data value
        sum += idx;
      }
    }
    return CODE39_CHARS.charAt(sum % 43);
  }

  static boolean[] code39(String data, double widthRatio, boolean mod43) {
    int wide = wideModules(widthRatio);
    StringBuilder bits = new StringBuilder();

    String content = "*" + data.toUpperCase()
        + (mod43 ? String.valueOf(code39CheckChar(data)) : "") + "*";
    for (int i = 0; i < content.length(); i++) {
      int idx = CODE39_CHARS.indexOf(content.charAt(i));
      if (idx < 0) {
        return null;
      }
      appendPattern(bits, CODE39_PATTERNS[idx], wide);
      if (i < content.length() - 1) {
        bits.append('0'); // inter-character gap
      }
    }
    return toBits(bits);
  }

  // ------------------------------------------------------------------
  // Interleaved 2 of 5 — digit pairs woven into bars and spaces

  private static final String[] ITF_PATTERNS = {
      "nnwwn", "wnnnw", "nwnnw", "wwnnn", "nnwnw",
      "wnwnn", "nwwnn", "nnnww", "wnnwn", "nwnwn"
  };

  static boolean[] interleaved2of5(String data, double widthRatio, boolean checkDigit) {
    String digits = data.replaceAll("[^0-9]", "");
    if (checkDigit) {
      digits += itfCheckDigit(digits);
    }
    // The symbology encodes digit pairs, so an odd count needs a leading zero.
    if (digits.length() % 2 != 0) {
      digits = "0" + digits;
    }
    if (digits.isEmpty()) {
      return null;
    }

    int wide = wideModules(widthRatio);
    StringBuilder bits = new StringBuilder();

    bits.append("1010"); // start: narrow bar, narrow space, narrow bar, narrow space

    for (int i = 0; i < digits.length(); i += 2) {
      String bars = ITF_PATTERNS[digits.charAt(i) - '0'];
      String spaces = ITF_PATTERNS[digits.charAt(i + 1) - '0'];
      for (int j = 0; j < 5; j++) {
        bits.append("1".repeat(bars.charAt(j) == 'w' ? wide : 1));
        bits.append("0".repeat(spaces.charAt(j) == 'w' ? wide : 1));
      }
    }

    bits.append("1".repeat(wide)).append('0').append('1'); // stop: wide bar, narrow space, narrow bar
    return toBits(bits);
  }

  private static int itfCheckDigit(String digits) {
    int sum = 0;
    // Weight 3 applies from the right, so parity depends on the total length.
    boolean weightThree = digits.length() % 2 == 0;
    for (int i = 0; i < digits.length(); i++) {
      int d = digits.charAt(i) - '0';
      sum += weightThree ? d * 3 : d;
      weightThree = !weightThree;
    }
    return (10 - sum % 10) % 10;
  }

  // ------------------------------------------------------------------
  // EAN-13

  /** Filters to digits, pads/truncates to 12 and appends the check digit. */
  static String sanitizeEan13(String data) {
    StringBuilder digits = new StringBuilder(13);
    for (char c : data.toCharArray()) {
      digits.append(Character.isDigit(c) ? c : '0');
    }
    while (digits.length() < 12) {
      digits.insert(0, '0');
    }
    if (digits.length() > 13) {
      digits = new StringBuilder(digits.charAt(0) + digits.substring(digits.length() - 11));
    }
    String base = digits.substring(0, 12);

    int sum = 0;
    for (int i = 0; i < 12; i++) {
      int d = base.charAt(i) - '0';
      sum += (i % 2 == 0) ? d : d * 3;
    }
    return base + ((10 - sum % 10) % 10);
  }

  static boolean[] ean13(String data) {
    try {
      return toRow(new EAN13Writer().encode(
          sanitizeEan13(data), BarcodeFormat.EAN_13, 0, 0, marginHint()));
    } catch (Exception e) {
      return null;
    }
  }

  // ------------------------------------------------------------------
  // 2D symbologies — always one module per matrix cell

  static BitMatrix qr(String data, char errorLevel) {
    try {
      Map<EncodeHintType, Object> hints = marginHint();
      hints.put(EncodeHintType.ERROR_CORRECTION, qrErrorLevel(errorLevel));
      return new QRCodeWriter().encode(data, BarcodeFormat.QR_CODE, 1, 1, hints);
    } catch (Exception e) {
      return null;
    }
  }

  private static ErrorCorrectionLevel qrErrorLevel(char c) {
    return switch (Character.toUpperCase(c)) {
      case 'L' -> ErrorCorrectionLevel.L;
      case 'Q' -> ErrorCorrectionLevel.Q;
      case 'H' -> ErrorCorrectionLevel.H;
      default -> ErrorCorrectionLevel.M;
    };
  }

  // MIN_SIZE is deprecated, but its suggested replacement — the width/height parameters
  // of encode() — pads the output bitmap instead of forcing the symbol size, which is
  // what ^BX columns/rows require.
  @SuppressWarnings("deprecation")
  static BitMatrix dataMatrix(String data, int columns, int rows, boolean gs1) {
    try {
      Map<EncodeHintType, Object> hints = marginHint();
      hints.put(EncodeHintType.DATA_MATRIX_SHAPE, SymbolShapeHint.FORCE_SQUARE);
      if (gs1) {
        // GS1 needs FNC1 codewords, which only the minimal-encoder path supports: it
        // puts FNC1 first and encodes every GS byte in the payload as FNC1. That path
        // ignores MIN_SIZE, so explicit ^BX columns/rows cannot be combined with it.
        hints.put(EncodeHintType.GS1_FORMAT, Boolean.TRUE);
        hints.put(EncodeHintType.DATA_MATRIX_COMPACT, Boolean.TRUE);
      } else if (columns > 0 && rows > 0) {
        hints.put(EncodeHintType.MIN_SIZE, new com.google.zxing.Dimension(columns, rows));
      }
      return new DataMatrixWriter().encode(data, BarcodeFormat.DATA_MATRIX, 0, 0, hints);
    } catch (Exception e) {
      return null;
    }
  }

  /**
   * Returns the raw module grid, one cell per module.
   *
   * <p>PDF417Writer is deliberately bypassed: it bakes in a 1:4 row aspect ratio, which
   * would compound with the ^B7 row height applied by the drawer.
   */
  static boolean[][] pdf417(String data, int securityLevel, int columns, int rows,
      boolean truncated) {
    try {
      // Truncation drops the right row indicators and shortens the stop pattern (p. 79-80)
      PDF417 encoder = new PDF417(truncated);
      if (columns > 0 || rows > 0) {
        int minCols = columns > 0 ? columns : 1, maxCols = columns > 0 ? columns : 30;
        int minRows = rows > 0 ? rows : 3, maxRows = rows > 0 ? rows : 90;
        encoder.setDimensions(maxCols, minCols, maxRows, minRows);
      }
      encoder.generateBarcodeLogic(data, Math.max(securityLevel, 0));

      byte[][] matrix = encoder.getBarcodeMatrix().getScaledMatrix(1, 1);
      boolean[][] out = new boolean[matrix.length][];
      for (int y = 0; y < matrix.length; y++) {
        out[y] = new boolean[matrix[y].length];
        for (int x = 0; x < matrix[y].length; x++) {
          out[y][x] = matrix[y][x] != 0;
        }
      }
      return out;
    } catch (Exception e) {
      return null;
    }
  }

  /**
   * Aztec via OkapiBarcode rather than ZXing: ^BO parameter 4 is an error-correction
   * <em>percentage</em>, and Okapi exposes exactly that knob. ZXing's ERROR_CORRECTION
   * hint does not size the symbol the same way, which made symbols come out too small.
   *
   * <p>The parameter doubles as a size selector: 1-99 is the ECC percentage, 101-104
   * picks a compact symbol, 201-232 pins the layer count of a full-range symbol.
   *
   * @return the rendered symbol, or null if the payload cannot be encoded
   */
  static BufferedImage aztec(String data, int size, int magnification) {
    try {
      AztecCode symbol = new AztecCode();
      if (size >= 1 && size <= 99) {
        symbol.setPreferredEccPercentage(size);
      } else if (size >= 101 && size <= 104) {
        symbol.setPreferredSize(size - 100);          // compact: Okapi sizes 1-4
      } else if (size >= 201 && size <= 232) {
        symbol.setPreferredSize(size - 200 + 4);      // full-range: Okapi sizes 5-36
      }
      symbol.setContent(data);
      return render(symbol, magnification);
    } catch (Exception e) {
      return null;
    }
  }

  /** Rasterises an Okapi symbol at {@code magnification} pixels per layout unit. */
  private static BufferedImage render(Symbol symbol, int magnification) {
    int w = Math.max(symbol.getWidth() * magnification, 1);
    int h = Math.max(symbol.getHeight() * magnification, 1);

    BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
    Graphics2D g = img.createGraphics();
    try {
      new Java2DRenderer(g, magnification, null, OKAPI_BLACK).render(symbol);
    } finally {
      g.dispose();
    }
    return img;
  }

  // ------------------------------------------------------------------

  private static Map<EncodeHintType, Object> marginHint() {
    Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
    hints.put(EncodeHintType.MARGIN, 0);
    return hints;
  }

  /** ZPL ratios run from 2.0 to 3.0; the wide bar is that multiple of the narrow one. */
  private static int wideModules(double widthRatio) {
    int wide = (int) Math.round(widthRatio);
    return Math.max(wide, 2);
  }

  private static void appendPattern(StringBuilder bits, String pattern, int wide) {
    for (int i = 0; i < pattern.length(); i++) {
      char fill = (i % 2 == 0) ? '1' : '0';   // even index = bar, odd = space
      bits.append(String.valueOf(fill).repeat(pattern.charAt(i) == 'w' ? wide : 1));
    }
  }

  private static boolean[] toBits(StringBuilder bits) {
    boolean[] out = new boolean[bits.length()];
    for (int i = 0; i < bits.length(); i++) {
      out[i] = bits.charAt(i) == '1';
    }
    return out;
  }

  private static boolean[] toRow(BitMatrix m) {
    boolean[] out = new boolean[m.getWidth()];
    for (int x = 0; x < m.getWidth(); x++) {
      out[x] = m.get(x, 0);
    }
    return out;
  }
}
