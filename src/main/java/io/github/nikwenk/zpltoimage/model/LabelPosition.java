package io.github.nikwenk.zpltoimage.model;

public final class LabelPosition {
    public final int x;
    public final int y;
    public final boolean calculateFromBottom;
    public final boolean automaticPosition;

    public static final LabelPosition ZERO = new LabelPosition(0, 0, false, false);

    public LabelPosition(int x, int y, boolean calculateFromBottom, boolean automaticPosition) {
        this.x = x;
        this.y = y;
        this.calculateFromBottom = calculateFromBottom;
        this.automaticPosition = automaticPosition;
    }

    public LabelPosition add(LabelPosition other) {
        return new LabelPosition(x + other.x, y + other.y, calculateFromBottom, automaticPosition);
    }
}
