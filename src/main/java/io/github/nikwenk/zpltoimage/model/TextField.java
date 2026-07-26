package io.github.nikwenk.zpltoimage.model;

/**
 * @param block  null if no ^FB */
public record TextField(FontInfo font, LabelPosition position, FieldAlignment alignment, String text, FieldBlock block, boolean reversePrint) implements LabelElement {
}
