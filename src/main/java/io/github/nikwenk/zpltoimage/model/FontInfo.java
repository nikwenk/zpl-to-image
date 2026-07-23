package io.github.nikwenk.zpltoimage.model;

import java.util.Map;

public final class FontInfo {
    public final String name;
    public final double width;
    public final double height;
    public final FontOrientation orientation;
    /** Font downloaded via ~DU and selected by ^A / ^CW; null means use a built-in font. */
    public final java.awt.Font customFont;

    // Base sizes (height, width) for bitmap fonts that cannot be freely scaled
    private static final Map<String, double[]> BITMAP_FONT_SIZES = Map.of(
        "A", new double[]{9, 5},
        "B", new double[]{11, 7},
        "C", new double[]{18, 10},
        "D", new double[]{18, 10},
        "E", new double[]{28, 15},
        "F", new double[]{26, 13},
        "G", new double[]{60, 40},
        "H", new double[]{21, 13},
        "GS", new double[]{24, 24}
    );

    public static final FontInfo DEFAULT = new FontInfo("A", 0, 0, FontOrientation.N);

    public FontInfo(String name, double width, double height, FontOrientation orientation) {
        this(name, width, height, orientation, null);
    }

    public FontInfo(String name, double width, double height, FontOrientation orientation,
                    java.awt.Font customFont) {
        this.name = name;
        this.width = width;
        this.height = height;
        this.orientation = orientation;
        this.customFont = customFont;
    }

    public boolean isStandardFont() {
        return "0".equals(name) || BITMAP_FONT_SIZES.containsKey(name);
    }

    public double getSize() {
        return height;
    }

    public double getScaleX() {
        if (height == 0) return 1.0;
        // Font "0" and "GS" are square; all others use a 2:1 ratio tweak for TTF rendering
        double ratio = ("0".equals(name) || "GS".equals(name)) ? 1.0 : 2.0;
        return ratio * width / height;
    }

    public FontInfo withAdjustedSizes() {
        // Downloaded TTFs scale freely, like font "0" — never snap them to bitmap sizes.
        double[] orgSize = customFont != null ? null : BITMAP_FONT_SIZES.get(name);
        if (orgSize == null) {
            // Scalable font — font "0"
            double w = width == 0 ? height : width;
            double h = height == 0 ? width : height;
            w = Math.max(w, 10);
            h = Math.max(h, 10);
            return new FontInfo(name, w, h, orientation, customFont);
        }

        double orgH = orgSize[0], orgW = orgSize[1];

        if (width == 0 && height == 0) {
            return new FontInfo(name, orgW, orgH, orientation, customFont);
        }

        double adjW = width;
        double adjH = height;

        if (adjW == 0) {
            adjW = orgW * Math.max(Math.round(adjH / orgH), 1);
        } else {
            adjW = orgW * Math.max(Math.round(adjW / orgW), 1);
        }

        if (adjH == 0) {
            adjH = orgH * Math.max(Math.round(adjW / orgW), 1);
        } else {
            adjH = orgH * Math.max(Math.round(adjH / orgH), 1);
        }

        return new FontInfo(name, adjW, adjH, orientation, customFont);
    }
}
