package io.github.nikwenk.zpltoimage.model;

public final class FieldBlock {
    public final int maxWidth;
    public final int maxLines;
    public final int lineSpacing;
    public final TextAlignment alignment;

    public FieldBlock(int maxWidth, int maxLines, int lineSpacing, TextAlignment alignment) {
        this.maxWidth = maxWidth;
        this.maxLines = maxLines;
        this.lineSpacing = lineSpacing;
        this.alignment = alignment;
    }
}
