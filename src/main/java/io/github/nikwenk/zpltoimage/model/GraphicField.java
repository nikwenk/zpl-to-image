package io.github.nikwenk.zpltoimage.model;

/**
 * @param data  Bitmap rows, already decoded from ASCII hex / run-length / :Z64: at parse time.  */
public record GraphicField(LabelPosition position, byte[] data, int totalByteCount, int rowByteCount, boolean reversePrint, int magnificationX, int magnificationY) implements LabelElement {
}
