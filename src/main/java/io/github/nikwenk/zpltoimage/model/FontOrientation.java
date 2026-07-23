package io.github.nikwenk.zpltoimage.model;

public enum FontOrientation {
    N(0), R(90), I(180), B(270);

    public final int degrees;

    FontOrientation(int degrees) {
        this.degrees = degrees;
    }

    public static FontOrientation fromChar(char c) {
        return switch (Character.toUpperCase(c)) {
            case 'R' -> R;
            case 'I' -> I;
            case 'B' -> B;
            default  -> N;
        };
    }
}
