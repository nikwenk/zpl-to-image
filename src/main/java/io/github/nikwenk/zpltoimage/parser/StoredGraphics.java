package io.github.nikwenk.zpltoimage.parser;

/** Graphics data stored by ~DG, retrieved by ^XG / ^IL. Already decoded to raw bitmap rows. */
record StoredGraphics(int totalBytes, int rowBytes, byte[] data) {
}
