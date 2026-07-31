package io.github.nikwenk.zpltoimage;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Parameter handling that no golden label covers: every case here is spelled out in the ZPL II
 * Programming Guide but absent from the real-world formats in {@code testdata/}, so a regression
 * would otherwise go unnoticed.
 */
class CommandParameterTest {

  private static final RenderOptions OPTIONS = RenderOptions.builder()
      .widthMm(100)
      .heightMm(100)
      .dpmm(8)
      .grayscaleOutput(false)
      .build();

  /** ^FW sets the orientation for every command that leaves its rotation parameter empty (p. 208). */
  @Test
  void fieldWriteDirectionAppliesToBarcodesWithoutAnExplicitOrientation() throws Exception {
    assertSameRendering(
        "^XA^FO50,50^BCB,100,N,N,N^FD12345678^FS^XZ",
        "^XA^FWB^FO50,50^BC,100,N,N,N^FD12345678^FS^XZ",
        "^BC without orientation must inherit ^FWB");

    assertDifferentRendering(
        "^XA^FWB^FO50,50^BC,100,N,N,N^FD12345678^FS^XZ",
        "^XA^FWN^FO50,50^BC,100,N,N,N^FD12345678^FS^XZ",
        "Rotating the barcode must actually change the rendering");
  }

  /** Same rule for the ^GS symbol font, whose orientation defaults to "N or last ^FW value" (p. 217). */
  @Test
  void fieldWriteDirectionAppliesToGraphicSymbol() throws Exception {
    assertSameRendering(
        "^XA^FO50,50^GSR,40,40^FDA^FS^XZ",
        "^XA^FWR^FO50,50^GS,40,40^FDA^FS^XZ",
        "^GS without orientation must inherit ^FWR");
  }

  /** ^BY module width is documented as 1 to 10; ^BY126 occurs in real labels (p. 148). */
  @Test
  void barcodeModuleWidthIsClampedToTheDocumentedRange() throws Exception {
    assertSameRendering(
        "^XA^BY10^FO20,50^BCN,100,N,N,N^FD12345678^FS^XZ",
        "^XA^BY126^FO20,50^BCN,100,N,N,N^FD12345678^FS^XZ",
        "An out-of-range ^BY module width must clamp to 10");
  }

  /** The guide gives "\" as an alias for L and "/" for R (p. 213). */
  @Test
  void diagonalLineAcceptsTheSlashOrientationAliases() throws Exception {
    assertSameRendering(
        "^XA^FO50,50^GD200,200,4,B,L^FS^XZ",
        "^XA^FO50,50^GD200,200,4,B,\\^FS^XZ",
        "Backslash must select the left-leaning diagonal");

    assertSameRendering(
        "^XA^FO50,50^GD200,200,4,B,R^FS^XZ",
        "^XA^FO50,50^GD200,200,4,B,/^FS^XZ",
        "Forward slash must select the right-leaning diagonal");

    assertDifferentRendering(
        "^XA^FO50,50^GD200,200,4,B,L^FS^XZ",
        "^XA^FO50,50^GD200,200,4,B,R^FS^XZ",
        "The two lean directions must differ, or the comparisons above prove nothing");
  }

  /** Aztec is documented twice, spelled with a letter O and with a zero (p. 74 and p. 133). */
  @Test
  void aztecIsRecognisedUnderBothDocumentedSpellings() throws Exception {
    assertSameRendering(
        "^XA^FO50,50^BON,5,,23^FD12345678^FS^XZ",
        "^XA^FO50,50^B0N,5,,23^FD12345678^FS^XZ",
        "^B0 (zero) must render the same Aztec symbol as ^BO (letter)");

    assertDifferentRendering(
        "^XA^FO50,50^B0N,5,,23^FD12345678^FS^XZ",
        "^XA^FO50,50^FD12345678^FS^XZ",
        "^B0 must actually produce a symbol, not fall through as plain text");
  }

  /** ^GE draws an ellipse; a square one has to match the ^GC circle of the same size (p. 214). */
  @Test
  void graphicEllipseIsDrawnAndDegeneratesToACircleWhenSquare() throws Exception {
    assertSameRendering(
        "^XA^FO50,50^GC200,4,B^FS^XZ",
        "^XA^FO50,50^GE200,200,4,B^FS^XZ",
        "A square ^GE must render like the ^GC of the same diameter");

    assertDifferentRendering(
        "^XA^FO50,50^GE200,100,4,B^FS^XZ",
        "^XA^FO50,50^GE200,200,4,B^FS^XZ",
        "Width and height must be independent");
  }

