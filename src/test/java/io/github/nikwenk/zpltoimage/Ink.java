package io.github.nikwenk.zpltoimage;

import java.awt.image.BufferedImage;

/**
 * Pixel measurements on a rendered label, shared by the tests that assert on geometry rather
 * than on a golden image.
 */
final class Ink {

  /** Grey level below which a pixel counts as printed. */
  private static final int THRESHOLD = 250;

  private Ink() {
  }

  private static boolean isInk(BufferedImage img, int x, int y) {
    return (img.getRGB(x, y) & 0xFF) < THRESHOLD;
  }

  /** Bounding box {@code {minX, minY, maxX, maxY}} of the printed pixels, or null if blank. */
  static int[] bounds(BufferedImage img) {
    int minX = Integer.MAX_VALUE;
    int minY = Integer.MAX_VALUE;
    int maxX = -1;
    int maxY = -1;

    for (int y = 0; y < img.getHeight(); y++) {
      for (int x = 0; x < img.getWidth(); x++) {
        if (isInk(img, x, y)) {
          minX = Math.min(minX, x);
          maxX = Math.max(maxX, x);
          minY = Math.min(minY, y);
          maxY = Math.max(maxY, y);
        }
      }
    }
    return maxX < 0 ? null : new int[] { minX, minY, maxX, maxY };
  }

  /** Horizontal extent of the printed pixels, or 0 if nothing was drawn. */
  static int width(BufferedImage img) {
    int[] box = bounds(img);
    return box == null ? 0 : box[2] - box[0] + 1;
  }

  /** Number of printed pixels in rows {@code [fromY, toY)}. */
  static int countInRows(BufferedImage img, int fromY, int toY) {
    int count = 0;
    for (int y = fromY; y < toY; y++) {
      for (int x = 0; x < img.getWidth(); x++) {
        if (isInk(img, x, y)) {
          count++;
        }
      }
    }
    return count;
  }
}
