package io.github.nikwenk.zpltoimage.draw;

import io.github.nikwenk.zpltoimage.model.FieldAlignment;
import io.github.nikwenk.zpltoimage.model.FieldBlock;
import io.github.nikwenk.zpltoimage.model.FontInfo;
import io.github.nikwenk.zpltoimage.model.TextField;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.font.FontRenderContext;
import java.awt.font.LineMetrics;
import java.awt.font.TextLayout;
import java.awt.geom.AffineTransform;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Draws text fields, including ^FB block wrapping and alignment. */
final class TextRenderer {

    private TextRenderer() {}

    static void draw(Graphics2D g, TextField tf, DrawerState state) {
        FontInfo fi = tf.font;
        g.setFont(Fonts.resolve(fi).deriveFont((float) fi.getSize()));
        g.setColor(Color.BLACK);

        FontRenderContext frc = g.getFontRenderContext();
        double scaleX = fi.getScaleX();

        // Font B is uppercase-only on real printers
        String text = "B".equals(fi.name) ? tf.text.toUpperCase(Locale.ROOT) : tf.text;

        double h = fontHeight(g, frc);
        double w = textWidth(g, frc, text) * scaleX;

        double[] anchor = topLeftPos(tf, w, h, state);
        state.updateAutomaticTextPosition(tf, w);

        double pivotX = anchor[0], pivotY = anchor[1];

        AffineTransform saved = g.getTransform();
        if (fi.orientation.degrees != 0) {
            g.rotate(Math.toRadians(fi.orientation.degrees), pivotX, pivotY);
        }
        if (scaleX != 1.0) g.scale(scaleX, 1.0);

        double drawX = pivotX / scaleX;

        if (tf.block != null) {
            drawBlock(g, text, tf, frc, scaleX, drawX, pivotY);
        } else {
            drawAligned(g, text, drawX, pivotY, fieldAnchor(tf.alignment), frc);
        }

        g.setTransform(saved);
    }

    /** Field-level alignment only ever right-anchors; AUTO behaves like LEFT. */
    private static double fieldAnchor(FieldAlignment alignment) {
        return alignment == FieldAlignment.RIGHT ? 1.0 : 0.0;
    }

    /** Turns the field origin into a draw anchor. */
    private static double[] topLeftPos(TextField tf, double w, double h, DrawerState state) {
        double[] pos = state.getTextPosition(tf);
        double x = pos[0], y = pos[1];

        double lines = 1, spacing = 0;
        if (tf.block != null) {
            lines = Math.max(tf.block.maxLines, 1);
            spacing = tf.block.lineSpacing;
            w = tf.block.maxWidth;
        }

        if (!tf.position.calculateFromBottom) {
            return switch (tf.font.orientation) {
                case R -> new double[]{x + h / 4, y};
                case I -> new double[]{x + w, y + h / 4};
                case B -> new double[]{x + 3 * h / 4, y + w};
                default -> new double[]{x, y + 3 * h / 4};
            };
        }

        // ^FT anchors the last line, so multi-line blocks start further back.
        double offset = (lines - 1) * (h + spacing);
        return switch (tf.font.orientation) {
            case R -> new double[]{x + offset, y};
            case I -> new double[]{x, y + offset};
            case B -> new double[]{x - offset, y};
            default -> new double[]{x, y - offset};
        };
    }

    private static void drawBlock(Graphics2D g, String text, TextField tf,
                                  FontRenderContext frc, double scaleX, double ox, double oy) {
        FieldBlock block = tf.block;
        double maxWidth = block.maxWidth / scaleX;
        double lineH = fontHeight(g, frc);
        double spacing = lineH + block.lineSpacing;
        int maxLines = Math.max(block.maxLines, 1);

        // A right-anchored field puts its origin at the block's right edge, so the block
        // starts a full width earlier; the ^FB alignment then re-anchors each line inside it.
        double x = ox - fieldAnchor(tf.alignment) * maxWidth;
        double lineAnchor;
        switch (block.alignment) {
            case CENTER -> { lineAnchor = 0.5; x += maxWidth / 2; }
            case RIGHT  -> { lineAnchor = 1.0; x += maxWidth; }
            default     -> lineAnchor = 0.0;   // LEFT and JUSTIFIED both start at the edge
        }

        String[] lines = wrap(g, text, maxWidth, frc);
        double drawY = oy;

        for (int i = 0; i < Math.min(lines.length, maxLines); i++) {
            drawAligned(g, lines[i], x, drawY, lineAnchor, frc);
            drawY += spacing;
        }
    }

    /** Draws {@code text} so that {@code anchor} (0=left, 0.5=centre, 1=right) sits at {@code x}. */
    private static void drawAligned(Graphics2D g, String text, double x, double y,
                                    double anchor, FontRenderContext frc) {
        double drawX = x - anchor * textWidth(g, frc, text);
        g.drawString(text, (float) drawX, (float) y);
    }

    private static double textWidth(Graphics2D g, FontRenderContext frc, String text) {
        if (text.isEmpty()) return 0;
        return new TextLayout(text, g.getFont(), frc).getAdvance();
    }

    /** The face line height — every vertical offset is based on it, independent of the string. */
    private static double fontHeight(Graphics2D g, FontRenderContext frc) {
        LineMetrics lm = g.getFont().getLineMetrics("", frc);
        return lm.getAscent() + lm.getDescent() + lm.getLeading();
    }

    private static String[] wrap(Graphics2D g, String text, double maxWidth, FontRenderContext frc) {
        List<String> lines = new ArrayList<>();
        for (String paragraph : text.split("\n", -1)) {
            StringBuilder line = new StringBuilder();
            for (String word : paragraph.split(" ", -1)) {
                String candidate = line.isEmpty() ? word : line + " " + word;
                if (textWidth(g, frc, candidate) <= maxWidth) {
                    line = new StringBuilder(candidate);
                } else {
                    if (!line.isEmpty()) lines.add(line.toString());
                    line = new StringBuilder(word);
                }
            }
            lines.add(line.toString());
        }
        return lines.toArray(new String[0]);
    }
}
