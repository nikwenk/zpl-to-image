package io.github.nikwenk.zpltoimage.model;

public final class TextField implements LabelElement {
    public final FontInfo font;
    public final LabelPosition position;
    public final FieldAlignment alignment;
    public final String text;
    public final FieldBlock block;  // null if no ^FB
    public final boolean reversePrint;

    public TextField(FontInfo font, LabelPosition position, FieldAlignment alignment,
                     String text, FieldBlock block, boolean reversePrint) {
        this.font = font;
        this.position = position;
        this.alignment = alignment;
        this.text = text;
        this.block = block;
        this.reversePrint = reversePrint;
    }

    @Override public boolean isReversePrint() { return reversePrint; }
}
