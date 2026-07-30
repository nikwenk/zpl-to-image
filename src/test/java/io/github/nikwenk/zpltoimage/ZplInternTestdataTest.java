package io.github.nikwenk.zpltoimage;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Renders the real-world internal labels from {@code intern-testdata/} and writes the PNGs to
 * {@code build/test-actual-intern/} for manual inspection. There are no golden references for
 * these labels yet, so the assertions only check that a decodable image of the expected
 * size is produced — the visual result is reviewed by opening the output files.
 *
 * <p>Rendering uses the library default (grayscale), matching how these labels are meant
 * to be produced in the product.
 */
class ZplInternTestdataTest {

  private static final Path OUTPUT_DIR = Path.of("build/test-actual-intern");

  @Test
  void renderNveShippingLabel_returnsPng() throws Exception {
    // 155 x 273 mm @ 8 dpmm matches the ^PW1240 / ^LL2185 dot counts in the ZPL
    RenderOptions opts = RenderOptions.builder()
        .widthMm(155)
        .heightMm(273.125)
        .dpmm(8)
        .build();

    BufferedImage img = renderAndSave("nve_shipping_label", opts);
    assertEquals(1240, img.getWidth(), "Width must match PW dot count");
    assertEquals(2185, img.getHeight(), "Height must match LL dot count");
  }

  @Test
  void renderEinlagerungMusterLabel_returnsPng() throws Exception {
    RenderOptions opts = RenderOptions.builder()
        .widthMm(76)
        .heightMm(50)
        .dpmm(12)
        .build();

    renderAndSave("einlagerung_muster", opts);
  }

  @Test
  void renderEinlagerungKolloLabel_returnsPng() throws Exception {
    // ^PW607 at 8 dpmm is the 76 mm width; the label carries no ^LL, 50 mm covers its content
    RenderOptions opts = RenderOptions.builder()
        .widthMm(76)
        .heightMm(50)
        .dpmm(8)
        .build();

    renderAndSave("einlagerung_kollo", opts);
  }

  @Test
  void renderDhlExternLabel_returnsPng() throws Exception {
    RenderOptions opts = RenderOptions.builder()
        .widthMm(100)
        .heightMm(160)
        .dpmm(12)
        .build();

    renderAndSave("dhl_externes_system", opts);
  }

  @Test
  void renderEmptyZpl_throwsParseException() {
    assertThrows(ZplParseException.class, () -> ZplToImage.render(""));
  }

  @Test
  void renderNoLabel_throwsParseException() {
    // ZPL without ^XA…^XZ contains no labels
    assertThrows(ZplParseException.class, () -> ZplToImage.render("^FO10,10^GB100,100,3^FS"));
  }

  // ---------------------------------------------------------------------------

  /**
   * Renders {@code <name>.zpl} from intern-testdata, asserts it decodes, and writes the PNG
   * to {@code build/test-actual-intern/<name>.png}.
   *
   * @return the decoded image, for callers that assert on its dimensions
   */
  private static BufferedImage renderAndSave(String name, RenderOptions opts) throws Exception {
    // intern-testdata holds real customer labels and is git-ignored; skip when it isn't present locally.
    assumeTrue(
        ZplInternTestdataTest.class.getClassLoader().getResource("intern-testdata/" + name + ".zpl") != null,
        "intern-testdata not available (real-world labels are not committed) — skipping");

    byte[] zpl = TestResources.load("intern-testdata/" + name + ".zpl");
    byte[] png = ZplToImage.render(zpl, opts).png();

    assertNotNull(png);
    assertTrue(png.length > 0, "PNG output must not be empty");

    BufferedImage img = ImageIO.read(new ByteArrayInputStream(png));
    assertNotNull(img, "Output must be a decodable PNG");
    // A parser regression that drops every element would still produce a decodable PNG;
    // a blank label is never the intended output of these real-world formats.
    assertNotNull(Ink.bounds(img), "Rendered label must not be blank");

    write(name + ".png", png);
    return img;
  }

  private static void write(String fileName, byte[] png) throws IOException {
    Files.createDirectories(OUTPUT_DIR);
    Path out = OUTPUT_DIR.resolve(fileName);
    Files.write(out, png);
    System.out.println("PNG written to: " + out.toAbsolutePath());
  }
}
