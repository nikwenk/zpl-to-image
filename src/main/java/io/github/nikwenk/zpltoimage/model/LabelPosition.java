package io.github.nikwenk.zpltoimage.model;

public record LabelPosition(int x, int y, boolean calculateFromBottom, boolean automaticPosition) {
  public static final LabelPosition ZERO = new LabelPosition(0, 0, false, false);

  public LabelPosition add(LabelPosition other) {
    return new LabelPosition(x + other.x, y + other.y, calculateFromBottom, automaticPosition);
  }
}
