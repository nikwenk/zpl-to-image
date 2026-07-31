package io.github.nikwenk.zpltoimage.model;

/**
 * @param block         null if no ^FB
 * @param characterGap  additional inter-character gap in dots, set by ^FP; 0 = normal spacing */
public record TextField(FontInfo font, LabelPosition position, FieldAlignment alignment, String text, FieldBlock block, boolean reversePrint, int characterGap) implements LabelElement {
}
