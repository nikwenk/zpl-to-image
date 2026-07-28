package io.github.nikwenk.zpltoimage;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Guards the interpretation line placement of 1D barcodes, where this library deliberately
 * deviates from zebrash. The golden images in {@link ZplTestdataTest} cannot cover it — they were
 * rasterised by zebrash and carry its placement.
 */
class BarcodeLineAboveTest {

  /** ^BY3 with the interpretation line above the code; only the y origin differs. */
  private static final String NEAR_TOP = "^XA^BY3^FO81,32^BCN,160,Y,Y,N^FD>:9010190503^FS^XZ";
  private static final String LOWER_DOWN = "^XA^BY3^FO81,232^BCN,160,Y,Y,N^FD>:9010190503^FS^XZ";

  private static final RenderOptions OPTIONS = RenderOptions.builder()
      .widthMm(76)
      .heightMm(50)
      .dpmm(8)
      .grayscaleOutput(false)
      .build();

  @Test
  void interpretationLineAboveIsNotClippedByTheLabelEdge() throws Exception {
    // The reference band reaches far above its bars on purpose: a line placed too high has to be
    // counted there, otherwise it goes missing in both renderings and the comparison passes on
    // clipped output.
    int nearTop = inkInBand(render(NEAR_TOP), 0, 32);
    int lowerDown = inkInBand(render(LOWER_DOWN), 168, 232);

    assertTrue(lowerDown > 0, "Reference rendering must contain an interpretation line");
    assertEquals(lowerDown, nearTop,
        "Interpretation line loses ink when the barcode sits near the top edge");
  }

  private static BufferedImage render(String zpl) throws Exception {
    return ImageIO.read(new ByteArrayInputStream(ZplToImage.render(zpl, OPTIONS).png()));
  }

  /** Black pixels in rows {@code [fromY, toY)} of a monochrome rendering. */
  private static int inkInBand(BufferedImage img, int fromY, int toY) {
    int ink = 0;
    for (int y = fromY; y < toY; y++) {
      for (int x = 0; x < img.getWidth(); x++) {
        if ((img.getRGB(x, y) & 0xFF) < 128) {
          ink++;
        }
      }
    }
    return ink;
  }
}
