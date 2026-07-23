package io.github.nikwenk.zpltoimage;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Renders every testdata label and compares it against its golden PNG.
 *
 * <p>Comparison is tolerance-based, not exact: the golden images were rasterised with
 * freetype, which places glyph and edge pixels slightly differently than Java2D does for
 * the same TTF, so a byte-identical match is not achievable. The threshold guards against
 * structural regressions — anything that moves, resizes, or drops an element blows well
 * past it.
 */
class ZplTestdataTest {

    /** Per-pixel grayscale delta below this is treated as rasterizer noise. */
    private static final int PIXEL_TOLERANCE = 64;

    /** Render durations collected while the golden comparison runs, reported at the end. */
    private record Timing(String label, long nanos, long pixels) {
        double millis() {
            return nanos / 1_000_000.0;
        }

        /** Megapixels per second — makes labels of different sizes comparable. */
        double megaPixelsPerSecond() {
            return pixels / (nanos / 1_000.0);
        }
    }

    private static final List<Timing> TIMINGS = Collections.synchronizedList(new ArrayList<>());

    /**
     * Focused cases (one feature, little text) must land within this margin — it is tight
     * enough that any misplaced, missized or dropped element fails the case.
     */
    private static final double DEFAULT_MAX_DIFF_RATIO = 0.02;

    /**
     * Real-world carrier labels are dominated by dense small text, where Java2D and
     * freetype disagree on roughly a pixel per glyph edge. Structural regressions on
     * these labels measured 8-20% while they were present, so this still leaves ample
     * headroom.
     */
    private static final double TEXT_HEAVY_MAX_DIFF_RATIO = 0.06;

    /**
     * Labels carrying an Aztec symbol. Okapi sizes the symbol correctly from the ^BO
     * error-correction percentage (verified: 4 of 5 sizes match the goldens exactly,
     * where ZXing matched 2), but its data pattern differs from the encoder behind the
     * goldens. A correctly sized symbol with a different pattern differs in MORE pixels
     * than an undersized one, so this threshold is higher than before the fix — the
     * pixel metric does not capture symbol correctness here; {@link BarcodeContentTest}
     * does, by decoding the symbols.
     */
    private static final double AZTEC_KNOWN_DEVIATION = 0.10;


    record TestCase(String name, String zpl, String golden, RenderOptions options, double maxDiffRatio) {
        TestCase(String name, String zpl, String golden, RenderOptions options) {
            this(name, zpl, golden, options, DEFAULT_MAX_DIFF_RATIO);
        }

        @Override
        public String toString() {
            return name;
        }
    }

