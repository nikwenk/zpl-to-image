package io.github.nikwenk.zpltoimage.parser;

import static io.github.nikwenk.zpltoimage.parser.CommandArgs.parseBarcodeHeight;
import static io.github.nikwenk.zpltoimage.parser.CommandArgs.parseBool;
import static io.github.nikwenk.zpltoimage.parser.CommandArgs.parseDouble;
import static io.github.nikwenk.zpltoimage.parser.CommandArgs.parseInt;
import static io.github.nikwenk.zpltoimage.parser.CommandArgs.parseOrientation;
import static io.github.nikwenk.zpltoimage.parser.CommandArgs.parsePositiveInt;
import static io.github.nikwenk.zpltoimage.parser.CommandArgs.split;

import java.util.List;

import io.github.nikwenk.zpltoimage.model.BarcodeDimensions;
import io.github.nikwenk.zpltoimage.parser.FieldResolver.BarcodeConfig;

/**
 * Barcode selection commands. Each stores a {@link BarcodeConfig} on the printer; the
 * payload arrives later via ^FD and the two are joined at ^FS.
 */
final class BarcodeCommands {

  private BarcodeCommands() {
  }

  static void register(List<CommandParser> into) {

    // ^BY — Barcode Field Default: module width, wide/narrow ratio, height
    into.add(CommandParser.of("^BY", (command, p) -> {
      String[] parts = split(command, "^BY");
      BarcodeDimensions cur = p.defaultBarcodeDimensions;
      int moduleWidth = parts.length > 0 ? parsePositiveInt(parts[0], cur.moduleWidth()) : cur.moduleWidth();
      double ratio = parts.length > 1 ? parseDouble(parts[1], cur.widthRatio()) : cur.widthRatio();
      int height = parts.length > 2 ? parsePositiveInt(parts[2], cur.height()) : cur.height();
      // Real labels do emit out-of-range values (^BY126,126 appears in the wild); left
      // unclamped they would scale a later linear barcode far past the label edge.
      moduleWidth = Math.clamp(moduleWidth, 1, 10);
      ratio = Math.clamp(ratio, 2.0, 3.0);   // ZPL only allows 2.0-3.0
      p.defaultBarcodeDimensions = new BarcodeDimensions(moduleWidth, height, ratio);
      return null;
    }));

    // ^BC — Code 128
    into.add(CommandParser.of("^BC", (command, p) -> {
      String[] parts = split(command, "^BC");
      char mode = parts.length > 5 && !parts[5].isEmpty()
          ? Character.toUpperCase(parts[5].charAt(0)) : 'N';
      p.nextElementFieldElement = new BarcodeConfig.Code128(
          parseOrientation(parts, p.defaultOrientation), height(parts, 1, p),
          parseBool(parts, 2, true), parseBool(parts, 3, false), parseBool(parts, 4, false),
          mode);
      return null;
    }));

    // ^BE — EAN-13. Unlike ^BC and ^B2 this command has no check digit parameter; EAN-13
    // always carries one and it is computed while encoding.
    into.add(CommandParser.of("^BE", (command, p) -> {
      String[] parts = split(command, "^BE");
      p.nextElementFieldElement = new BarcodeConfig.Ean13(
          parseOrientation(parts, p.defaultOrientation), height(parts, 1, p),
          parseBool(parts, 2, true), parseBool(parts, 3, false));
      return null;
    }));

    // ^B2 — Interleaved 2 of 5
    into.add(CommandParser.of("^B2", (command, p) -> {
      String[] parts = split(command, "^B2");
      p.nextElementFieldElement = new BarcodeConfig.TwoOf5(
          parseOrientation(parts, p.defaultOrientation), height(parts, 1, p),
          parseBool(parts, 2, true), parseBool(parts, 3, false), parseBool(parts, 4, false));
      return null;
    }));

    // ^B3 — Code 39. Note the shifted layout: mod43 sits before the height.
    into.add(CommandParser.of("^B3", (command, p) -> {
      String[] parts = split(command, "^B3");
      boolean mod43 = parseBool(parts, 1, false);
      p.nextElementFieldElement = new BarcodeConfig.Code39(
          parseOrientation(parts, p.defaultOrientation), height(parts, 2, p),
          parseBool(parts, 3, true), parseBool(parts, 4, false),
          false,   // Code 39 carries its check digit via mod43, not a separate flag
          mod43);
      return null;
    }));

    // ^B7 — PDF417
    into.add(CommandParser.of("^B7", (command, p) -> {
      String[] parts = split(command, "^B7");
      int security = parts.length > 2 ? parseInt(parts[2], 0) : 0;
      int columns = parts.length > 3 ? parseInt(parts[3], 0) : 0;
      int rows = parts.length > 4 ? parseInt(parts[4], 0) : 0;
      p.nextElementFieldElement = new BarcodeConfig.Pdf417(
          parseOrientation(parts, p.defaultOrientation), height(parts, 1, p),
          security, columns, rows, parseBool(parts, 5, false));
      return null;
    }));

    // ^BO / ^B0 — Aztec: orientation, magnification, ECI (unused), size/mode.
    // The guide documents this symbology twice with identical parameters, once spelled with
    // the letter O and once with a zero; printers accept either, so both are registered.
    CommandParser.ParseFn aztec = (command, p) -> {
      // Both spellings are three characters, which is all split() takes from the prefix.
      String[] parts = split(command, "^BO");
      int magnification = parts.length > 1 ? parseInt(parts[1], 1) : 1;
      int size = parts.length > 3 ? parseInt(parts[3], 0) : 0;
      p.nextElementFieldElement = new BarcodeConfig.Aztec(
          parseOrientation(parts, p.defaultOrientation), magnification, size);
      return null;
    };
    into.add(CommandParser.of("^BO", aztec));
    into.add(CommandParser.of("^B0", aztec));

    // ^BX — DataMatrix
    into.add(CommandParser.of("^BX", (command, p) -> {
      String[] parts = split(command, "^BX");
      int quality = parts.length > 2 ? parseInt(parts[2], 200) : 200;
      int columns = parts.length > 3 ? parseInt(parts[3], 0) : 0;
      int rows = parts.length > 4 ? parseInt(parts[4], 0) : 0;
      p.nextElementFieldElement = new BarcodeConfig.Datamatrix(
          parseOrientation(parts, p.defaultOrientation), height(parts, 1, p), quality, columns, rows);
      return null;
    }));

    // ^BQ — QR code. Orientation and model parameters are ignored.
    into.add(CommandParser.of("^BQ", (command, p) -> {
      String[] parts = split(command, "^BQ");
      int magnification = parts.length > 2 ? parseInt(parts[2], 1) : 1;
      p.nextElementFieldElement = new BarcodeConfig.Qr(magnification);
      return null;
    }));

    // ^BD — Maxicode. Only the mode is honoured; symbol number and total are ignored.
    into.add(CommandParser.of("^BD", (command, p) -> {
      String[] parts = split(command, "^BD");
      int mode = parts.length > 0 ? parseInt(parts[0], 2) : 2;
      p.nextElementFieldElement = new BarcodeConfig.Maxicode(mode);
      return null;
    }));
  }

  /** Barcode height at {@code index}, falling back to the ^BY default. */
  private static int height(String[] parts, int index, VirtualPrinter p) {
    int def = p.defaultBarcodeDimensions.height();
    return parts.length > index ? parseBarcodeHeight(parts[index], def) : def;
  }
}
