package io.github.nikwenk.zpltoimage.parser;

import io.github.nikwenk.zpltoimage.ZplParseException;
import io.github.nikwenk.zpltoimage.model.LabelElement;
import io.github.nikwenk.zpltoimage.model.LabelInfo;
import io.github.nikwenk.zpltoimage.parser.StoredFormat.RecalledFormat;

import java.util.ArrayList;
import java.util.List;

/**
 * Parses ZPL II data into a list of LabelInfo objects.
 *
 * <p>The individual command handlers live in the {@code *Commands} classes; this class
 * owns only the ^XA…^XZ label loop and the dispatch to them.
 */
public final class ZplParser {

    private final List<CommandParser> parsers;

    public ZplParser() {
        this.parsers = buildParsers();
    }

    public List<LabelInfo> parse(String zpl) throws ZplParseException {
        List<String> commands = ZplTokenizer.tokenize(zpl);
        List<LabelInfo> results = new ArrayList<>();
        List<Object> resultElements = new ArrayList<>();
        VirtualPrinter printer = new VirtualPrinter();
        RecalledFormat currentRecalledFormat = null;

        for (String command : commands) {
            String up = command.toUpperCase();

            if (up.startsWith("^XA")) {
                printer.resetLabelState();
                currentRecalledFormat = null;
                continue;
            }

            if (up.startsWith("^XZ")) {
                List<Object> resolved = currentRecalledFormat != null
                    ? currentRecalledFormat.resolveElements()
                    : List.of();
                resultElements.addAll(resolved);

                if (!resultElements.isEmpty()) {
                    if (printer.nextDownloadFormatName.isEmpty()) {
                        results.add(new LabelInfo(printer.printWidth, printer.labelInverted,
                            drawableOnly(resultElements)));
                    } else {
                        printer.storedFormats.put(printer.nextDownloadFormatName,
                            new StoredFormat(printer.labelInverted, new ArrayList<>(resultElements)));
                    }
                }
                resultElements.clear();
                continue;
            }

            for (CommandParser cp : parsers) {
                if (!cp.canParse(command)) continue;

                Object el = cp.parse(command, printer);
                if (el == null) break;

                if (el instanceof RecalledFormat rf) {
                    if (currentRecalledFormat != null) {
                        resultElements.addAll(currentRecalledFormat.resolveElements());
                    }
                    currentRecalledFormat = rf;
                    printer.labelInverted = rf.inverted;
                    break;
                }

                if (currentRecalledFormat != null && currentRecalledFormat.addElement(el)) break;

                resultElements.add(el);
                break;
            }
        }

        return results;
    }

    /**
     * Keeps only the drawable elements.
     *
     * <p>The parse channel also carries template bookkeeping (^FN slots and their data).
     * Those are consumed by a surrounding ^XF; a stray ^FN without one leaves a leftover
     * here, which the drawer has always ignored. Filtering makes that explicit and lets
     * {@link LabelInfo} state what it actually holds.
     */
    private static List<LabelElement> drawableOnly(List<Object> elements) {
        List<LabelElement> drawable = new ArrayList<>(elements.size());
        for (Object el : elements) {
            if (el instanceof LabelElement le) drawable.add(le);
        }
        return drawable;
    }

    /**
     * Command registry, grouped by category.
     *
     * <p>One class per command (39 of them) was rejected on purpose: that many Java
     * classes carrying more boilerplate than logic would be harder to navigate, not
     * easier. Grouping keeps each file at a readable size instead.
     *
     * <p>Order is irrelevant for correctness — every prefix is three characters and
     * mutually distinct, except "^A", which no other prefix starts with.
     */
    private static List<CommandParser> buildParsers() {
        List<CommandParser> list = new ArrayList<>();
        PositionCommands.register(list);
        FieldCommands.register(list);
        FontCommands.register(list);
        BarcodeCommands.register(list);
        GraphicCommands.register(list);
        TemplateCommands.register(list);
        return list;
    }
}
