package io.github.nikwenk.zpltoimage.parser;

import java.util.HashMap;
import java.util.Map;

import io.github.nikwenk.zpltoimage.model.BarcodeDimensions;
import io.github.nikwenk.zpltoimage.model.FieldAlignment;
import io.github.nikwenk.zpltoimage.model.FontInfo;
import io.github.nikwenk.zpltoimage.model.FontOrientation;
import io.github.nikwenk.zpltoimage.model.LabelPosition;

/** Mutable state accumulated between ^XA and ^XZ, and between ^FO and ^FS. */
public final class VirtualPrinter {
  public Map<String, StoredFormat> storedFormats = new HashMap<>();
  Map<String, StoredGraphics> storedGraphics = new HashMap<>();
  /** Fonts downloaded via ~DU, keyed by device path (e.g. "E:FONT.TTF"). */
  public Map<String, java.awt.Font> storedFonts = new HashMap<>();
  /** ^CW aliases: a single-letter font name mapped onto a stored font path. */
  public Map<String, String> storedFontAliases = new HashMap<>();

  public LabelPosition labelHomePosition = LabelPosition.ZERO;
  public LabelPosition nextElementPosition = LabelPosition.ZERO;

  public FontInfo defaultFont = FontInfo.DEFAULT;
  public FontOrientation defaultOrientation = FontOrientation.N;
  public FieldAlignment defaultAlignment = FieldAlignment.LEFT;

  public FontInfo nextFont = null;
  public FieldAlignment nextElementAlignment = null;

  // Set by barcode command parsers (^BC, ^BQ, etc.), consumed by ^FS
  public Object nextElementFieldElement = null;
  public String nextElementFieldData = "";
  // -1 = normal field; >= 0 = template field number
  public int nextElementFieldNumber = -1;
  public boolean nextElementFieldReverse = false;
  /** Additional inter-character gap in dots, set by ^FP for the current field. */
  public int nextElementCharacterGap = 0;

  public BarcodeDimensions defaultBarcodeDimensions = BarcodeDimensions.DEFAULT;
  public int currentCharset = 0;
  public int printWidth = 0;
  public boolean labelInverted = false;
  public boolean labelReverse = false;

  // Set by ^DF; when non-empty, parsed elements go into a stored format instead of the output
  public String nextDownloadFormatName = "";

  public byte nextHexEscapeChar = 0;

  public FontInfo getNextFontOrDefault() {
    return nextFont != null ? nextFont : defaultFont;
  }

  public FieldAlignment getNextAlignmentOrDefault() {
    return nextElementAlignment != null ? nextElementAlignment : defaultAlignment;
  }

  public boolean getReversePrint() {
    return nextElementFieldReverse || labelReverse;
  }

  public void setDefaultOrientation(FontOrientation o) {
    defaultOrientation = o;
    defaultFont = new FontInfo(defaultFont.name(), defaultFont.width(), defaultFont.height(), o);
    if (nextFont != null) {
      nextFont = new FontInfo(nextFont.name(), nextFont.width(), nextFont.height(), o);
    }
  }

  public void resetFieldState() {
    nextElementPosition = LabelPosition.ZERO;
    nextElementFieldElement = null;
    nextElementFieldData = "";
    nextElementFieldNumber = -1;
    nextElementAlignment = null;
    nextFont = null;
    nextElementFieldReverse = false;
    nextElementCharacterGap = 0;
    nextHexEscapeChar = 0;
  }

  public void resetLabelState() {
    nextDownloadFormatName = "";
    labelInverted = false;
  }
}
