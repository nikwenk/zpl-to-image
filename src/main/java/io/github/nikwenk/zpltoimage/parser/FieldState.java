package io.github.nikwenk.zpltoimage.parser;

import io.github.nikwenk.zpltoimage.model.FieldAlignment;
import io.github.nikwenk.zpltoimage.model.FontInfo;
import io.github.nikwenk.zpltoimage.model.LabelPosition;

/**
 * Snapshot of the printer state at the time ^FS is encountered.
 * @param element  barcode config or FieldBlock, null = text field
 */
public record FieldState(boolean reversePrint, Object element, FontInfo font, LabelPosition position, FieldAlignment alignment, int moduleWidth, double widthRatio, int height, int currentCharset, int characterGap) {

  public static FieldState from(VirtualPrinter p) {
    return new FieldState(
        p.getReversePrint(),
        p.nextElementFieldElement,
        p.getNextFontOrDefault(),
        p.nextElementPosition,
        p.getNextAlignmentOrDefault(),
        p.defaultBarcodeDimensions.moduleWidth(),
        p.defaultBarcodeDimensions.widthRatio(),
        p.defaultBarcodeDimensions.height(),
        p.currentCharset,
        p.nextElementCharacterGap
    );
  }
}
