package io.github.nikwenk.zpltoimage.draw;

import java.awt.*;
import java.awt.font.FontRenderContext;
import java.awt.font.LineMetrics;
import java.awt.font.TextLayout;
import java.awt.geom.AffineTransform;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import io.github.nikwenk.zpltoimage.model.FieldAlignment;
import io.github.nikwenk.zpltoimage.model.FieldBlock;
import io.github.nikwenk.zpltoimage.model.FontInfo;
import io.github.nikwenk.zpltoimage.model.TextField;

/** Draws text fields, including ^FB block wrapping and alignment. */
final class TextRenderer {

  private TextRenderer() {
  }

  static void draw(Graphics2D g, TextField tf, DrawerState state) {
    FontInfo fi = tf.font();
    g.setFont(Fonts.resolve(fi).deriveFont((float) fi.getSize()));
    g.setColor(Color.BLACK);

    FontRenderContext frc = g.getFontRenderContext();
    double scaleX = fi.getScaleX();

    // Font B is uppercase-only on real printers
    String text = "B".equals(fi.name()) ? tf.text().toUpperCase(Locale.ROOT) : tf.text();

    // ^FD's \& breaks a line in any field, not just a ^FB one; a block re-wraps the text
    // itself, a plain field only stacks the lines.
    String[] lines = tf.block() == null ? text.split("\n", -1) : null;

    // ^FP states its gap in label dots. Everything below runs inside the horizontally
    // scaled space the glyphs live in, so the gap is pre-divided by that scale to come
    // back out as the requested number of dots.
    double gap = tf.characterGap() / scaleX;

    double h = fontHeight(g, frc);
    double w = (tf.block() != null
        ? textWidth(g, frc, text, gap)
        : widestLine(g, frc, lines, gap)) * scaleX;

    double[] anchor = topLeftPos(tf, w, h, state);
    state.updateAutomaticTextPosition(tf, w);

    double pivotX = anchor[0], pivotY = anchor[1];

    AffineTransform saved = g.getTransform();
    if (fi.orientation().degrees != 0) {
      g.rotate(Math.toRadians(fi.orientation().degrees), pivotX, pivotY);
    }
    if (scaleX != 1.0) {
      g.scale(scaleX, 1.0);
    }

    double drawX = pivotX / scaleX;

    if (tf.block() != null) {
      drawBlock(g, text, tf, frc, scaleX, drawX, pivotY, gap);
    } else {
      double lineAnchor = fieldAnchor(tf.alignment());
      double drawY = pivotY;
      for (String line : lines) {
        drawAligned(g, line, drawX, drawY, lineAnchor, frc, gap);
        drawY += h;
      }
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
    if (tf.block() != null) {
      lines = Math.max(tf.block().maxLines(), 1);
      spacing = tf.block().lineSpacing();
      w = tf.block().maxWidth();
    }

    if (!tf.position().calculateFromBottom()) {
      return switch (tf.font().orientation()) {
        case R -> new double[] { x + h / 4, y };
        case I -> new double[] { x + w, y + h / 4 };
        case B -> new double[] { x + 3 * h / 4, y + w };
        default -> new double[] { x, y + 3 * h / 4 };
      };
    }

    // ^FT anchors the last line, so multi-line blocks start further back.
    double offset = (lines - 1) * (h + spacing);
    return switch (tf.font().orientation()) {
      case R -> new double[] { x + offset, y };
      case I -> new double[] { x, y + offset };
      case B -> new double[] { x - offset, y };
      default -> new double[] { x, y - offset };
    };
  }

  private static void drawBlock(Graphics2D g, String text, TextField tf,
      FontRenderContext frc, double scaleX, double ox, double oy, double gap) {
    FieldBlock block = tf.block();
    double maxWidth = block.maxWidth() / scaleX;
    double lineH = fontHeight(g, frc);
    double spacing = lineH + block.lineSpacing();
    int maxLines = Math.max(block.maxLines(), 1);

    // A right-anchored field puts its origin at the block's right edge, so the block
    // starts a full width earlier; the ^FB alignment then re-anchors each line inside it.
    double x = ox - fieldAnchor(tf.alignment()) * maxWidth;
    double lineAnchor;
    switch (block.alignment()) {
      case CENTER -> {
        lineAnchor = 0.5;
        x += maxWidth / 2;
      }
      case RIGHT -> {
        lineAnchor = 1.0;
        x += maxWidth;
      }
      default -> lineAnchor = 0.0;   // LEFT and JUSTIFIED both start at the edge
    }

    String[] lines = wrap(g, text, maxWidth, frc, gap);
    double drawY = oy;

    for (int i = 0; i < Math.min(lines.length, maxLines); i++) {
      drawAligned(g, lines[i], x, drawY, lineAnchor, frc, gap);
      drawY += spacing;
    }
  }

  /** Draws {@code text} so that {@code anchor} (0=left, 0.5=centre, 1=right) sits at {@code x}. */
  private static void drawAligned(Graphics2D g, String text, double x, double y,
      double anchor, FontRenderContext frc, double gap) {
    double drawX = x - anchor * textWidth(g, frc, text, gap);
    if (gap == 0) {
      g.drawString(text, (float) drawX, (float) y);
      return;
    }

    // ^FP widens every character cell, so the glyphs have to be placed one at a time.
    for (int i = 0; i < text.length(); ) {
      int next = text.offsetByCodePoints(i, 1);
      String character = text.substring(i, next);
      g.drawString(character, (float) drawX, (float) y);
      drawX += textWidth(g, frc, character, 0) + gap;
      i = next;
    }
  }

  /** A multi-line field is as wide as its widest line; measuring across the breaks is not. */
  private static double widestLine(Graphics2D g, FontRenderContext frc, String[] lines,
      double gap) {
    double widest = 0;
    for (String line : lines) {
      widest = Math.max(widest, textWidth(g, frc, line, gap));
    }
    return widest;
  }

  private static double textWidth(Graphics2D g, FontRenderContext frc, String text, double gap) {
    if (text.isEmpty()) {
      return 0;
    }
    double advance = new TextLayout(text, g.getFont(), frc).getAdvance();
    if (gap == 0) {
      return advance;
    }
    // ^FP puts its gap between the characters, so one less than the character count
    return advance + gap * (text.codePointCount(0, text.length()) - 1);
  }

  /** The face line height — every vertical offset is based on it, independent of the string. */
  private static double fontHeight(Graphics2D g, FontRenderContext frc) {
    LineMetrics lm = g.getFont().getLineMetrics("", frc);
    return lm.getAscent() + lm.getDescent() + lm.getLeading();
  }

  private static String[] wrap(Graphics2D g, String text, double maxWidth, FontRenderContext frc,
      double gap) {
    List<String> lines = new ArrayList<>();
    for (String paragraph : text.split("\n", -1)) {
      StringBuilder line = new StringBuilder();
      for (String word : paragraph.split(" ", -1)) {
        String candidate = line.isEmpty() ? word : line + " " + word;
        if (textWidth(g, frc, candidate, gap) <= maxWidth) {
          line = new StringBuilder(candidate);
        } else {
          if (!line.isEmpty()) {
            lines.add(line.toString());
          }
          line = new StringBuilder(word);
        }
      }
      lines.add(line.toString());
    }
    return lines.toArray(new String[0]);
  }
}
