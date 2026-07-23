package io.github.nikwenk.zpltoimage.parser;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

/**
 * Converts ^FD payloads from the code page selected by ^CI into Unicode.
 *
 * <p>Input strings are byte-transparent (ISO-8859-1), so the original printer bytes
 * are recovered by masking each char with 0xFF.
 */
public final class Encodings {

    /**
     * Charsets 0-13 are all CP850; 13 is plain CP850 while 0-12 substitute a handful of
     * characters. Row 13 lists the CP850 characters, the other rows their replacements.
     */
    private static final String[][] CHARACTER_SETS_0_13 = {
        {"#", "0", "@", "[", "¢", "]", "^", "`", "{", "|", "}"},
        {"#", "0", "@", "⅓", "¢", "⅔", "^", "`", "¼", "½", "¾"},
        {"£", "0", "@", "[", "¢", "]", "^", "`", "{", "|", "}"},
        {"ƒ", "0", "§", "[", "IJ", "]", "^", "`", "{", "ij", "}"},
        {"#", "0", "@", "Æ", "Ø", "Å", "^", "`", "æ", "ø", "å"},
        {"Ü", "0", "É", "Ä", "Ö", "Å", "Ü", "é", "ä", "ö", "å"},
        {"#", "0", "§", "Ä", "Ö", "Ü", "^", "`", "ä", "ö", "ü"},
        {"£", "0", "à", "[", "ç", "]", "^", "`", "é", "|", "ù"},
        {"#", "0", "à", "â", "ç", "ê", "î", "ô", "é", "ù", "è"},
        {"£", "0", "§", "[", "ç", "é", "^", "ù", "à", "ò", "è"},
        {"#", "0", "§", "¡", "Ñ", "¿", "^", "`", "{", "ñ", "ç"},
        {"£", "0", "É", "Ä", "Ö", "Ü", "^", "ä", "ë", "ï", "ö"},
        {"#", "0", "@", "[", "¥", "]", "^", "`", "{", "|", "}"},
        {"#", "0", "@", "[", "\\", "]", "^", "`", "{", "|", "}"},
    };

    private static final Charset CP850 = Charset.forName("IBM850");
    private static final Charset CP1252 = Charset.forName("windows-1252");

    private Encodings() {}

    public static String toUnicodeText(String text, int charset) {
        byte[] raw = toBytes(text);

        if (charset >= 0 && charset <= 13) {
            String decoded = new String(raw, CP850);
            if (charset < 13) {
                String[] search = CHARACTER_SETS_0_13[13];
                String[] replace = CHARACTER_SETS_0_13[charset];
                for (int i = 0; i < search.length; i++) {
                    decoded = decoded.replace(search[i], replace[i]);
                }
            }
            return decoded;
        }

        if (charset == 27) return new String(raw, CP1252);

        // Everything else (notably ^CI28) is passed through as UTF-8.
        return new String(raw, StandardCharsets.UTF_8);
    }

    /** Recovers the original printer bytes from a byte-transparent string. */
    public static byte[] toBytes(String text) {
        byte[] raw = new byte[text.length()];
        for (int i = 0; i < text.length(); i++) {
            raw[i] = (byte) text.charAt(i);
        }
        return raw;
    }
}
