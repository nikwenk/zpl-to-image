package io.github.nikwenk.zpltoimage.model;

/**
 * A drawable element of a label. The set is closed: elements are produced only by this
 * library's own parser, never derived from arbitrary input, so the compiler can verify
 * that every renderer handles all of them.
 *
 * <p>This says nothing about unknown ZPL <em>commands</em> — those never reach this level.
 * A command without a parser is skipped while tokenizing, which is what a real printer does.
 */
public sealed interface LabelElement permits
    TextField,
    GraphicBox, GraphicCircle, GraphicDiagonalLine, GraphicEllipse, GraphicField,
    Barcode128, Barcode2of5, Barcode39, BarcodeAztec, BarcodeDatamatrix,
    BarcodeEan13, BarcodeMaxicode, BarcodePdf417, BarcodeQr {

  /** Whether ^FR / ^LR asked for this element to invert the pixels it covers. */
  boolean reversePrint();

  /**
   * The field origin this element was placed at. It is a lower bound on the area the
   * element covers, not its extent — how far it reaches is only known once it is drawn.
   */
  LabelPosition position();
}
