package io.github.nikwenk.zpltoimage.draw;

import io.github.nikwenk.zpltoimage.model.FontOrientation;
import io.github.nikwenk.zpltoimage.model.LabelPosition;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

/**
 * Turns a field origin plus an element size into actual canvas coordinates.
 *
 * <p>Used by every element type that renders into an image first (barcodes, bitmaps),
 * so the ^FT anchoring and rotation rules exist in exactly one place.
 */
final class Placement {

    private Placement() {}

    /**
     * For ^FT the origin marks the far edge rather than the top-left corner, so the image
     * is shifted back by its own size. ^FO positions are returned unchanged.
     */
    static int[] adjustPosition(int width, int height, LabelPosition pos, FontOrientation ori) {
        int x = pos.x, y = pos.y;
        if (!pos.calculateFromBottom) return new int[]{x, y};

        switch (ori) {
            case N -> y = Math.max(y - height, 0);
            case I -> x -= width;
            case B -> { x = Math.max(x - height, 0); y -= width; }
            case R -> { }
        }
        return new int[]{x, y};
    }

    /**
     * Rotates around the draw origin and translates so the rotated image still occupies
     * the box that starts at that origin.
     */
    static void applyRotation(Graphics2D g, int x, int y, int width, int height, FontOrientation ori) {
        if (ori.degrees == 0) return;
        g.rotate(Math.toRadians(ori.degrees), x, y);
        switch (ori) {
            case R -> g.translate(0, -height);
            case I -> g.translate(-width, -height);
            case B -> g.translate(-width, 0);
            default -> { }
        }
    }

    /** Places a pre-rendered element image, honouring ^FT anchoring and field rotation. */
    static void drawImage(Graphics2D g, BufferedImage img, LabelPosition pos, FontOrientation orient) {
        int[] p = adjustPosition(img.getWidth(), img.getHeight(), pos, orient);
        AffineTransform saved = g.getTransform();
        applyRotation(g, p[0], p[1], img.getWidth(), img.getHeight(), orient);
        g.drawImage(img, p[0], p[1], null);
        g.setTransform(saved);
    }

    /** Renders a module grid, one cell scaled to {@code scaleX} × {@code scaleY} pixels. */
    static BufferedImage gridToImage(boolean[][] grid, int scaleX, int scaleY) {
        int h = grid.length, w = grid[0].length;
        BufferedImage img = new BufferedImage(w * scaleX, h * scaleY, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        try {
            g.setColor(Color.BLACK);
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < grid[y].length; x++) {
                    if (grid[y][x]) g.fillRect(x * scaleX, y * scaleY, scaleX, scaleY);
                }
            }
        } finally {
            g.dispose();
        }
        return img;
    }
}
