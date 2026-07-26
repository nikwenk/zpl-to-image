package io.github.nikwenk.zpltoimage.model;

public record Barcode39(LabelPosition position, FontOrientation orientation, int height, int moduleWidth, double widthRatio, boolean line, boolean lineAbove, boolean checkDigit, boolean mod43, boolean reversePrint, String data)
    implements LabelElement {
}
