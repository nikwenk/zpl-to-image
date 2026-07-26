package io.github.nikwenk.zpltoimage.model;

public record BarcodeEan13(LabelPosition position, FontOrientation orientation, int height, int moduleWidth, boolean line, boolean lineAbove, boolean reversePrint, String data) implements LabelElement {
}
