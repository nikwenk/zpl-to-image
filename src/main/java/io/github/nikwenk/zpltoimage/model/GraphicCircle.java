package io.github.nikwenk.zpltoimage.model;

public final class GraphicCircle implements LabelElement {
    public final LabelPosition position;
    public final int diameter;
    public final int borderThickness;
    public final LineColor lineColor;
    public final boolean reversePrint;

    public GraphicCircle(LabelPosition position, int diameter, int borderThickness,
                         LineColor lineColor, boolean reversePrint) {
        this.position = position;
        this.diameter = diameter;
        this.borderThickness = borderThickness;
        this.lineColor = lineColor;
        this.reversePrint = reversePrint;
    }

    @Override public boolean isReversePrint() { return reversePrint; }
}
