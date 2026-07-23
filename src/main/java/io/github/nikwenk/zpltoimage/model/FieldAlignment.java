package io.github.nikwenk.zpltoimage.model;

/**
 * Origin alignment from the third parameter of ^FO / ^FT, written as a digit.
 * This is not the same as {@link TextAlignment}, which controls line alignment inside ^FB.
 */
public enum FieldAlignment {
    LEFT, RIGHT,
    /** Alignment follows the writing direction of the field data. */
    AUTO;

    /** Returns null when the field is absent or not one of the defined codes. */
    public static FieldAlignment fromZplCode(String s) {
        if (s == null || s.trim().isEmpty()) return null;
        return switch (s.trim()) {
            case "0" -> LEFT;
            case "1" -> RIGHT;
            case "2" -> AUTO;
            default  -> null;
        };
    }
}