    static Stream<TestCase> testCases() {
        // The golden PNGs are monochrome, so parity comparisons must request monochrome
        // explicitly — the library default is grayscale.
        RenderOptions def = RenderOptions.builder().grayscaleOutput(false).build();

        return Stream.of(
                new TestCase("Amazon label", "amazon.zpl", "amazon.png", def, TEXT_HEAVY_MAX_DIFF_RATIO),
                new TestCase("UPS label", "ups.zpl", "ups.png", def, TEXT_HEAVY_MAX_DIFF_RATIO),
                new TestCase("UPS label grayscale", "ups.zpl", "ups_grayscale.png",
                        RenderOptions.builder().grayscaleOutput(true).build(), TEXT_HEAVY_MAX_DIFF_RATIO),
                new TestCase("UPS label inverted", "ups.zpl", "ups_inverted.png",
                        RenderOptions.builder().enableInvertedLabels(true).grayscaleOutput(false).build(),
                        TEXT_HEAVY_MAX_DIFF_RATIO),
                new TestCase("UPS Surepost label", "ups_surepost.zpl", "ups_surepost.png", def,
                        TEXT_HEAVY_MAX_DIFF_RATIO),
                new TestCase("USPS label", "usps.zpl", "usps.png", def, TEXT_HEAVY_MAX_DIFF_RATIO),
                new TestCase("FedEx label", "fedex.zpl", "fedex.png", def, TEXT_HEAVY_MAX_DIFF_RATIO),
                new TestCase("PDF via zplgrf", "bstc.zpl", "bstc.png", def),
                new TestCase("Postnord DPD", "pnldpd.zpl", "pnldpd.png", def, AZTEC_KNOWN_DEVIATION),
                new TestCase("Postnord DPD page 2", "pnldpd.zpl", "pnldpd_page_2.png",
                        RenderOptions.builder().labelIndex(1).grayscaleOutput(false).build(),
                        TEXT_HEAVY_MAX_DIFF_RATIO),
                new TestCase("DPD Poland", "dpdpl.zpl", "dpdpl.png", def, TEXT_HEAVY_MAX_DIFF_RATIO),
                new TestCase("DHL Paket", "dhlpaket.zpl", "dhlpaket.png", def),
                new TestCase("DHL Parcel UK", "dhlparceluk.zpl", "dhlparceluk.png", def, TEXT_HEAVY_MAX_DIFF_RATIO),
                new TestCase("DHL eCommerce TR", "dhlecommercetr.zpl", "dhlecommercetr.png", def,
                        TEXT_HEAVY_MAX_DIFF_RATIO),
                new TestCase("ICA Paket", "icapaket.zpl", "icapaket.png", def, TEXT_HEAVY_MAX_DIFF_RATIO),
                new TestCase("DB Schenker", "dbs.zpl", "dbs.png", def, TEXT_HEAVY_MAX_DIFF_RATIO),
                new TestCase("GLS DK Return", "glsdk_return.zpl", "glsdk_return.png", def, TEXT_HEAVY_MAX_DIFF_RATIO),
                new TestCase("GLS MyGLS CZ", "glscz.zpl", "glscz.png", def),
                new TestCase("JCPenney", "jcpenney.zpl", "jcpenney.png", def, TEXT_HEAVY_MAX_DIFF_RATIO),
                new TestCase("Kmart", "kmart.zpl", "kmart.png", def, TEXT_HEAVY_MAX_DIFF_RATIO),
                new TestCase("Labelary", "labelary.zpl", "labelary.png", def, TEXT_HEAVY_MAX_DIFF_RATIO),
                new TestCase("Polish Post Pocztex", "pocztex.zpl", "pocztex.png", def),
                new TestCase("Porterbuddy", "porterbuddy.zpl", "porterbuddy.png", def, TEXT_HEAVY_MAX_DIFF_RATIO),
                new TestCase("Bring Posten", "posten.zpl", "posten.png", def),
                new TestCase("Return with QR code", "return_qrcode.zpl", "return_qrcode.png", def,
                        TEXT_HEAVY_MAX_DIFF_RATIO),
                new TestCase("Reverse print", "reverse.zpl", "reverse.png", def),
                new TestCase("Reverse print with QR code", "reverse_qr.zpl", "reverse_qr.png", def),
                new TestCase("Swiss Post", "swisspost.zpl", "swisspost.png", def),
                new TestCase("Text FT normal rotation", "text_ft_n.zpl", "text_ft_n.png", def),
                new TestCase("Text FT 90deg rotation", "text_ft_r.zpl", "text_ft_r.png", def),
                new TestCase("Text FT 180deg rotation", "text_ft_i.zpl", "text_ft_i.png", def),
                new TestCase("Text FT 270deg rotation", "text_ft_b.zpl", "text_ft_b.png", def),
                new TestCase("Text FT automatic position", "text_ft_auto_pos.zpl", "text_ft_auto_pos.png", def),
                new TestCase("Text FO normal rotation", "text_fo_n.zpl", "text_fo_n.png", def),
                new TestCase("Text FO 90deg rotation", "text_fo_r.zpl", "text_fo_r.png", def),
                new TestCase("Text FO 180deg rotation", "text_fo_i.zpl", "text_fo_i.png", def),
                new TestCase("Text FO 270deg rotation", "text_fo_b.zpl", "text_fo_b.png", def),
                new TestCase("Text multi-line", "text_multiline.zpl", "text_multiline.png", def),
                new TestCase("Text fallback to default font", "text_fallback_default.zpl",
                        "text_fallback_default.png",
                        RenderOptions.builder().widthMm(160).heightMm(230).grayscaleOutput(false).build(),
                        TEXT_HEAVY_MAX_DIFF_RATIO),
                new TestCase("Barcode128 line + line-above", "barcode128_line_above.zpl", "barcode128_line_above.png",
                        def),
                new TestCase("Barcode128 line", "barcode128_line.zpl", "barcode128_line.png", def),
                new TestCase("Barcode128 line font sizes", "barcode128_line_font_sizes.zpl",
                        "barcode128_line_font_sizes.png", def),
                new TestCase("Barcode128 mode A", "barcode128_mode_a.zpl", "barcode128_mode_a.png", def),
                new TestCase("Barcode128 mode D", "barcode128_mode_d.zpl", "barcode128_mode_d.png", def),
                new TestCase("Barcode128 mode U", "barcode128_mode_u.zpl", "barcode128_mode_u.png", def),
                new TestCase("Barcode128 mode N", "barcode128_mode_n.zpl", "barcode128_mode_n.png", def),
                new TestCase("Barcode128 mode N CBA subsets", "barcode128_mode_n_cba_sets.zpl",
                        "barcode128_mode_n_cba_sets.png", def),
                new TestCase("Barcode128 default width", "barcode128_default_width.zpl", "barcode128_default_width.png",
                        def),
                new TestCase("Barcode128 rotated 180deg", "barcode128_rotated.zpl", "barcode128_rotated.png", def),
                new TestCase("Graphic box normal", "gb_normal.zpl", "gb_normal.png", def),
                new TestCase("Graphic box 0 height", "gb_0_height.zpl", "gb_0_height.png", def),
                new TestCase("Graphic box 0 width", "gb_0_width.zpl", "gb_0_width.png", def),
                new TestCase("Graphic box rounded corners", "gb_rounded.zpl", "gb_rounded.png", def),
                new TestCase("Text encodings 0-13", "encodings_013.zpl", "encodings_013.png", def),
                new TestCase("Aztec barcode error correction", "aztec_ec.zpl", "aztec_ec.png", def,
                        AZTEC_KNOWN_DEVIATION),
                new TestCase("QR code with offset", "qr_code_offset.zpl", "qr_code_offset.png", def),
                new TestCase("QR code FT manual binary mode", "qr_code_ft_manual.zpl", "qr_code_ft_manual.png", def),
                new TestCase("EAN-13 barcode", "ean13.zpl", "ean13.png", def),
                new TestCase("Templating", "templating.zpl", "templating.png", def),
                new TestCase("Graphic symbol", "gs.zpl", "gs.png", def),
                new TestCase("Custom TTF font by alias", "custom_ttf_by_alias.zpl", "custom_ttf_by_alias.png",
                        RenderOptions.builder().widthMm(160).grayscaleOutput(false).build(),
                        TEXT_HEAVY_MAX_DIFF_RATIO),
                new TestCase("Custom TTF font by path", "custom_ttf_by_path.zpl", "custom_ttf_by_path.png", def));
    }

