package io.github.nikwenk.zpltoimage.model;

public final class Barcode128 implements LabelElement {
    public final LabelPosition position;
    public final FontOrientation orientation;
    public final int height;
    public final int moduleWidth;
    public final boolean line;
    public final boolean lineAbove;
    public final boolean checkDigit;
    // N=no check, U=UCC check, A=auto, D=UCC/EAN
    public final char mode;
    public final boolean reversePrint;
    public final String data;

    public Barcode128(LabelPosition position, FontOrientation orientation, int height, int moduleWidth,
                      boolean line, boolean lineAbove, boolean checkDigit, char mode,
                      boolean reversePrint, String data) {
        this.position = position;
        this.orientation = orientation;
        this.height = height;
        this.moduleWidth = moduleWidth;
        this.line = line;
        this.lineAbove = lineAbove;
        this.checkDigit = checkDigit;
        this.mode = mode;
        this.reversePrint = reversePrint;
        this.data = data;
    }

    @Override public boolean isReversePrint() { return reversePrint; }
}
