package io.github.nikwenk.zpltoimage;

import java.nio.charset.StandardCharsets;
import java.util.List;

import io.github.nikwenk.zpltoimage.draw.LabelDrawer;
import io.github.nikwenk.zpltoimage.model.LabelInfo;
import io.github.nikwenk.zpltoimage.parser.ZplParser;

/**
 * Main entry point. Parses ZPL and renders it to a PNG image.
 *
 * <pre>{@code
 * RenderResult result = ZplToImage.render(zplBytes, RenderOptions.defaults());
 * byte[] png = result.png();
 * int pages = result.labelCount(); // render other pages via RenderOptions.labelIndex
 *
 * // Or let the label decide its own size, measured from what it draws:
 * RenderResult fitted = ZplToImage.render(zplBytes,
 *     RenderOptions.builder().autoSize(true).build());
 * double widthMm = fitted.widthMm(); // whole centimetres
 * }</pre>
 *
 * <p>ZPL is a byte-oriented format: ^CI selects the code page that ^FD payloads are
 * interpreted in. The parser therefore works on a byte-transparent ISO-8859-1 string
 * (one char per input byte) and converts to Unicode only when a text field is resolved.
 */
public final class ZplToImage {

  private ZplToImage() {
  }

  /**
   * Renders the label selected by {@link RenderOptions#labelIndex()}.
   *
   * @param zpl     raw ZPL II bytes, exactly as sent to the printer
   * @param options rendering options (dimensions, resolution, label index)
   * @return the PNG bytes plus the total number of labels in the source
   */
  public static RenderResult render(byte[] zpl, RenderOptions options) throws ZplParseException, ZplRenderException {

    if (zpl == null || zpl.length == 0) {
      throw new ZplParseException("ZPL input is empty");
    }

    // ISO-8859-1 maps bytes 0..255 onto chars 0..255, so the original bytes stay recoverable.
    String source = new String(zpl, StandardCharsets.ISO_8859_1);

    List<LabelInfo> labels = new ZplParser().parse(source);

    if (labels.isEmpty()) {
      throw new ZplParseException("ZPL contains no labels");
    }

    int idx = options.labelIndex();
    if (idx < 0 || idx >= labels.size()) {
      throw new ZplParseException(
          "Label index " + idx + " out of range (got " + labels.size() + " label(s))");
    }

    LabelDrawer.Rendered rendered = LabelDrawer.drawAsPng(labels.get(idx), options);
    return new RenderResult(rendered.png(), labels.size(),
        rendered.widthDots(), rendered.heightDots(), options.dpmm());
  }

  /**
   * Convenience overload for callers that already hold the ZPL as text.
   * The string is encoded back to UTF-8 bytes, which round-trips correctly for the
   * default charset. For ^CI0-13 (CP850) or ^CI27 (CP1252) payloads use the byte[] overload.
   */
  public static RenderResult render(String zpl, RenderOptions options) throws ZplParseException, ZplRenderException {
    if (zpl == null || zpl.isBlank()) {
      throw new ZplParseException("ZPL input is empty");
    }
    return render(zpl.getBytes(StandardCharsets.UTF_8), options);
  }

  /**
   * Convenience overload with default options.
   */
  public static RenderResult render(byte[] zpl) throws ZplParseException, ZplRenderException {
    return render(zpl, RenderOptions.defaults());
  }

  /**
   * Convenience overload with default options.
   */
  public static RenderResult render(String zpl) throws ZplParseException, ZplRenderException {
    return render(zpl, RenderOptions.defaults());
  }
}
