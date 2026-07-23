package io.github.nikwenk.zpltoimage.parser;

import io.github.nikwenk.zpltoimage.ZplParseException;

/** A single ZPL command handler. Returns an element to add, or null for state-only commands. */
public interface CommandParser {
    String prefix();
    Object parse(String command, VirtualPrinter printer) throws ZplParseException;

    default boolean canParse(String command) {
        return command.toUpperCase().startsWith(prefix().toUpperCase());
    }

    /** Builds a parser from a command prefix and its handler. */
    static CommandParser of(String prefix, ParseFn fn) {
        return new CommandParser() {
            @Override public String prefix() { return prefix; }
            @Override public Object parse(String command, VirtualPrinter printer) throws ZplParseException {
                return fn.parse(command, printer);
            }
        };
    }

    @FunctionalInterface
    interface ParseFn {
        Object parse(String command, VirtualPrinter printer) throws ZplParseException;
    }
}
