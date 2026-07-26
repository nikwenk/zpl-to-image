package io.github.nikwenk.zpltoimage.model;

/**
 * @param mode  N=no check, U=UCC check, A=auto, D=UCC/EAN */
public record Barcode128(LabelPosition position, FontOrientation orientation, int height, int moduleWidth, boolean line, boolean lineAbove, boolean checkDigit, char mode, boolean reversePrint, String data) implements LabelElement {
}
