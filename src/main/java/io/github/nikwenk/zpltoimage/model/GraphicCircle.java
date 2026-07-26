package io.github.nikwenk.zpltoimage.model;

public record GraphicCircle(LabelPosition position, int diameter, int borderThickness, LineColor lineColor, boolean reversePrint) implements LabelElement {
}
