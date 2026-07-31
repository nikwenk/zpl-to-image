package io.github.nikwenk.zpltoimage.parser;

import static io.github.nikwenk.zpltoimage.parser.CommandArgs.parseInt;
import static io.github.nikwenk.zpltoimage.parser.CommandArgs.split;

import java.util.List;

import io.github.nikwenk.zpltoimage.model.FieldBlock;
import io.github.nikwenk.zpltoimage.model.TextAlignment;
import io.github.nikwenk.zpltoimage.parser.StoredFormat.RecalledFieldData;
import io.github.nikwenk.zpltoimage.parser.StoredFormat.StoredField;

/** Field payload and the ^FS commit that turns accumulated state into an element. */
final class FieldCommands {

  private FieldCommands() {
  }

  static void register(List<CommandParser> into) {

    // ^FD — Field Data: the text/data to render
    into.add(CommandParser.of("^FD", (command, p) -> {
      p.nextElementFieldData = fieldData(command, p);
      return null;
    }));

    // ^FV — Field Variable (same as ^FD for our purposes)
    into.add(CommandParser.of("^FV", (command, p) -> {
      p.nextElementFieldData = fieldData(command, p);
      return null;
    }));

    // ^FB — Field Block: text wrapping
    into.add(CommandParser.of("^FB", (command, p) -> {
      String[] parts = split(command, "^FB");
      int width = parts.length > 0 ? parseInt(parts[0], 0) : 0;
      int maxLines = parts.length > 1 ? parseInt(parts[1], 1) : 1;
      int spacing = parts.length > 2 ? parseInt(parts[2], 0) : 0;
      TextAlignment align = parts.length > 3
          ? TextAlignment.fromZplCode(parts[3]) : TextAlignment.LEFT;
      p.nextElementFieldElement = new FieldBlock(width, maxLines, spacing, align);
      return null;
    }));

    // ^FP — Field Parameter. Only the inter-character gap is honoured: the V/R printing
    // directions need the ^FO/^FT justification interactions the guide defers to its
    // "Field Interactions" appendix, and no observed label uses them. The gap is defined
    // as 0 to 9999 (guide p. 202).
    into.add(CommandParser.of("^FP", (command, p) -> {
      String[] parts = split(command, "^FP");
      p.nextElementCharacterGap = parts.length > 1
          ? Math.clamp(parseInt(parts[1], 0), 0, 9999) : 0;
      return null;
    }));

    // ^FR — Field Reverse Print
    into.add(CommandParser.of("^FR", (command, p) -> {
      p.nextElementFieldReverse = true;
      return null;
    }));

    // ^FH — Field Hex: the next ^FD data contains hex-escaped characters
    into.add(CommandParser.of("^FH", (command, p) -> {
      String[] parts = split(command, "^FH");
      p.nextHexEscapeChar = (parts.length > 0 && !parts[0].isEmpty())
          ? (byte) parts[0].charAt(0) : (byte) '_';
      return null;
    }));

    // ^FN — Field Number: tags a field for template recall
    into.add(CommandParser.of("^FN", (command, p) -> {
      String[] parts = split(command, "^FN");
      p.nextElementFieldNumber = parts.length > 0 ? parseInt(parts[0], -1) : -1;
      return null;
    }));

    // ^FS — Field Separator: commits the accumulated field state into an element
    into.add(CommandParser.of("^FS", (command, p) -> {
      try {
        return resolveField(p);
      } finally {
        p.resetFieldState();
      }
    }));
  }

  /** Extracts ^FD/^FV payload, expanding hex escapes when a preceding ^FH armed them. */
  private static String fieldData(String command, VirtualPrinter p) {
    String text = command.length() > 3 ? command.substring(3) : "";
    if (p.nextHexEscapeChar != 0) {
      text = HexData.decodeEscapedString(text, (char) (p.nextHexEscapeChar & 0xFF));
    }
    return text;
  }

  /**
   * Resolves the current VirtualPrinter field state into a concrete element.
   * Handles normal fields, stored template fields, and recalled field data.
   */
  private static Object resolveField(VirtualPrinter p) {
    if (p.nextElementFieldNumber < 0) {
      // Normal field — resolve immediately
      return FieldResolver.resolve(FieldState.from(p), p.nextElementFieldData);
    }

    if (!p.nextDownloadFormatName.isEmpty()) {
      // Inside a ^DF block — store the field slot
      return new StoredField(p.nextElementFieldNumber, FieldState.from(p));
    }

    // Inside a recalled template — provide data for a numbered slot
    return new RecalledFieldData(p.nextElementFieldNumber, p.nextElementFieldData);
  }
}
