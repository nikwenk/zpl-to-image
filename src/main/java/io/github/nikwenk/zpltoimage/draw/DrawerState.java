package io.github.nikwenk.zpltoimage.draw;

import io.github.nikwenk.zpltoimage.model.TextField;

/** Tracks the running text cursor for ^FT commands issued without coordinates. */
final class DrawerState {
    private double autoPosX;
    private double autoPosY;

    /** Returns where this field should be drawn, honouring an inherited cursor position. */
    double[] getTextPosition(TextField text) {
        if (text.position.automaticPosition) return new double[]{autoPosX, autoPosY};
        return new double[]{text.position.x, text.position.y};
    }

    /** Advances the cursor past a field that has just been drawn. */
    void updateAutomaticTextPosition(TextField text, double width) {
        if (!text.position.calculateFromBottom) return;

        if (!text.position.automaticPosition) {
            autoPosX = text.position.x;
            autoPosY = text.position.y;
        }

        switch (text.font.orientation) {
            case R -> autoPosY += width;
            case I -> autoPosX -= width;
            case B -> autoPosY -= width;
            default -> autoPosX += width;
        }
    }
}