  /** Width and height default to the border thickness, so a bare ^GE still draws (p. 214). */
  @Test
  void graphicEllipseDefaultsItsSizeToTheBorderThickness() throws Exception {
    // A border that thick leaves no hole, so this also pins down that the shape is filled
    // rather than stroked — stroking would degenerate to nothing and make the comparison
    // below pass on two blank images. White on white is the reference for "drew nothing".
    assertDifferentRendering(
        "^XA^FO50,50^GE,,20,B^FS^XZ",
        "^XA^FO50,50^GE,,20,W^FS^XZ",
        "^GE with only a thickness must still draw a filled shape");

    assertSameRendering(
        "^XA^FO50,50^GE20,20,20,B^FS^XZ",
        "^XA^FO50,50^GE,,20,B^FS^XZ",
        "Omitted width and height must fall back to the thickness");
  }

  /** ^BQ and ^BO magnification defaults to the print resolution: 2 at 8 dpmm (p. 128). */
  @Test
  void magnificationDefaultsToThePrintResolution() throws Exception {
    assertSameRendering(
        "^XA^FO50,50^BQN,2,2^FDQA,HELLO WORLD^FS^XZ",
        "^XA^FO50,50^BQN,2^FDQA,HELLO WORLD^FS^XZ",
        "^BQ without magnification must default to 2 at 8 dpmm");
    assertDifferentRendering(
        "^XA^FO50,50^BQN,2^FDQA,HELLO WORLD^FS^XZ",
        "^XA^FO50,50^BQN,2,1^FDQA,HELLO WORLD^FS^XZ",
        "Magnification 1 must render smaller than the default");

    assertSameRendering(
        "^XA^FO50,50^BON,2,,23^FD1234567890^FS^XZ",
        "^XA^FO50,50^BON,,,23^FD1234567890^FS^XZ",
        "^BO without magnification must default to 2 at 8 dpmm");
  }

  /**
   * ^BC parameter e (UCC check digit) does not alter the symbol: Labelary renders Y and N
   * identically, and the goldens of real labels that set Y (amazon, dbs) agree. This pins
   * the decision to leave the parameter unapplied (guide p. 94 reads differently).
   */
  @Test
  void code128UccCheckDigitParameterLeavesTheSymbolUnchanged() throws Exception {
    assertSameRendering(
        "^XA^BY3^FO50,50^BCN,100,Y,N,Y^FD12345678^FS^XZ",
        "^XA^BY3^FO50,50^BCN,100,Y,N,N^FD12345678^FS^XZ",
        "^BC e=Y must render like e=N");
  }

  /**
   * A truncated PDF417 drops the right row indicator (17 modules) and all but one module
   * of the stop pattern (17 more), so at module width 2 the symbol is 68 dots narrower
   * (p. 79-80). Verified against Labelary: 478 to 410 dots for this data.
   */
  @Test
  void pdf417TruncationDropsTheRightRowIndicatorsAndStopPattern() throws Exception {
    int full = Ink.width(render("^XA^FO50,50^BY2^B7N,10,3,10,,N^FDPDF417 TRUNCATION TEST DATA^FS^XZ"));
    int truncated = Ink.width(render("^XA^FO50,50^BY2^B7N,10,3,10,,Y^FDPDF417 TRUNCATION TEST DATA^FS^XZ"));

    assertEquals(478, full, "Full symbol width");
    assertEquals(full - 68, truncated, "Truncation must remove 34 modules at width 2");
  }

  // ---------------------------------------------------------------------------

  private static BufferedImage render(String zpl) throws Exception {
    return ImageIO.read(new ByteArrayInputStream(ZplToImage.render(zpl, OPTIONS).png()));
  }

  private static void assertSameRendering(String expected, String actual, String message)
      throws Exception {
    BufferedImage a = render(expected);
    BufferedImage b = render(actual);

    assertEquals(a.getWidth(), b.getWidth(), message);
    assertEquals(a.getHeight(), b.getHeight(), message);
    for (int y = 0; y < a.getHeight(); y++) {
      for (int x = 0; x < a.getWidth(); x++) {
        if (a.getRGB(x, y) != b.getRGB(x, y)) {
          fail(message + " — first difference at " + x + "," + y);
        }
      }
    }
  }

  /**
   * Proves the counterpart of {@link #assertSameRendering}: the two formats really do render
   * differently, so an equality assertion between them could not have passed by accident.
   * Ink volume is useless here — rotating or mirroring a shape preserves the pixel count.
   */
  private static void assertDifferentRendering(String one, String other, String message)
      throws Exception {
    BufferedImage a = render(one);
    BufferedImage b = render(other);

    for (int y = 0; y < a.getHeight(); y++) {
      for (int x = 0; x < a.getWidth(); x++) {
        if (a.getRGB(x, y) != b.getRGB(x, y)) {
          return;
        }
      }
    }
    fail(message);
  }
}
