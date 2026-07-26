package io.github.nikwenk.zpltoimage.model;

public record BarcodePdf417(LabelPosition position, FontOrientation orientation, int height, int moduleWidth, int securityLevel, int dataColumns, int rows, boolean truncated, boolean reversePrint, String data) implements LabelElement {
}
