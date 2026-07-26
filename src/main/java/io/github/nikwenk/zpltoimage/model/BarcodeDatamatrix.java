package io.github.nikwenk.zpltoimage.model;

public record BarcodeDatamatrix(LabelPosition position, FontOrientation orientation, int height, int qualityLevel, int columns, int rows, boolean reversePrint, String data) implements LabelElement {
}
