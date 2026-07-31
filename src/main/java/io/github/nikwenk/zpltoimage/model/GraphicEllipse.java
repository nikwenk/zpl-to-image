package io.github.nikwenk.zpltoimage.model;

public record GraphicEllipse(LabelPosition position, int width, int height, int borderThickness, LineColor lineColor, boolean reversePrint) implements LabelElement {
}
