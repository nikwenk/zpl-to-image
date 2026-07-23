package io.github.nikwenk.zpltoimage.parser;

import io.github.nikwenk.zpltoimage.model.*;

/**
 * Snapshot of the printer state at the time ^FS is encountered.
 * Equivalent to Go's FieldInfo struct.
 */
public final class FieldState {
    public final boolean reversePrint;
    public final Object element;       // barcode config or FieldBlock, null = text field
    public final FontInfo font;
    public final LabelPosition position;
    public final FieldAlignment alignment;
    public final int moduleWidth;
    public final double widthRatio;
    public final int height;
    public final int currentCharset;

    public FieldState(boolean reversePrint, Object element, FontInfo font, LabelPosition position,
                      FieldAlignment alignment, int moduleWidth, double widthRatio, int height,
                      int currentCharset) {
        this.reversePrint = reversePrint;
        this.element = element;
        this.font = font;
        this.position = position;
        this.alignment = alignment;
        this.moduleWidth = moduleWidth;
        this.widthRatio = widthRatio;
        this.height = height;
        this.currentCharset = currentCharset;
    }

    public static FieldState from(VirtualPrinter p) {
        return new FieldState(
            p.getReversePrint(),
            p.nextElementFieldElement,
            p.getNextFontOrDefault(),
            p.nextElementPosition,
            p.getNextAlignmentOrDefault(),
            p.defaultBarcodeDimensions.moduleWidth,
            p.defaultBarcodeDimensions.widthRatio,
            p.defaultBarcodeDimensions.height,
            p.currentCharset
        );
    }
}
