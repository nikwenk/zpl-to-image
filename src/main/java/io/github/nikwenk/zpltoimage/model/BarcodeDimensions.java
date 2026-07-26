package io.github.nikwenk.zpltoimage.model;

public record BarcodeDimensions(int moduleWidth, int height, double widthRatio) {
  public static final BarcodeDimensions DEFAULT = new BarcodeDimensions(2, 10, 3.0);

}
