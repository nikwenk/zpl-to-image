package io.github.nikwenk.zpltoimage.model;

/**
 * @param gs1   true when the ^BX escape scheme marked the payload as GS1: the symbol
 *              starts with FNC1 and every GS byte in {@code data} encodes as FNC1
 * @param data  payload with the ^BX escapes already resolved */
public record BarcodeDatamatrix(LabelPosition position, FontOrientation orientation, int height, int qualityLevel, int columns, int rows, boolean gs1, boolean reversePrint, String data) implements LabelElement {
}
