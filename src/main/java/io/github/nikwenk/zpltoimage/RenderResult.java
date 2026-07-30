package io.github.nikwenk.zpltoimage;

/**
 * Result of rendering one label from a ZPL source.
 *
 * @param png  PNG image bytes of the label selected by {@link RenderOptions#labelIndex()}
 * @param labelCount  total number of labels in the ZPL source. Valid values for
 *   {@code labelIndex} are {@code 0..labelCount - 1}, so a caller can page through a
 *   multi-label file by re-rendering with the next index.
 * @param widthDots  width of {@code png} in pixels, one pixel per printer dot
 * @param heightDots  height of {@code png} in pixels, one pixel per printer dot
 * @param dpmm  resolution the label was rendered at, so the dot counts can be read as a
 *   physical size without the caller holding on to the options
 *
 * <p>The size is the configured one unless {@link RenderOptions#autoSize()} was set, in
 * which case it was measured from the label's content and is a whole number of centimetres.
 *
 * <p>Note: because {@code png} is an array, the generated {@code equals}/{@code hashCode}
 * compare it by identity, not content. This type is a plain result carrier, not a value
 * meant for comparison.
 */
public record RenderResult(byte[] png, int labelCount, int widthDots, int heightDots, int dpmm) {

  /** Label width in millimetres. */
  public double widthMm() {
    return widthDots / (double) dpmm;
  }

  /** Label height in millimetres. */
  public double heightMm() {
    return heightDots / (double) dpmm;
  }
}
