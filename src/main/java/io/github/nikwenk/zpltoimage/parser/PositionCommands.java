package io.github.nikwenk.zpltoimage.parser;

import io.github.nikwenk.zpltoimage.model.FieldAlignment;
import io.github.nikwenk.zpltoimage.model.FontOrientation;
import io.github.nikwenk.zpltoimage.model.LabelPosition;

import java.util.List;

import static io.github.nikwenk.zpltoimage.parser.CommandArgs.*;

/** Label-wide and next-element positioning: ^LH ^LR ^PW ^PO ^FW ^FO ^FT. */
final class PositionCommands {

    private PositionCommands() {}

    static void register(List<CommandParser> into) {

        // ^LH — Label Home: sets the origin offset for all ^FO coordinates
        into.add(CommandParser.of("^LH", (command, p) -> {
            String[] parts = split(command, "^LH");
            int x = parts.length > 0 ? parseInt(parts[0], 0) : 0;
            int y = parts.length > 1 ? parseInt(parts[1], 0) : 0;
            p.labelHomePosition = new LabelPosition(x, y, false, false);
            return null;
        }));

        // ^LR — Label Reverse Print
        into.add(CommandParser.of("^LR", (command, p) -> {
            String[] parts = split(command, "^LR");
            p.labelReverse = parseBool(parts, 0, false);
            return null;
        }));

        // ^PW — Print Width
        into.add(CommandParser.of("^PW", (command, p) -> {
            String[] parts = split(command, "^PW");
            p.printWidth = parts.length > 0 ? parseInt(parts[0], 0) : 0;
            return null;
        }));

        // ^PO — Print Orientation: I=inverted (180° flip of entire label), N=normal.
        // NOT to be confused with ^FW, which sets the default field write direction.
        into.add(CommandParser.of("^PO", (command, p) -> {
            String[] parts = split(command, "^PO");
            if (parts.length > 0 && !parts[0].isEmpty()) {
                p.labelInverted = Character.toUpperCase(parts[0].trim().charAt(0)) == 'I';
            }
            return null;
        }));

        // ^FW — Field Write Direction: default orientation for all subsequent fields
        into.add(CommandParser.of("^FW", (command, p) -> {
            String[] parts = split(command, "^FW");
            if (parts.length > 0 && !parts[0].isEmpty()) {
                p.setDefaultOrientation(FontOrientation.fromChar(parts[0].charAt(0)));
            }
            if (parts.length > 1 && !parts[1].isEmpty()) {
                FieldAlignment align = FieldAlignment.fromZplCode(parts[1]);
                if (align != null) p.defaultAlignment = align;
            }
            return null;
        }));

        // ^FO — Field Origin: top-left position for the next element
        into.add(CommandParser.of("^FO", (command, p) -> {
            String[] parts = split(command, "^FO");
            Integer x = parseCoordinate(parts, 0);
            Integer y = parseCoordinate(parts, 1);
            applyAlignment(parts, p);
            p.nextElementPosition = new LabelPosition(
                x != null ? x : 0, y != null ? y : 0, false, false).add(p.labelHomePosition);
            return null;
        }));

        // ^FT — Field Typeset: like ^FO but anchored at the baseline.
        // With no usable coordinates it continues where the previous ^FT field ended.
        into.add(CommandParser.of("^FT", (command, p) -> {
            String[] parts = split(command, "^FT");
            Integer x = parseCoordinate(parts, 0);
            Integer y = parseCoordinate(parts, 1);
            applyAlignment(parts, p);
            boolean automatic = x == null && y == null;
            p.nextElementPosition = new LabelPosition(
                x != null ? x : 0, y != null ? y : 0, true, automatic).add(p.labelHomePosition);
            return null;
        }));
    }

    private static Integer parseCoordinate(String[] parts, int index) {
        return parts.length > index ? parseDimension(parts[index]) : null;
    }

    /** Third ^FO / ^FT parameter: origin alignment, given as 0, 1 or 2. */
    private static void applyAlignment(String[] parts, VirtualPrinter p) {
        FieldAlignment align = parts.length > 2 ? FieldAlignment.fromZplCode(parts[2]) : null;
        if (align != null) p.nextElementAlignment = align;
    }
}
