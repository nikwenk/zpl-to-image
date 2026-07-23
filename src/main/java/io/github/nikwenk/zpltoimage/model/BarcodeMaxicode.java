package io.github.nikwenk.zpltoimage.model;

public final class BarcodeMaxicode implements LabelElement {

    /** Structured carrier message header: "[)>" RS "01" GS — separates primary from secondary data. */
    private static final String HEADER = "[)>\u001E01\u001D";

    public final LabelPosition position;
    /** ^BD parameter 1: 2 = numeric postal code, 3 = alphanumeric, 4-6 = no primary message. */
    public final int mode;
    public final boolean reversePrint;
    public final String data;

    public BarcodeMaxicode(LabelPosition position, int mode, boolean reversePrint, String data) {
        this.position = position;
        this.mode = mode;
        this.reversePrint = reversePrint;
        this.data = data;
    }

    /**
     * The primary message (postal code, country, service class) plus the secondary payload.
     *
     * @param primary   exactly 15 characters, as ISO 16023 expects: postal code padded to 9,
     *                  then the 3-digit country code, then the 3-digit class of service
     * @param secondary everything from the structured carrier header onwards
     */
    public record Input(String primary, String secondary) {}

    /**
     * Splits the ^FD payload into the two parts ISO 16023 distinguishes.
     *
     * <p>ZPL packs both into one field: the primary values come first, immediately followed
     * by the structured carrier header. Verified against real UPS labels — a payload of
     * {@code 988840000000000[)>…} means class 988, country 840 (USA), postal 000000000.
     *
     * @return null if the payload does not carry a usable primary message
     */
    public Input parseInput() {
        if (data == null) return null;

        int headerPos = data.indexOf(HEADER);
        if (headerPos < 0) return null;

        String head = data.substring(0, headerPos);
        // Class of service and country are three digits each, the rest is the postal code
        if (head.length() < 7) return null;

        String classOfService = head.substring(0, 3);
        String country        = head.substring(3, 6);
        String postalCode     = head.substring(6).trim();

        if (postalCode.length() > 9) postalCode = postalCode.substring(0, 9);
        String paddedPostal = postalCode + " ".repeat(9 - postalCode.length());

        return new Input(paddedPostal + country + classOfService, data.substring(headerPos));
    }

    @Override public boolean isReversePrint() { return reversePrint; }
}
