package io.github.nikwenk.zpltoimage.model;

public enum LineColor {
    BLACK, WHITE;

    public static LineColor fromChar(char c) {
        return Character.toUpperCase(c) == 'W' ? WHITE : BLACK;
    }
}
