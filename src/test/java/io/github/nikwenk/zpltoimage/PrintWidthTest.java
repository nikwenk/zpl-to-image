package io.github.nikwenk.zpltoimage;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/** Covers ^PW: it limits the printable dots without moving the origin. */
class PrintWidthTest {

  private static final int DPMM = 8;

  /** Two boxes 250 dots apart, the second one ending exactly on the print width. */
  private static final String SAMPLE =
      "^XA^PW300^FO0,10^GB50,50,50^FS^FO250,10^GB50,50,50^FS^XZ";

  /**
   * ^FO is measured from the label home position, which ^PW does not move (guide p. 329):
   * a wider label must leave the content where it is and only add empty space on the right.
   */
  @Test
  void contentStaysAtItsCoordinatesWhenTheLabelGetsWider() throws Exception {
    int[] narrow = Ink.bounds(render(SAMPLE, 50));
    int[] wide = Ink.bounds(render(SAMPLE, 150));

    assertNotNull(narrow, "Sample must draw something");
    assertArrayEquals(narrow, wide, "Label size must not move the content");
  }

  /** Dots past the print width are outside the printable area and stay blank. */
  @Test
  void contentPastThePrintWidthIsClipped() throws Exception {
    int[] ink = Ink.bounds(render("^XA^PW300^FO250,10^GB200,50,50^FS^XZ", 100));

    assertNotNull(ink, "The printable part of the box must still be drawn");
    assertArrayEquals(new int[] { 250, 10, 299, 59 }, ink);
  }

  private static BufferedImage render(String zpl, double widthMm) throws Exception {
    RenderResult result = ZplToImage.render(zpl, RenderOptions.builder()
        .widthMm(widthMm).heightMm(100).dpmm(DPMM).grayscaleOutput(false).build());
    return ImageIO.read(new ByteArrayInputStream(result.png()));
  }
}
