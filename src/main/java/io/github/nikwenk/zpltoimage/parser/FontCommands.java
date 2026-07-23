package io.github.nikwenk.zpltoimage.parser;

import io.github.nikwenk.zpltoimage.ZplParseException;
import io.github.nikwenk.zpltoimage.model.FontInfo;
import io.github.nikwenk.zpltoimage.model.FontOrientation;

import java.awt.Font;
import java.io.ByteArrayInputStream;
import java.util.List;

import static io.github.nikwenk.zpltoimage.parser.CommandArgs.*;

/**
 * Everything that decides how text is rendered: font selection (^A, ^CF), font aliases
 * and downloads (^CW, ~DU), the symbol font (^GS), and the payload code page (^CI).
 */
final class FontCommands {

    private FontCommands() {}

    static void register(List<CommandParser> into) {

        // ^A — Change Font for next field: ^A<name><orientation>,<height>,<width>[,<path>]
        into.add(CommandParser.of("^A", (command, p) -> {
            String[] parts = split(command, "^A");
            if (parts.length == 0 || parts[0].isEmpty()) {
                p.nextFont = null;   // fall back to the ^CF default
                return null;
            }

            String fontName = toValidFontName(parts[0]);

            // "^A@" references a downloaded font by path, anything else by ^CW alias.
            Font customFont;
            if (parts[0].charAt(0) == '@') {
                customFont = parts.length > 3 ? p.storedFonts.get(parts[3].trim()) : null;
            } else {
                customFont = p.storedFonts.get(p.storedFontAliases.get(fontName));
            }

            FontInfo font = new FontInfo(fontName, 0, 0, p.defaultFont.orientation, customFont);
            if (customFont == null && !font.isStandardFont()) {
                font = p.defaultFont;
            }

            FontOrientation orient = parts[0].length() > 1
                ? FontOrientation.fromChar(parts[0].charAt(1))
                : font.orientation;
            double height = parts.length > 1 ? parseDouble(parts[1], 0) : 0;
            double width  = parts.length > 2 ? parseDouble(parts[2], 0) : 0;

            p.nextFont = new FontInfo(font.name, width, height, orient, font.customFont);
            return null;
        }));

        // ^CF — Change Default Font
        into.add(CommandParser.of("^CF", (command, p) -> {
            String[] parts = split(command, "^CF");
            String fontName = p.defaultFont.name;
            double height = 0, width = 0;
            if (parts.length > 0 && !parts[0].isEmpty()) {
                fontName = String.valueOf(Character.toUpperCase(parts[0].charAt(0)));
            }
            if (parts.length > 1) height = parseDouble(parts[1], 0);
            if (parts.length > 2) width  = parseDouble(parts[2], 0);
            p.defaultFont = new FontInfo(fontName, width, height, p.defaultFont.orientation);
            return null;
        }));

        // ^CI — Change International Charset: selects the code page for ^FD payloads
        into.add(CommandParser.of("^CI", (command, p) -> {
            String[] parts = split(command, "^CI");
            p.currentCharset = parts.length > 0 ? parseInt(parts[0], 0) : 0;
            return null;
        }));

        // ^CW — Change Font Alias: binds a single-letter font name to a downloaded font
        into.add(CommandParser.of("^CW", (command, p) -> {
            String[] parts = split(command, "^CW");
            String alias = parts.length > 0 ? toValidFontName(parts[0]) : "";
            String path  = parts.length > 1 ? parts[1].trim() : "";
            if (!alias.isEmpty() && !path.isEmpty()) {
                p.storedFontAliases.put(alias, path);
            }
            return null;
        }));

        // ~DU — Download Unbounded TrueType Font
        into.add(CommandParser.of("~DU", (command, p) -> {
            String raw = command.length() > 3 ? command.substring(3) : "";
            String[] parts = raw.split(",", 3);

            String path = parts.length > 0 && !parts[0].isEmpty() ? parts[0] : "R:UNKNOWN.FNT";
            if (!isValidDevice(path)) return null;

            int totalBytes = parts.length > 1 ? parseInt(parts[1], 0) : 0;
            if (parts.length < 3 || parts[2].isEmpty()) return null;

            byte[] fontData = HexData.decodeGraphicFieldData(parts[2], totalBytes);
            if (fontData.length == 0) return null;

            try {
                Font font = Font.createFont(Font.TRUETYPE_FONT, new ByteArrayInputStream(fontData));
                p.storedFonts.put(ensureFontExtension(path), font);
            } catch (Exception e) {
                throw new ZplParseException("Failed to parse embedded TrueType font", e);
            }
            return null;
        }));

        // ^GS — Graphic Symbol: selects the ZPL symbol font for the next field
        into.add(CommandParser.of("^GS", (command, p) -> {
            String[] parts = split(command, "^GS");
            FontOrientation orient = parseOrientation(parts);
            double height = parts.length > 1 ? parseDouble(parts[1], 24) : 24;
            double width  = parts.length > 2 ? parseDouble(parts[2], 24) : 24;
            p.nextFont = new FontInfo("GS", width, height, orient);
            return null;
        }));
    }

    /** ZPL font names are a single letter or digit; anything else falls back to "A". */
    private static String toValidFontName(String value) {
        String v = value.trim().toUpperCase();
        if (v.isEmpty()) return "";
        char c = v.charAt(0);
        return (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') ? String.valueOf(c) : "A";
    }

    /** Stored-object paths must name one of the printer's memory devices. */
    private static boolean isValidDevice(String path) {
        int colon = path.indexOf(':');
        if (colon < 1) return false;
        return "REBAZ".contains(path.substring(0, colon).toUpperCase());
    }

    private static String ensureFontExtension(String path) {
        int dot = path.indexOf('.');
        if (dot >= 0) {
            String ext = path.substring(dot + 1).toUpperCase();
            if (ext.equals("TTF") || ext.equals("FNT")) return path;
            return path.substring(0, dot) + ".TTF";
        }
        return path + ".TTF";
    }
}
