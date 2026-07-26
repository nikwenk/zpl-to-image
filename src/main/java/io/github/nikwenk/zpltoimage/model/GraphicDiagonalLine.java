package io.github.nikwenk.zpltoimage.model;

/**
 * @param orientation  'R' = right-leaning, 'L' = left-leaning */
public record GraphicDiagonalLine(LabelPosition position, int width, int height, int borderThickness, LineColor lineColor, char orientation, boolean reversePrint) implements LabelElement {
}
