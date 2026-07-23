package io.github.nikwenk.zpltoimage.model;

/**
 * Line alignment inside a ^FB text block, written as a letter.
 * Distinct from {@link FieldAlignment}, which positions the field origin itself.
 */
public enum TextAlignment {
    LEFT, RIGHT, JUSTIFIED, CENTER;

    public static TextAlignment fromZplCode(String s) {
        if (s == null || s.isEmpty()) return LEFT;
        return switch (Character.toUpperCase(s.charAt(0))) {
            case 'R' -> RIGHT;
            case 'J' -> JUSTIFIED;
            case 'C' -> CENTER;
            default  -> LEFT;
        };
    }
}
