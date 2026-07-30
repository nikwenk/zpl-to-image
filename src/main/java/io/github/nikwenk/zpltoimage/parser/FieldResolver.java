package io.github.nikwenk.zpltoimage.parser;

import io.github.nikwenk.zpltoimage.model.Barcode128;
import io.github.nikwenk.zpltoimage.model.Barcode2of5;
import io.github.nikwenk.zpltoimage.model.Barcode39;
import io.github.nikwenk.zpltoimage.model.BarcodeAztec;
import io.github.nikwenk.zpltoimage.model.BarcodeDatamatrix;
import io.github.nikwenk.zpltoimage.model.BarcodeEan13;
import io.github.nikwenk.zpltoimage.model.BarcodeMaxicode;
import io.github.nikwenk.zpltoimage.model.BarcodePdf417;
import io.github.nikwenk.zpltoimage.model.BarcodeQr;
import io.github.nikwenk.zpltoimage.model.FieldBlock;
import io.github.nikwenk.zpltoimage.model.FontOrientation;
import io.github.nikwenk.zpltoimage.model.GraphicBox;
import io.github.nikwenk.zpltoimage.model.GraphicCircle;
import io.github.nikwenk.zpltoimage.model.GraphicDiagonalLine;
import io.github.nikwenk.zpltoimage.model.GraphicEllipse;
import io.github.nikwenk.zpltoimage.model.LabelElement;
import io.github.nikwenk.zpltoimage.model.LineColor;
import io.github.nikwenk.zpltoimage.model.TextField;

/** Resolves a FieldState + data string into a concrete element. */
public final class FieldResolver {

  private FieldResolver() {
  }

  /**
   * Builds the element a field describes, or null if there is nothing to draw.
   *
   * <p>{@code field.element} is null for a plain text field, so the switch spells out
   * {@code case null} — a pattern switch would otherwise throw on it.
   */
  public static LabelElement resolve(FieldState field, String data) {
    if (field == null) {
      return null;
    }

    return switch (field.element()) {
      case BarcodeConfig.Code128 bc -> new Barcode128(field.position(), bc.orientation(),
          bc.height(), field.moduleWidth(), bc.line(), bc.lineAbove(),
          bc.mode(), field.reversePrint(), data);

      case BarcodeConfig.Ean13 bc -> new BarcodeEan13(field.position(), bc.orientation(),
          bc.height(), field.moduleWidth(), bc.line(), bc.lineAbove(), field.reversePrint(), data);

      case BarcodeConfig.TwoOf5 bc -> new Barcode2of5(field.position(), bc.orientation(),
          bc.height(), field.moduleWidth(), field.widthRatio(), bc.line(), bc.lineAbove(),
          bc.checkDigit(), field.reversePrint(), data);

      case BarcodeConfig.Code39 bc -> new Barcode39(field.position(), bc.orientation(),
          bc.height(), field.moduleWidth(), field.widthRatio(), bc.line(), bc.lineAbove(),
          bc.mod43(), field.reversePrint(), data);

      case BarcodeConfig.Pdf417 bc -> new BarcodePdf417(field.position(), bc.orientation(),
          bc.height(), field.moduleWidth(), bc.securityLevel(), bc.dataColumns(), bc.rows(),
          bc.truncated(), field.reversePrint(), data);

      case BarcodeConfig.Aztec bc -> new BarcodeAztec(field.position(), bc.orientation(),
          bc.magnification(), bc.size(), field.reversePrint(), data);

      case BarcodeConfig.Datamatrix bc -> toDatamatrix(bc, field, data);

      case BarcodeConfig.Qr bc -> new BarcodeQr(field.position(), bc.magnification(),
          field.height(), field.reversePrint(), data);

      case BarcodeConfig.Maxicode bc -> new BarcodeMaxicode(field.position(), bc.mode(),
          field.reversePrint(), data);

      case ShapeConfig.Box s -> new GraphicBox(field.position(), s.width(), s.height(),
          s.borderThickness(), s.lineColor(), s.cornerRounding(), field.reversePrint());

      case ShapeConfig.Circle s -> new GraphicCircle(field.position(), s.diameter(),
          s.borderThickness(), s.lineColor(), field.reversePrint());

      case ShapeConfig.Ellipse s -> new GraphicEllipse(field.position(), s.width(),
          s.height(), s.borderThickness(), s.lineColor(), field.reversePrint());

      case ShapeConfig.DiagonalLine s -> new GraphicDiagonalLine(field.position(),
          s.width(), s.height(), s.borderThickness(), s.lineColor(), s.orientation(),
          field.reversePrint());

      case FieldBlock fb -> toTextField(data, field, fb);

      // No barcode and no block: a plain text field
      case null, default -> toTextField(data, field, null);
    };
  }

