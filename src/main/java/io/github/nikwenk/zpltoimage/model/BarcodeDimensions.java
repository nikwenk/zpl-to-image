package io.github.nikwenk.zpltoimage.model;

public final class BarcodeDimensions {
    public final int moduleWidth;
    public final int height;
    public final double widthRatio;

    public static final BarcodeDimensions DEFAULT = new BarcodeDimensions(2, 10, 3.0);

    public BarcodeDimensions(int moduleWidth, int height, double widthRatio) {
        this.moduleWidth = moduleWidth;
        this.height = height;
        this.widthRatio = widthRatio;
    }
}
