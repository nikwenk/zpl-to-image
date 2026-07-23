package io.github.nikwenk.zpltoimage.draw;

import io.github.nikwenk.zpltoimage.model.FontInfo;

import java.awt.Font;
import java.awt.FontFormatException;
import java.io.IOException;
import java.io.InputStream;

/**
 * Loads the bundled TTF fonts once at class-init time.
 *
 * ZPL font name mapping:
 *   font "0"  → HelveticaBoldCondensedCustom (scalable, used for font 0)
 *   font "B"  → DejaVuSansMonoBold
 *   font "GS" → ZplGSCustom (symbol font)
 *   all others (A, C–H) → DejaVuSansMono
 */
final class Fonts {

    static final Font HELVETICA_BOLD_CONDENSED;
    static final Font MONO;
    static final Font MONO_BOLD;
    static final Font ZPL_GS;

    static {
        try {
            HELVETICA_BOLD_CONDENSED = load("/fonts/HelveticaBoldCondensedCustom.ttf");
            MONO                     = load("/fonts/DejaVuSansMono.ttf");
            MONO_BOLD                = load("/fonts/DejaVuSansMonoBold.ttf");
            ZPL_GS                   = load("/fonts/ZplGSCustom.ttf");
        } catch (Exception e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private Fonts() {}

    /** A font downloaded via ~DU wins over the built-in mapping. */
    static Font resolve(FontInfo info) {
        return info.customFont != null ? info.customFont : forZplName(info.name);
    }

    static Font forZplName(String name) {
        return switch (name) {
            case "0"  -> HELVETICA_BOLD_CONDENSED;
            case "B"  -> MONO_BOLD;
            case "GS" -> ZPL_GS;
            default   -> MONO;
        };
    }

    private static Font load(String resource) throws IOException, FontFormatException {
        try (InputStream is = Fonts.class.getResourceAsStream(resource)) {
            if (is == null) throw new IOException("Font resource not found: " + resource);
            return Font.createFont(Font.TRUETYPE_FONT, is);
        }
    }
}
