package io.github.nikwenk.zpltoimage;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Covers {@link RenderOptions#autoSize()}: the output size comes from the drawn content. */
class AutoSizeTest {

  private static final int DPMM = 8;
  private static final int CM = 10 * DPMM;

  private static final String SAMPLE =
      "^XA^CI27^FO50,50^A0N,40^FDHallo Welt^FS^FO40,110^GB300,80,3^FS^XZ";

  private static RenderOptions.Builder auto() {
    return RenderOptions.builder().dpmm(DPMM).autoSize(true).grayscaleOutput(false);
  }

  @Test
  void sizeFollowsTheContentNotTheConfiguredDimensions() throws Exception {
    RenderResult tiny = render(SAMPLE, auto().widthMm(10).heightMm(10).build());
    RenderResult huge = render(SAMPLE, auto().widthMm(400).heightMm(400).build());

    assertEquals(tiny.widthDots(), huge.widthDots(), "Configured width must be ignored");
    assertEquals(tiny.heightDots(), huge.heightDots(), "Configured height must be ignored");
  }

  @Test
  void sizeIsRoundedUpToWholeCentimetres() throws Exception {
    RenderResult result = render(SAMPLE, auto().build());

    assertEquals(0, result.widthDots() % CM, "Width must be a whole number of centimetres");
    assertEquals(0, result.heightDots() % CM, "Height must be a whole number of centimetres");
    assertEquals(result.widthDots() / (double) DPMM, result.widthMm(), 1e-9);
  }

  @Test
  void resultReportsTheSizeOfTheImageItReturns() throws Exception {
    RenderResult result = render(SAMPLE, auto().build());
    BufferedImage img = decode(result);

    assertEquals(img.getWidth(), result.widthDots());
    assertEquals(img.getHeight(), result.heightDots());
  }

  @Test
  void contentKeepsAtLeastTheRequestedMarginOnEverySide() throws Exception {
    double marginMm = 5;
    RenderResult result = render(SAMPLE, auto().autoSizeMarginMm(marginMm).build());
    BufferedImage img = decode(result);

    int margin = (int) Math.ceil(marginMm * DPMM);
    int[] ink = Ink.bounds(img);
    assertNotNull(ink, "Sample must draw something");

    assertTrue(ink[0] >= margin, "Left margin " + ink[0] + " < " + margin);
    assertTrue(ink[1] >= margin, "Top margin " + ink[1] + " < " + margin);
    assertTrue(img.getWidth() - 1 - ink[2] >= margin, "Right margin too small");
    assertTrue(img.getHeight() - 1 - ink[3] >= margin, "Bottom margin too small");
  }

  /** ^PW and ^LL state intent; autoSize must measure what is drawn instead. */
  @Test
  void sizeIgnoresPrintWidthAndLabelLength() throws Exception {
    String declaresHugeLabel = "^XA^PW2000^LL3000^FO20,20^GB160,160,4^FS^XZ";
    RenderResult result = render(declaresHugeLabel, auto().build());

    // The box ends at 180 dots, so one 10 mm step (80 dots) plus margin is enough.
    assertTrue(result.widthDots() <= 3 * CM,
        "Width " + result.widthDots() + " follows ^PW2000 instead of the content");
    assertTrue(result.heightDots() <= 3 * CM,
        "Height " + result.heightDots() + " follows ^LL3000 instead of the content");
  }

  /**
   * The first canvas is sized from the field origins, which says nothing about how far an
   * element reaches. A long block of text starting near the origin must still come out whole.
   *
   * <p>Clipping cannot be detected at the output edge: the margin is added around the
   * cropped ink, so ink never touches the edge even when the paint canvas cut it off.
   * The reference is therefore the same label on a fixed canvas known to be large enough.
   */
  @Test
  void contentReachingFarPastItsOriginIsNotClipped() throws Exception {
    String wide = "^XA^CI27^FO10,10^A0N,30^FB4000,1^FD"
        + "Sehr langer Text der weit ueber den Feldursprung hinausreicht und die "
        + "erste Leinwand deutlich uebersteigt damit das Nachwachsen greift^FS^XZ";

    BufferedImage reference = decode(render(wide, RenderOptions.builder()
        .widthMm(600).heightMm(100).dpmm(DPMM).grayscaleOutput(false).build()));
    int referenceWidth = Ink.width(reference);
    assertTrue(referenceWidth > 1000, "Reference must be a wide text run, got " + referenceWidth);

    BufferedImage img = decode(render(wide, auto().build()));
    assertEquals(referenceWidth, Ink.width(img), "Content was clipped by the canvas growth");
  }

  /**
   * A single element may reach thousands of dots past its origin. The canvas must keep
   * growing until the ink converges instead of giving up after a fixed number of attempts
   * — and it must grow per axis, so this tall label never allocates a huge square canvas.
   */
  @Test
  void tallContentKeepsGrowingUntilItFitsCompletely() throws Exception {
    BufferedImage img = decode(render("^XA^FO10,10^GB20,6000,20^FS^XZ", auto().build()));
    int[] ink = Ink.bounds(img);

    assertNotNull(ink);
    assertEquals(6000, ink[3] - ink[1] + 1, "Tall box must come out whole");
  }

  @Test
  void fixedSizeModeStillReportsTheConfiguredSize() throws Exception {
    RenderResult result = render(SAMPLE, RenderOptions.builder()
        .widthMm(50).heightMm(30).dpmm(DPMM).grayscaleOutput(false).build());

    assertEquals(50 * DPMM, result.widthDots());
    assertEquals(30 * DPMM, result.heightDots());
    assertEquals(50.0, result.widthMm(), 1e-9);
  }

  // ---------------------------------------------------------------------------

  private static RenderResult render(String zpl, RenderOptions options) throws Exception {
    return ZplToImage.render(zpl.getBytes(StandardCharsets.UTF_8), options);
  }

  private static BufferedImage decode(RenderResult result) throws Exception {
    return ImageIO.read(new ByteArrayInputStream(result.png()));
  }

}
