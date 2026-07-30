package io.github.nikwenk.zpltoimage;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Guards the ^FP inter-character gap. No label among the golden references uses ^FP, so
 * {@link ZplTestdataTest} cannot catch a regression here.
 */
class FieldParameterTest {

  private static final RenderOptions OPTIONS = RenderOptions.builder()
      .widthMm(155)
      .heightMm(50)
      .dpmm(8)
      .grayscaleOutput(false)
      .build();

  private static String field(String fieldParameter, String text) {
    return "^XA^CI27" + fieldParameter + "^FT50,100^A0N,29,28^FD" + text + "^FS^XZ";
  }

  @Test
  void characterGapWidensTheFieldByOneGapBetweenEachCharacter() throws Exception {
    String text = "Firma Mustermann GmbH";
    int plain = Ink.width(render(field("", text)));
    int spaced = Ink.width(render(field("^FPH,4", text)));

    assertTrue(plain > 0, "Reference rendering must contain text");
    // The font is horizontally scaled (^A0N,29,28), so this also pins down that the gap is
    // applied in label dots rather than in the scaled glyph space.
    assertEquals(4 * (text.length() - 1), spaced - plain,
        "^FP must add its gap between the characters, in label dots");
  }

  @Test
  void gapOfZeroRendersIdenticallyToNoFieldParameter() throws Exception {
    int plain = Ink.width(render(field("", "GERMANY")));

    assertEquals(plain, Ink.width(render(field("^FPH,0", "GERMANY"))));
    assertEquals(plain, Ink.width(render(field("^FPH", "GERMANY"))), "Gap defaults to 0");
  }

  /** The gap is documented as 0 to 9999; a negative value must not pull glyphs together. */
  @Test
  void negativeGapIsClampedToZero() throws Exception {
    assertEquals(Ink.width(render(field("", "GERMANY"))),
        Ink.width(render(field("^FPH,-5", "GERMANY"))));
  }

  @Test
  void characterGapEndsAtTheFieldSeparator() throws Exception {
    // Only the first field carries ^FP; the second must keep its normal spacing.
    String zpl = "^XA^CI27^FPH,20^FT50,100^A0N,29,28^FDAAA^FS"
        + "^FT50,200^A0N,29,28^FDAAA^FS^XZ";
    String reference = "^XA^CI27^FT50,100^A0N,29,28^FDAAA^FS"
        + "^FT50,200^A0N,29,28^FDAAA^FS^XZ";

    assertEquals(20 * 2, Ink.width(render(zpl)) - Ink.width(render(reference)),
        "^FP must not leak into the field after ^FS");
  }

  private static BufferedImage render(String zpl) throws Exception {
    return ImageIO.read(new ByteArrayInputStream(ZplToImage.render(zpl, OPTIONS).png()));
  }

}