    /**
     * Renders a few labels before measuring anything. Class loading, JIT and the one-time
     * load of the four bundled TTFs would otherwise all land on the first measured case
     * and show up as a large outlier.
     */
    @BeforeAll
    static void warmUp() throws Exception {
        byte[] simple = loadResource("testdata/gb_normal.zpl");
        byte[] text = loadResource("testdata/text_multiline.zpl");
        for (int i = 0; i < 5; i++) {
            ZplToImage.render(simple, RenderOptions.defaults());
            ZplToImage.render(text, RenderOptions.defaults());
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("testCases")
    void matchesGoldenImage(TestCase tc) throws Exception {
        byte[] zpl = loadResource("testdata/" + tc.zpl());

        long startedAt = System.nanoTime();
        byte[] png = ZplToImage.render(zpl, tc.options());
        long elapsed = System.nanoTime() - startedAt;

        BufferedImage actual = ImageIO.read(new ByteArrayInputStream(png));
        assertNotNull(actual, "Output must be a decodable PNG");

        TIMINGS.add(new Timing(tc.name(), elapsed,
                (long) actual.getWidth() * actual.getHeight()));

        BufferedImage expected = ImageIO.read(
                new ByteArrayInputStream(loadResource("testdata/" + tc.golden())));
        assertNotNull(expected, "Golden image must be readable: " + tc.golden());

        writeOutput("actual", tc.golden(), png);

        assertEquals(expected.getWidth(), actual.getWidth(), "Image width differs");
        assertEquals(expected.getHeight(), actual.getHeight(), "Image height differs");

        double ratio = compare(expected, actual, tc.golden());
        assertTrue(ratio <= tc.maxDiffRatio(), String.format(
                "%s: %.3f%% of pixels differ (limit %.3f%%) - see build/test-diff/%s",
                tc.name(), ratio * 100, tc.maxDiffRatio() * 100, tc.golden()));
    }

    /**
     * Prints how long rendering took. Purely informational — there is no assertion on
     * timing, because that would fail on a loaded CI machine without anything being wrong.
     *
     * <p>These are single-shot measurements taken while the correctness suite runs, not a
     * benchmark: each label is rendered once, so individual figures carry noise. Median
     * and p95 are the numbers to watch; use JMH if a change needs to be measured precisely.
     */
    @AfterAll
    static void reportRenderPerformance() {
        if (TIMINGS.isEmpty())
            return;

        List<Timing> sorted = new ArrayList<>(TIMINGS);
        sorted.sort(Comparator.comparingLong(Timing::nanos));

        double totalMs = TIMINGS.stream().mapToDouble(Timing::millis).sum();
        long totalPixels = TIMINGS.stream().mapToLong(Timing::pixels).sum();

        System.out.printf("%n=== Render times (%d labels, after warmup) ===%n", sorted.size());
        System.out.printf("  total    %8.1f ms%n", totalMs);
        System.out.printf("  mean     %8.2f ms%n", totalMs / sorted.size());
        System.out.printf("  median   %8.2f ms%n", percentile(sorted, 50).millis());
        System.out.printf("  p95      %8.2f ms%n", percentile(sorted, 95).millis());
        System.out.printf("  min      %8.2f ms   (%s)%n",
                sorted.getFirst().millis(), sorted.getFirst().label());
        System.out.printf("  max      %8.2f ms   (%s)%n",
                sorted.getLast().millis(), sorted.getLast().label());
        System.out.printf("  throughput %5.1f MPixel/s overall%n",
                totalPixels / (totalMs * 1_000.0));

        System.out.println("  slowest 5:");
        sorted.reversed().stream().limit(5).forEach(t -> System.out.printf("    %7.2f ms  %5.1f MPix/s  %s%n",
                t.millis(), t.megaPixelsPerSecond(), t.label()));
    }

    private static Timing percentile(List<Timing> ascending, int percentile) {
        int index = (int) Math.ceil(percentile / 100.0 * ascending.size()) - 1;
        return ascending.get(Math.clamp(index, 0, ascending.size() - 1));
    }

    // ---------------------------------------------------------------------------

    /** Returns the share of differing pixels and writes a diff image highlighting them. */
    private static double compare(BufferedImage expected, BufferedImage actual, String name)
            throws IOException {
        int w = expected.getWidth(), h = expected.getHeight();
        BufferedImage diff = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        long differing = 0;

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int e = gray(expected.getRGB(x, y));
                int a = gray(actual.getRGB(x, y));
                if (Math.abs(e - a) > PIXEL_TOLERANCE) {
                    differing++;
                    // red = missing ink, blue = extra ink
                    diff.setRGB(x, y, e < a ? 0xFF0000 : 0x0000FF);
                } else {
                    int v = 255 - (255 - e) / 4; // faded original for context
                    diff.setRGB(x, y, (v << 16) | (v << 8) | v);
                }
            }
        }

        double ratio = (double) differing / (w * (long) h);
        if (differing > 0)
            writeOutput("diff", name, toPng(diff));
        return ratio;
    }

    private static int gray(int rgb) {
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
        return (r * 299 + g * 587 + b * 114) / 1000;
    }

    private static byte[] toPng(BufferedImage img) throws IOException {
        var out = new java.io.ByteArrayOutputStream();
        ImageIO.write(img, "PNG", out);
        return out.toByteArray();
    }

    public static byte[] loadResource(String path) throws IOException {
        try (InputStream is = ZplTestdataTest.class.getClassLoader().getResourceAsStream(path)) {
            if (is == null)
                throw new IOException("Test resource not found: " + path);
            return is.readAllBytes();
        }
    }

    private static void writeOutput(String dir, String name, byte[] png) throws IOException {
        Path out = Path.of("build/test-" + dir, name);
        Files.createDirectories(out.getParent());
        Files.write(out, png);
    }
}
