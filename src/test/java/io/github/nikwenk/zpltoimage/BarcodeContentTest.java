package io.github.nikwenk.zpltoimage;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.LuminanceSource;
import com.google.zxing.Result;
import com.google.zxing.aztec.AztecReader;
import com.google.zxing.common.HybridBinarizer;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.EnumMap;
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
            ZplTestdataTest.loadResource("testdata/aztec_ec.zpl"),
            RenderOptions.builder().grayscaleOutput(false).build())));

        // The two larger symbols (^BO ECC 70 % and 95 %). The 23 % and 45 % symbols are too
        // small for the reader to lock onto — it fails on the reference images as well, so
        // asserting on them would test ZXing's reader, not our output.
        assertEquals(AZTEC_PAYLOAD, decode(label, 440, 690), "Aztec with 70 % error correction");
        assertEquals(AZTEC_PAYLOAD, decode(label, 690, 1150), "Aztec with 95 % error correction");
    }

    private static String decode(BufferedImage label, int y0, int y1) throws Exception {
        BufferedImage band = label.getSubimage(0, y0, label.getWidth(),
            Math.min(y1, label.getHeight()) - y0);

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

        @Override public byte[] getRow(int y, byte[] row) {
            if (row == null || row.length < getWidth()) row = new byte[getWidth()];
            System.arraycopy(pixels, y * getWidth(), row, 0, getWidth());
            return row;
        }

        @Override public byte[] getMatrix() { return pixels; }
    }
}
