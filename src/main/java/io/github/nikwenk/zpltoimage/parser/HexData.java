package io.github.nikwenk.zpltoimage.parser;

import io.github.nikwenk.zpltoimage.ZplParseException;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.InflaterInputStream;

/** Decodes the two escaping schemes ZPL uses for embedded payloads. */
public final class HexData {

    private static final int MAX_EMBEDDED_FILE_BYTES = 3 * 1024 * 1024;
    private static final String Z64_PREFIX = ":Z64:";

    /** Run-length markers: each stands for a repeat count of the character that follows. */
    private static final Map<Character, Integer> COMPRESS_COUNTS = new HashMap<>();
    static {
        String upper = "GHIJKLMNOPQRSTUVWXY";       // 1..19
        for (int i = 0; i < upper.length(); i++) COMPRESS_COUNTS.put(upper.charAt(i), i + 1);
        String lower = "ghijklmnopqrstuvwxyz";      // 20, 40, 60 ... 400
        for (int i = 0; i < lower.length(); i++) COMPRESS_COUNTS.put(lower.charAt(i), (i + 1) * 20);
    }

    private HexData() {}

    /**
     * Replaces {@code <escapeChar><hh>} sequences with the byte they encode.
     * Operates on and returns a byte-transparent string, so ^CI conversion still applies afterwards.
     */
    public static String decodeEscapedString(String value, char escapeChar) {
        StringBuilder out = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == escapeChar && i + 2 < value.length()) {
                int hi = Character.digit(value.charAt(i + 1), 16);
                int lo = Character.digit(value.charAt(i + 2), 16);
                if (hi >= 0 && lo >= 0) {
                    out.append((char) ((hi << 4) | lo));
                    i += 2;
                    continue;
                }
            }
            out.append(c);
        }
        return out.toString();
    }

    /**
     * Decodes ^GF / ~DG bitmap payloads: either {@code :Z64:} (base64 + zlib) or ASCII hex
     * with ZPL run-length compression.
     *
     * @param rowBytes bytes per bitmap row, needed to expand the row-fill markers
     */
    public static byte[] decodeGraphicFieldData(String data, int rowBytes) throws ZplParseException {
        if (data.startsWith(Z64_PREFIX)) return decodeZ64(data);

        StringBuilder result = new StringBuilder();
        StringBuilder line = new StringBuilder();
        String prevLine = "";
        int compressCount = 0;
        int rowHex = rowBytes * 2;

        for (int i = 0; i < data.length(); i++) {
            char c = data.charAt(i);

            if (rowHex > 0 && line.length() >= rowHex) {
                prevLine = line.toString();
                line.setLength(0);
                result.append(prevLine);
                checkSize(result.length());
            }

            Integer repeat = COMPRESS_COUNTS.get(c);
            if (repeat != null) {
                compressCount += repeat;
                continue;
            }

            switch (c) {
                case ',' -> { fill(line, rowHex, '0'); continue; }   // pad rest of row with zero bits
                case '!' -> { fill(line, rowHex, '1'); continue; }   // pad rest of row with one bits
                case ':' -> { line.append(prevLine); continue; }     // repeat previous row
                default  -> { }
            }

            int n = Math.max(compressCount, 1);
            checkSize(result.length() + line.length() + n);
            line.append(String.valueOf(c).repeat(n));
            compressCount = 0;
        }

        result.append(line);
        return hexToBytes(result.toString());
    }

    private static void fill(StringBuilder line, int rowHex, char c) {
        if (rowHex > line.length()) {
            line.append(String.valueOf(c).repeat(rowHex - line.length()));
        }
    }

    private static void checkSize(int hexLength) throws ZplParseException {
        if (hexLength > 2 * MAX_EMBEDDED_FILE_BYTES) {
            throw new ZplParseException(
                "Embedded file size cannot be greater than " + (MAX_EMBEDDED_FILE_BYTES / (1024 * 1024)) + " MB");
        }
    }

    private static byte[] hexToBytes(String hex) {
        int len = hex.length() / 2;
        byte[] out = new byte[len];
        for (int i = 0; i < len; i++) {
            int hi = Character.digit(hex.charAt(i * 2), 16);
            int lo = Character.digit(hex.charAt(i * 2 + 1), 16);
            if (hi < 0 || lo < 0) return java.util.Arrays.copyOf(out, i);
            out[i] = (byte) ((hi << 4) | lo);
        }
        return out;
    }

    private static byte[] decodeZ64(String data) throws ZplParseException {
        String value = data.substring(Z64_PREFIX.length());
        int crcSep = value.lastIndexOf(':');
        if (crcSep >= 0) value = value.substring(0, crcSep);

        try {
            byte[] compressed = Base64.getDecoder().decode(value);
            try (InflaterInputStream inf = new InflaterInputStream(new ByteArrayInputStream(compressed));
                 ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = inf.read(buf)) != -1) {
                    out.write(buf, 0, n);
                    checkSize(out.size() * 2);
                }
                return out.toByteArray();
            }
        } catch (ZplParseException e) {
            throw e;
        } catch (Exception e) {
            throw new ZplParseException("Failed to decode :Z64: payload", e);
        }
    }
}
