package io.github.nikwenk.zpltoimage;

/** Configuration for rendering a ZPL label to PNG.
 * Dimensions and resolution are stored as millimetres and dots per millimetre;
 * the {@link Builder} also accepts cm ({@code widthCm}/{@code heightCm}),
 * inches ({@code widthInches}/{@code heightInches}) and dpi ({@code dpi}).
 * @param labelIndex  0-based index into the label list for multi-label ZPL.
 * @param enableInvertedLabels  Render labels flagged by ^POI upside-down. Off by default.
 * @param grayscaleOutput
Emit 8-bit grayscale preserving anti-aliasing instead of binary monochrome.
On by default — the smoother edges read better on screen. Set to {@code false}
for the pure black-and-white output a real printer produces.*/
public record RenderOptions(double labelWidthMm, double labelHeightMm, int dpmm, int labelIndex, boolean enableInvertedLabels, boolean grayscaleOutput) {

  public static final double DEFAULT_WIDTH_MM = 101.6; // 4 inches
  public static final double DEFAULT_HEIGHT_MM = 203.2; // 8 inches
  public static final int DEFAULT_DPMM = 8; // 203 dpi

  private static final double MM_PER_INCH = 25.4;

  public RenderOptions {
    if (labelWidthMm <= 0 || labelHeightMm <= 0) {
      throw new IllegalArgumentException("Label dimensions must be positive");
    }
    if (dpmm <= 0) {
      throw new IllegalArgumentException("dpmm must be positive");
    }
  }

  public static RenderOptions defaults() {
    return builder().build();
  }

  public static Builder builder() {
    return new Builder();
  }

  public static final class Builder {
    private double widthMm = DEFAULT_WIDTH_MM;
    private double heightMm = DEFAULT_HEIGHT_MM;
    private int dpmm = DEFAULT_DPMM;
    private int index = 0;
    private boolean enableInverted = false;
    private boolean grayscale = true;

    public Builder widthMm(double v) {
      widthMm = v;
      return this;
    }

    public Builder heightMm(double v) {
      heightMm = v;
      return this;
    }

    public Builder widthCm(double v) {
      widthMm = v * 10;
      return this;
    }

    public Builder heightCm(double v) {
      heightMm = v * 10;
      return this;
    }

    public Builder widthInches(double v) {
      widthMm = v * MM_PER_INCH;
      return this;
    }

    public Builder heightInches(double v) {
      heightMm = v * MM_PER_INCH;
      return this;
    }

    public Builder dpmm(int v) {
      dpmm = v;
      return this;
    }

    /**
     * Sets the resolution in dots per inch. ZPL rendering works in whole dots per
     * millimetre, so the value is rounded to the nearest dpmm — the standard Zebra
     * resolutions map exactly (152 dpi → 6, 203 → 8, 300 → 12, 600 → 24 dpmm).
     */
    public Builder dpi(int v) {
      long rounded = Math.round(v / MM_PER_INCH);
      if (rounded < 1) {
        throw new IllegalArgumentException("dpi must be at least 13 (one dot per mm)");
      }
      dpmm = (int) rounded;
      return this;
    }

    public Builder labelIndex(int v) {
      index = v;
      return this;
    }

    public Builder enableInvertedLabels(boolean v) {
      enableInverted = v;
      return this;
    }

    public Builder grayscaleOutput(boolean v) {
      grayscale = v;
      return this;
    }

    public RenderOptions build() {
      return new RenderOptions(widthMm, heightMm, dpmm, index, enableInverted, grayscale);
    }
  }
}
