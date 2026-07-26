package io.github.nikwenk.zpltoimage.model;

public record Barcode2of5(LabelPosition position, FontOrientation orientation, int height, int moduleWidth, double widthRatio, boolean line, boolean lineAbove, boolean checkDigit, boolean reversePrint, String data) implements LabelElement {
}
