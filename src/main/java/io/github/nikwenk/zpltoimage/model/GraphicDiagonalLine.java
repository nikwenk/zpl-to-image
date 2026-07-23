package io.github.nikwenk.zpltoimage.model;

public final class GraphicDiagonalLine implements LabelElement {
    public final LabelPosition position;
    public final int width;
    public final int height;
    public final int borderThickness;
    public final LineColor lineColor;
    // 'R' = right-leaning, 'L' = left-leaning
    public final char orientation;
    public final boolean reversePrint;

    public GraphicDiagonalLine(LabelPosition position, int width, int height, int borderThickness,
                                LineColor lineColor, char orientation, boolean reversePrint) {
        this.position = position;
        this.width = width;
        this.height = height;
        this.borderThickness = borderThickness;
        this.lineColor = lineColor;
        this.orientation = orientation;
        this.reversePrint = reversePrint;
    }

    @Override public boolean isReversePrint() { return reversePrint; }
}
