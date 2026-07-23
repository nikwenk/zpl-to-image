package io.github.nikwenk.zpltoimage.model;

import java.util.List;

public final class LabelInfo {
    public final int printWidth;
    public final boolean inverted;
    public final List<LabelElement> elements;

    public LabelInfo(int printWidth, boolean inverted, List<LabelElement> elements) {
        this.printWidth = printWidth;
        this.inverted = inverted;
        this.elements = List.copyOf(elements);
    }
}
