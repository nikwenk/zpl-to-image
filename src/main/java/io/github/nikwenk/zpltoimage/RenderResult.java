package io.github.nikwenk.zpltoimage;

/**
 * Result of rendering one label from a ZPL source.
 *
 * @param png  PNG image bytes of the label selected by {@link RenderOptions#labelIndex()}
 * @param labelCount  total number of labels in the ZPL source. Valid values for
 *   {@code labelIndex} are {@code 0..labelCount - 1}, so a caller can page through a
 *   multi-label file by re-rendering with the next index.
 *
 * <p>Note: because {@code png} is an array, the generated {@code equals}/{@code hashCode}
 * compare it by identity, not content. This type is a plain result carrier, not a value
 * meant for comparison.
 */
public record RenderResult(byte[] png, int labelCount) {
}
