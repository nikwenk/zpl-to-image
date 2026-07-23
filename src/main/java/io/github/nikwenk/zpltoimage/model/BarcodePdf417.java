package io.github.nikwenk.zpltoimage.model;

public final class BarcodePdf417 implements LabelElement {
    public final LabelPosition position;
    public final FontOrientation orientation;
    public final int height;
    public final int moduleWidth;
    public final int securityLevel;
    public final int dataColumns;
    public final int rows;
    public final boolean truncated;
    public final boolean reversePrint;
    public final String data;

    public BarcodePdf417(LabelPosition position, FontOrientation orientation, int height, int moduleWidth,
                         int securityLevel, int dataColumns, int rows, boolean truncated,
                         boolean reversePrint, String data) {
        this.position = position;
        this.orientation = orientation;
        this.height = height;
        this.moduleWidth = moduleWidth;
        this.securityLevel = securityLevel;
        this.dataColumns = dataColumns;
        this.rows = rows;
        this.truncated = truncated;
        this.reversePrint = reversePrint;
        this.data = data;
    }

    @Override public boolean isReversePrint() { return reversePrint; }
}
