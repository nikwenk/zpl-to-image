package io.github.nikwenk.zpltoimage.model;

public final class Barcode39 implements LabelElement {
    public final LabelPosition position;
    public final FontOrientation orientation;
    public final int height;
    public final int moduleWidth;
    public final double widthRatio;
    public final boolean line;
    public final boolean lineAbove;
    public final boolean checkDigit;
    public final boolean mod43;
    public final boolean reversePrint;
    public final String data;

    public Barcode39(LabelPosition position, FontOrientation orientation, int height, int moduleWidth,
                     double widthRatio, boolean line, boolean lineAbove, boolean checkDigit,
                     boolean mod43, boolean reversePrint, String data) {
        this.position = position;
        this.orientation = orientation;
        this.height = height;
        this.moduleWidth = moduleWidth;
        this.widthRatio = widthRatio;
        this.line = line;
        this.lineAbove = lineAbove;
        this.checkDigit = checkDigit;
        this.mod43 = mod43;
        this.reversePrint = reversePrint;
        this.data = data;
    }

    @Override public boolean isReversePrint() { return reversePrint; }
}
