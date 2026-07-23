package io.github.nikwenk.zpltoimage.model;

public final class BarcodeEan13 implements LabelElement {
    public final LabelPosition position;
    public final FontOrientation orientation;
    public final int height;
    public final int moduleWidth;
    public final boolean line;
    public final boolean lineAbove;
    public final boolean reversePrint;
    public final String data;

    public BarcodeEan13(LabelPosition position, FontOrientation orientation, int height, int moduleWidth,
                        boolean line, boolean lineAbove, boolean reversePrint, String data) {
        this.position = position;
        this.orientation = orientation;
        this.height = height;
        this.moduleWidth = moduleWidth;
        this.line = line;
        this.lineAbove = lineAbove;
        this.reversePrint = reversePrint;
        this.data = data;
    }

    @Override public boolean isReversePrint() { return reversePrint; }
}
