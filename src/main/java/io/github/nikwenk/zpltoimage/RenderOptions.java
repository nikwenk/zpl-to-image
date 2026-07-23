package io.github.nikwenk.zpltoimage;

/** Configuration for rendering a ZPL label to PNG. */
public final class RenderOptions {

    public static final double DEFAULT_WIDTH_MM  = 101.6; // 4 inches
    public static final double DEFAULT_HEIGHT_MM = 203.2; // 8 inches
    public static final int    DEFAULT_DPMM      = 8;

    public final double labelWidthMm;
    public final double labelHeightMm;
    public final int    dpmm;
    /** 0-based index into the label list for multi-label ZPL. */
    public final int    labelIndex;
    /** Render labels flagged by ^POI upside-down. Off by default. */
    public final boolean enableInvertedLabels;
    /**
     * Emit 8-bit grayscale preserving anti-aliasing instead of binary monochrome.
     * On by default — the smoother edges read better on screen. Set to {@code false}
     * for the pure black-and-white output a real printer produces.
     */
    public final boolean grayscaleOutput;

    public RenderOptions(double labelWidthMm, double labelHeightMm, int dpmm, int labelIndex,
                         boolean enableInvertedLabels, boolean grayscaleOutput) {
        if (labelWidthMm <= 0 || labelHeightMm <= 0) {
            throw new IllegalArgumentException("Label dimensions must be positive");
        }
        if (dpmm <= 0) {
            throw new IllegalArgumentException("dpmm must be positive");
        }
        this.labelWidthMm         = labelWidthMm;
        this.labelHeightMm        = labelHeightMm;
        this.dpmm                 = dpmm;
        this.labelIndex           = labelIndex;
        this.enableInvertedLabels = enableInvertedLabels;
        this.grayscaleOutput      = grayscaleOutput;
    }

    public static RenderOptions defaults() {
        return builder().build();
    }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private double  widthMm         = DEFAULT_WIDTH_MM;
        private double  heightMm        = DEFAULT_HEIGHT_MM;
        private int     dpmm            = DEFAULT_DPMM;
        private int     index           = 0;
        private boolean enableInverted  = false;
        private boolean grayscale       = true;

        public Builder widthMm(double v)             { widthMm = v; return this; }
        public Builder heightMm(double v)            { heightMm = v; return this; }
        public Builder dpmm(int v)                   { dpmm = v; return this; }
        public Builder labelIndex(int v)             { index = v; return this; }
        public Builder enableInvertedLabels(boolean v) { enableInverted = v; return this; }
        public Builder grayscaleOutput(boolean v)    { grayscale = v; return this; }

        public RenderOptions build() {
            return new RenderOptions(widthMm, heightMm, dpmm, index, enableInverted, grayscale);
        }
    }
}
