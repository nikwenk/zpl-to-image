package io.github.nikwenk.zpltoimage.model;

public final class GraphicField implements LabelElement {
    public final LabelPosition position;
    /** Bitmap rows, already decoded from ASCII hex / run-length / :Z64: at parse time. */
    public final byte[] data;
    public final int totalByteCount;
    public final int rowByteCount;
    public final boolean reversePrint;
    public final int magnificationX;
    public final int magnificationY;

    public GraphicField(LabelPosition position, byte[] data, int totalByteCount, int rowByteCount,
                        boolean reversePrint, int magnificationX, int magnificationY) {
        this.position = position;
        this.data = data;
        this.totalByteCount = totalByteCount;
        this.rowByteCount = rowByteCount;
        this.reversePrint = reversePrint;
        this.magnificationX = magnificationX;
        this.magnificationY = magnificationY;
    }

    @Override public boolean isReversePrint() { return reversePrint; }
}
