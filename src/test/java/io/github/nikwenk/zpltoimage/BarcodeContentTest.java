package io.github.nikwenk.zpltoimage;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.LuminanceSource;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.Result;
import com.google.zxing.ResultMetadataType;
import com.google.zxing.aztec.AztecReader;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.datamatrix.DataMatrixReader;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Decodes rendered barcodes and checks that they carry the intended payload.
 *
 * <p>This complements the pixel comparison in {@link ZplTestdataTest}, which cannot tell a
 * valid symbol from a wrong one: two encoders may produce different but equally valid bit
 * patterns for the same data. Reading the symbol back is the only direct check of
 * correctness.
 *
 * <p>Only Aztec is covered. ZXing's Maxicode reader fails even on the reference images, so
 * it cannot verify anything — see the README for how to test Maxicode manually.
 */
class BarcodeContentTest {

  /** Payload encoded by all four symbols in aztec_ec.zpl, which differ only in ECC level. */
  private static final String AZTEC_PAYLOAD = "Part:123;Warehouse:BYZA;Position:12-12-1";

  @Test
  void aztecSymbolsCarryTheirPayload() throws Exception {
    BufferedImage label = ImageIO.read(new ByteArrayInputStream(ZplToImage.render(
        TestResources.load("testdata/aztec_ec.zpl"),
        RenderOptions.builder().grayscaleOutput(false).build()).png()));

    // The two larger symbols (^BO ECC 70 % and 95 %). The 23 % and 45 % symbols are too
    // small for the reader to lock onto — it fails on the reference images as well, so
    // asserting on them would test ZXing's reader, not our output.
    assertEquals(AZTEC_PAYLOAD, decode(label, 440, 690), "Aztec with 70 % error correction");
    assertEquals(AZTEC_PAYLOAD, decode(label, 690, 1150), "Aztec with 95 % error correction");
  }

  /**
   * ^B3 with mod43 = Y appends the check character to the symbol — 'W' for this payload
   * (character values sum to 75, and 75 mod 43 is the index of 'W'). The reader reports
   * the full symbol content, so a missing or wrong check character changes the text.
   */
  @Test
  void code39Mod43AppendsTheCheckCharacterToTheSymbol() throws Exception {
    assertEquals("CODE39W", decodeCode39(render("^XA^BY3^FO30,30^B3N,Y,100,N,N^FDCODE39^FS^XZ")));
    assertEquals("CODE39", decodeCode39(render("^XA^BY3^FO30,30^B3N,N,100,N,N^FDCODE39^FS^XZ")));
  }

  /**
   * With the ^BX escape character set, {@code _1} is FNC1: a leading one makes the symbol
   * a GS1 DataMatrix (symbology identifier {@code ]d2}), the rest turn into GS separators.
   * Without the parameter the underscores must stay literal data ({@code ]d1}).
   */
  @Test
  void dataMatrixEscapeCharacterSelectsGs1Encoding() throws Exception {
    Result gs1 = decodeDataMatrix(render(
        "^XA^FO40,40^BXN,16,200,,,,_^FD_142000000_192612903000000000000000000^FS^XZ"));
    assertEquals("\u001D42000000\u001D92612903000000000000000000", gs1.getText());
    assertEquals("]d2", gs1.getResultMetadata().get(ResultMetadataType.SYMBOLOGY_IDENTIFIER));

    Result literal = decodeDataMatrix(render(
        "^XA^FO40,40^BXN,16,200^FD_142000000_192612903000000000000000000^FS^XZ"));
    assertEquals("_142000000_192612903000000000000000000", literal.getText());
    assertEquals("]d1", literal.getResultMetadata().get(ResultMetadataType.SYMBOLOGY_IDENTIFIER));
  }

  private static BufferedImage render(String zpl) throws Exception {
    return ImageIO.read(new ByteArrayInputStream(ZplToImage.render(
        zpl.getBytes(StandardCharsets.UTF_8),
        RenderOptions.builder().widthMm(100).heightMm(100).dpmm(8).grayscaleOutput(false).build())
        .png()));
  }

  private static String decodeCode39(BufferedImage img) throws Exception {
    Map<DecodeHintType, Object> hints = new EnumMap<>(DecodeHintType.class);
    hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
    hints.put(DecodeHintType.POSSIBLE_FORMATS, List.of(BarcodeFormat.CODE_39));
    return new MultiFormatReader().decode(
        new BinaryBitmap(new HybridBinarizer(new GrayscaleSource(img))), hints).getText();
  }

  private static Result decodeDataMatrix(BufferedImage img) throws Exception {
    // The reader loses small symbols on a mostly white canvas, so crop to the ink plus a
    // quiet zone before handing it over.
    Map<DecodeHintType, Object> hints = new EnumMap<>(DecodeHintType.class);
    hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
    return new DataMatrixReader().decode(
        new BinaryBitmap(new HybridBinarizer(new GrayscaleSource(crop(img, 40)))), hints);
  }

  /** The printed pixels of {@code img} with {@code margin} dots of quiet zone around them. */
  private static BufferedImage crop(BufferedImage img, int margin) {
    int[] ink = Ink.bounds(img);
    int x = Math.max(ink[0] - margin, 0);
    int y = Math.max(ink[1] - margin, 0);
    return img.getSubimage(x, y,
        Math.min(ink[2] + margin, img.getWidth() - 1) - x + 1,
        Math.min(ink[3] + margin, img.getHeight() - 1) - y + 1);
  }

  private static String decode(BufferedImage label, int y0, int y1) throws Exception {
    // The Aztec detector searches outward from the middle of what it is given, so blank space
    // beside the symbol would move its starting point off the symbol and it would not be found.
    BufferedImage band = crop(label.getSubimage(0, y0, label.getWidth(),
        Math.min(y1, label.getHeight()) - y0), 40);

    Map<DecodeHintType, Object> hints = new EnumMap<>(DecodeHintType.class);
    hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
    Result result = new AztecReader().decode(
        new BinaryBitmap(new HybridBinarizer(new GrayscaleSource(band))), hints);
    return result.getText();
  }

  /** Minimal LuminanceSource so this test needs no extra dependency. */
  private static final class GrayscaleSource extends LuminanceSource {
    private final byte[] pixels;

    GrayscaleSource(BufferedImage img) {
      super(img.getWidth(), img.getHeight());
      pixels = new byte[img.getWidth() * img.getHeight()];
      for (int y = 0, i = 0; y < img.getHeight(); y++) {
        for (int x = 0; x < img.getWidth(); x++, i++) {
          pixels[i] = (byte) (img.getRGB(x, y) & 0xFF);
        }
      }
    }

    @Override
    public byte[] getRow(int y, byte[] row) {
      if (row == null || row.length < getWidth()) row = new byte[getWidth()];
      System.arraycopy(pixels, y * getWidth(), row, 0, getWidth());
      return row;
    }

    @Override
    public byte[] getMatrix() {
      return pixels;
    }
  }
}
