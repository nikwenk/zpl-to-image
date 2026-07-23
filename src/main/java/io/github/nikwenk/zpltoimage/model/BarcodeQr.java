package io.github.nikwenk.zpltoimage.model;

public final class BarcodeQr implements LabelElement {
    public final LabelPosition position;
    public final int magnification;
    public final int height;
    public final boolean reversePrint;
    public final String data;

    public BarcodeQr(LabelPosition position, int magnification, int height,
                     boolean reversePrint, String data) {
        this.position = position;
        this.magnification = magnification;
        this.height = height;
        this.reversePrint = reversePrint;
        this.data = data;
    }

    /** Parses the ZPL QR data format: <errorLevel><,A|M>,<mode><data> */
    public QrInput parseInput() {
        if (data == null || data.length() < 4) return null;
        char errorLevel = data.charAt(0);
        boolean manual = data.charAt(1) == 'M';
        String payload = data.substring(3);

        if (manual && !payload.isEmpty()) {
            char mode = payload.charAt(0);
            payload = payload.substring(1);
            if (mode == 'B') {
                if (payload.length() < 5) return null;
                int len = Integer.parseInt(payload.substring(0, 4));
                payload = payload.substring(4, Math.min(4 + len, payload.length()));
            }
            return new QrInput(payload, errorLevel);
        }
        return new QrInput(payload, errorLevel);
    }

    public record QrInput(String data, char errorLevel) {}

    @Override public boolean isReversePrint() { return reversePrint; }
}
