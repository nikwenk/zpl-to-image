package io.github.nikwenk.zpltoimage.model;

public record GraphicBox(LabelPosition position, int width, int height, int borderThickness, LineColor lineColor, int cornerRounding, boolean reversePrint) implements LabelElement {
}
