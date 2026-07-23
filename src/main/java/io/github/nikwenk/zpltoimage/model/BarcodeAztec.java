package io.github.nikwenk.zpltoimage.model;

public final class BarcodeAztec implements LabelElement {
    public final LabelPosition position;
    public final FontOrientation orientation;
    public final int magnification;
    /**
     * ^BO parameter 4, a combined size/mode selector: 1-99 is an error-correction
     * percentage, 101-104 picks a compact symbol, 201-232 pins the layer count.
     */
    public final int size;
    public final boolean reversePrint;
    public final String data;

    public BarcodeAztec(LabelPosition position, FontOrientation orientation, int magnification,
                        int size, boolean reversePrint, String data) {
        this.position = position;
        this.orientation = orientation;
        this.magnification = magnification;
        this.size = size;
        this.reversePrint = reversePrint;
        this.data = data;
    }

    @Override public boolean isReversePrint() { return reversePrint; }
}
