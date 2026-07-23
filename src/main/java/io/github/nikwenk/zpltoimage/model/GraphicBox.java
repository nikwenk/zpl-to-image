package io.github.nikwenk.zpltoimage.model;

public final class GraphicBox implements LabelElement {
    public final LabelPosition position;
    public final int width;
    public final int height;
    public final int borderThickness;
    public final LineColor lineColor;
    public final int cornerRounding;
    public final boolean reversePrint;

    public GraphicBox(LabelPosition position, int width, int height, int borderThickness,
                      LineColor lineColor, int cornerRounding, boolean reversePrint) {
        this.position = position;
        this.width = width;
        this.height = height;
        this.borderThickness = borderThickness;
        this.lineColor = lineColor;
        this.cornerRounding = cornerRounding;
        this.reversePrint = reversePrint;
    }

    @Override public boolean isReversePrint() { return reversePrint; }
}
