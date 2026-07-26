package io.github.nikwenk.zpltoimage.model;

/**
 * @param size
^BO parameter 4, a combined size/mode selector: 1-99 is an error-correction
percentage, 101-104 picks a compact symbol, 201-232 pins the layer count. */
public record BarcodeAztec(LabelPosition position, FontOrientation orientation, int magnification, int size, boolean reversePrint, String data) implements LabelElement {
}