  /**
   * Builds the DataMatrix element, applying the ^BX escape scheme to the payload:
   * {@code <esc>1} stands for FNC1 and a doubled escape for the literal character
   * (guide p. 145-146). A leading FNC1 turns the symbol into a GS1 DataMatrix; the
   * remaining ones become GS separators, which is how the encoder expects them.
   */
  private static BarcodeDatamatrix toDatamatrix(BarcodeConfig.Datamatrix bc, FieldState field,
      String data) {
    boolean gs1 = false;
    char esc = bc.escapeChar();
    if (esc != 0) {
      if (data.length() > 1 && data.charAt(0) == esc && data.charAt(1) == '1') {
        gs1 = true;
        data = data.substring(2);
      }
      StringBuilder out = new StringBuilder(data.length());
      for (int i = 0; i < data.length(); i++) {
        char c = data.charAt(i);
        if (c == esc && i + 1 < data.length()) {
          char next = data.charAt(i + 1);
          if (next == '1') {
            out.append('\u001D');
            i++;
            continue;
          }
          if (next == esc) {
            out.append(esc);
            i++;
            continue;
          }
        }
        out.append(c);
      }
      data = out.toString();
    }
    return new BarcodeDatamatrix(field.position(), bc.orientation(), bc.height(),
        bc.qualityLevel(), bc.columns(), bc.rows(), gs1, field.reversePrint(), data);
  }

  private static TextField toTextField(String text, FieldState field, FieldBlock block) {
    // A field with nothing to print produces no element. This is mostly ^FX, whose trailing
    // ^FS commits the comment as an empty field, but a bare ^FD^FS lands here too. An empty
    // ^FB block draws nothing either, so it is dropped alongside.
    if (text.isEmpty()) {
      return null;
    }

    // ^GS renders a symbol glyph, so only the selecting character is kept
    if ("GS".equals(field.font().name())) {
      String symbol = toGraphicSymbolText(text);
      if (symbol.isEmpty()) {
        return null;
      }
      return new TextField(field.font().withAdjustedSizes(), field.position(),
          field.alignment(), symbol, null, field.reversePrint(), field.characterGap());
    }

    text = expandEscapes(text);
    // Payload bytes are still in the printer's code page until ^CI is applied
    text = Encodings.toUnicodeText(text, field.currentCharset());

    return new TextField(
        field.font().withAdjustedSizes(),
        field.position(),
        field.alignment(),
        text,
        block,
        field.reversePrint(),
        field.characterGap()
    );
  }

