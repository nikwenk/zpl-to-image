package io.github.nikwenk.zpltoimage.model;

public final class BarcodeDatamatrix implements LabelElement {
    public final LabelPosition position;
    public final FontOrientation orientation;
    public final int height;
    public final int qualityLevel;
    public final int columns;
    public final int rows;
    public final boolean reversePrint;
    public final String data;

    public BarcodeDatamatrix(LabelPosition position, FontOrientation orientation, int height,
                             int qualityLevel, int columns, int rows,
                             boolean reversePrint, String data) {
        this.position = position;
        this.orientation = orientation;
        this.height = height;
        this.qualityLevel = qualityLevel;
        this.columns = columns;
        this.rows = rows;
        this.reversePrint = reversePrint;
        this.data = data;
    }

    @Override public boolean isReversePrint() { return reversePrint; }
}
