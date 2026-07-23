package io.github.nikwenk.zpltoimage.parser;

import java.util.List;

/**
 * Stored label formats: ^DF captures the following label under a name, ^XF recalls it.
 * Fields inside a recalled format are filled by number via ^FN.
 */
final class TemplateCommands {

    private TemplateCommands() {}

    static void register(List<CommandParser> into) {

        // ^DF — Download Format: stores the label being parsed as a named template
        into.add(CommandParser.of("^DF", (command, p) -> {
            String path = command.length() > 3 ? command.substring(3).trim() : "";
            p.nextDownloadFormatName = path.isEmpty() ? "R:UNKNOWN.ZPL" : path;
            return null;
        }));

        // ^XF — Recall Format: retrieves a stored template
        into.add(CommandParser.of("^XF", (command, p) -> {
            String path = command.length() > 3 ? command.substring(3).trim() : "";
            StoredFormat sf = p.storedFormats.get(path);
            return sf == null ? null : sf.toRecalledFormat();
        }));
    }
}