  /**
   * Expands the escape scheme ZPL defines for field data: {@code \&} is a carriage
   * return/line feed and {@code \\} a literal backslash (guide p. 82 and p. 187). Runs
   * before the ^CI conversion, so a surviving backslash still goes through the code page's
   * substitution table — only ^CI13 and above actually print one.
   *
   * <p>The soft-hyphen escape (backslash plus an alphanumeric) is deliberately left alone:
   * the guide documents it under ^FB but then states that ^FB does not support soft hyphens
   * as line breakpoints, and consuming the sequence would silently swallow data.
   */
  private static String expandEscapes(String text) {
    if (text.indexOf('\\') < 0) {
      return text;
    }

    StringBuilder out = new StringBuilder(text.length());
    for (int i = 0; i < text.length(); i++) {
      char c = text.charAt(i);
      if (c == '\\' && i + 1 < text.length()) {
        char next = text.charAt(i + 1);
        if (next == '&') {
          out.append('\n');
          i++;
          continue;
        }
        if (next == '\\') {
          out.append('\\');
          i++;
          continue;
        }
      }
      out.append(c);
    }
    return out.toString();
  }

  /** Keeps leading spaces and the first A-E symbol selector, discarding the rest. */
  private static String toGraphicSymbolText(String text) {
    StringBuilder res = new StringBuilder();
    for (char c : text.toCharArray()) {
      if (c == ' ') {
        res.append(c);
        continue;
      }
      if (c >= 'A' && c <= 'E') {
        res.append(c);
      }
      break;
    }
    return res.toString();
  }

  // ------------------------------------------------------------------
  // Shape parameters stored on VirtualPrinter.nextElementFieldElement.
  //
  // Like barcodes, the geometric primitives are only turned into elements at ^FS. That
  // is what a printer does — a field is defined by everything between its start and ^FS,
  // so ^GB may legitimately appear before its own ^FO. Emitting the shape as soon as ^GB
  // is read would bind it to whatever position happened to be current at that moment.

  public sealed interface ShapeConfig
      permits ShapeConfig.Box, ShapeConfig.Circle, ShapeConfig.DiagonalLine,
              ShapeConfig.Ellipse {

    record Box(int width, int height, int borderThickness, LineColor lineColor,
               int cornerRounding) implements ShapeConfig {
    }

    record Circle(int diameter, int borderThickness, LineColor lineColor)
        implements ShapeConfig {
    }

    record Ellipse(int width, int height, int borderThickness, LineColor lineColor)
        implements ShapeConfig {
    }

    record DiagonalLine(int width, int height, int borderThickness, LineColor lineColor,
                        char orientation) implements ShapeConfig {
    }
  }

  // ------------------------------------------------------------------
  // Barcode config types stored on VirtualPrinter.nextElementFieldElement
  // These hold command-time parameters; data is added at ^FS resolve time.

  public sealed interface BarcodeConfig permits
      BarcodeConfig.Code128, BarcodeConfig.Ean13, BarcodeConfig.TwoOf5,
      BarcodeConfig.Code39, BarcodeConfig.Pdf417, BarcodeConfig.Aztec,
      BarcodeConfig.Datamatrix, BarcodeConfig.Qr, BarcodeConfig.Maxicode {

    record Code128(FontOrientation orientation, int height, boolean line,
                   boolean lineAbove, char mode) implements BarcodeConfig {
    }

    record Ean13(FontOrientation orientation, int height, boolean line,
                 boolean lineAbove) implements BarcodeConfig {
    }

    record TwoOf5(FontOrientation orientation, int height, boolean line,
                  boolean lineAbove, boolean checkDigit) implements BarcodeConfig {
    }

    record Code39(FontOrientation orientation, int height, boolean line,
                  boolean lineAbove, boolean mod43) implements BarcodeConfig {
    }

    record Pdf417(FontOrientation orientation, int height, int securityLevel,
                  int dataColumns, int rows, boolean truncated) implements BarcodeConfig {
    }

    record Aztec(FontOrientation orientation, int magnification,
                 int size) implements BarcodeConfig {
    }

    /** @param escapeChar 0 = no escape processing (^BX parameter 7 not set) */
    record Datamatrix(FontOrientation orientation, int height, int qualityLevel,
                      int columns, int rows, char escapeChar) implements BarcodeConfig {
    }

    record Qr(int magnification) implements BarcodeConfig {
    }

    record Maxicode(int mode) implements BarcodeConfig {
    }
  }
}
