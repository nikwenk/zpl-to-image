package io.github.nikwenk.zpltoimage.draw;

import io.github.nikwenk.zpltoimage.model.GraphicBox;
import io.github.nikwenk.zpltoimage.model.GraphicCircle;
import io.github.nikwenk.zpltoimage.model.GraphicDiagonalLine;
import io.github.nikwenk.zpltoimage.model.GraphicField;
import io.github.nikwenk.zpltoimage.model.LineColor;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

/** Draws the geometric primitives and inline bitmaps: ^GB ^GC ^GD ^GF. */
final class ShapeRenderer {

    private ShapeRenderer() {}

    static void drawBox(Graphics2D g, GraphicBox box) {
        float border = box.borderThickness;
        float width  = Math.max(box.width,  border);
        float height = Math.max(box.height, border);

        float offset = border / 2f;
        float x = box.position.x + offset;
        float y = box.position.y + offset;
        float w = width  - border;
        float h = height - border;

        g.setColor(lineColor(box.lineColor));

        if (box.cornerRounding > 0) {
            drawRoundedBox(g, box.position.x, box.position.y, width, height, box.cornerRounding, border);
        } else {
            g.setStroke(new BasicStroke(border, BasicStroke.CAP_SQUARE, BasicStroke.JOIN_MITER));
            if (w == 0 && h == 0) { w = 1; h = 1; }
            g.draw(new Line2D.Float(x, y, x + w, y));
            g.draw(new Line2D.Float(x + w, y, x + w, y + h));
            g.draw(new Line2D.Float(x + w, y + h, x, y + h));
            g.draw(new Line2D.Float(x, y + h, x, y));
        }
    }

    // Filled outer rectangle with the inner area subtracted, leaving a border-wide band.
    private static void drawRoundedBox(Graphics2D g, float px, float py,
                                       float w, float h, int rounding, float border) {
        float r1 = rounding * Math.min(w, h) / 16f;
        Area area = new Area(new RoundRectangle2D.Float(px, py, w, h, r1 * 2, r1 * 2));

        float r2 = rounding * Math.min(w - 2 * border, h - 2 * border) / 16f;
        if (r2 > 0) {
            Shape inner = new RoundRectangle2D.Float(
                px + border, py + border, w - 2 * border, h - 2 * border, r2 * 2, r2 * 2);
            area.subtract(new Area(inner));
        }
        g.fill(area);
    }

    static void drawCircle(Graphics2D g, GraphicCircle circle) {
        float border = circle.borderThickness;
        float offset = border / 2f;
        g.setColor(lineColor(circle.lineColor));
        g.setStroke(new BasicStroke(border, BasicStroke.CAP_SQUARE, BasicStroke.JOIN_MITER));
        g.draw(new Ellipse2D.Float(
            circle.position.x + offset,
            circle.position.y + offset,
            circle.diameter - border,
            circle.diameter - border));
    }

    static void drawDiagonalLine(Graphics2D g, GraphicDiagonalLine d) {
        float x = d.position.x, y = d.position.y;
        float w = d.width, h = d.height, b = d.borderThickness;

        g.setColor(lineColor(d.lineColor));

        // A filled band of width `b`; 'L' slants like "\", anything else like "/".
        Path2D.Float path = new Path2D.Float();
        if (d.orientation == 'L') {
            path.moveTo(x, y);
            path.lineTo(x + b, y);
            path.lineTo(x + b + w, y + h);
            path.lineTo(x + w, y + h);
        } else {
            path.moveTo(x, y + h);
            path.lineTo(x + b, y + h);
            path.lineTo(x + b + w, y);
            path.lineTo(x + w, y);
        }
        path.closePath();
        g.fill(path);
    }

    static void drawField(Graphics2D g, GraphicField gf) {
        if (gf.rowByteCount <= 0 || gf.data == null || gf.data.length == 0) return;

        int dataLen = gf.totalByteCount > 0 ? Math.min(gf.totalByteCount, gf.data.length) : gf.data.length;
        int width  = gf.rowByteCount * 8;
        int height = dataLen / gf.rowByteCount;
        if (height <= 0) return;

        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int idx = y * gf.rowByteCount + x / 8;
                if (idx >= gf.data.length) continue;
                if (((gf.data[idx] >> (7 - x % 8)) & 1) != 0) {
                    img.setRGB(x, y, 0xFF000000);
                }
            }
        }

        int magX = Math.max(gf.magnificationX, 1);
        int magY = Math.max(gf.magnificationY, 1);
        g.drawImage(img, gf.position.x, gf.position.y, width * magX, height * magY, null);
    }

    private static Color lineColor(LineColor c) {
        return c == LineColor.WHITE ? Color.WHITE : Color.BLACK;
    }
}
