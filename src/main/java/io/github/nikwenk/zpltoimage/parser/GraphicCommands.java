package io.github.nikwenk.zpltoimage.parser;

import static io.github.nikwenk.zpltoimage.parser.CommandArgs.parseInt;
import static io.github.nikwenk.zpltoimage.parser.CommandArgs.parsePositiveInt;
import static io.github.nikwenk.zpltoimage.parser.CommandArgs.split;

import java.util.Arrays;
import java.util.List;

import io.github.nikwenk.zpltoimage.model.GraphicField;
import io.github.nikwenk.zpltoimage.model.LabelPosition;
import io.github.nikwenk.zpltoimage.model.LineColor;
import io.github.nikwenk.zpltoimage.parser.FieldResolver.ShapeConfig;

/**
 * Drawing primitives and bitmaps: ^GB ^GC ^GD ^GF ~DG ^XG ^IL.
 * ^GB, ^GC and ^GD defer to ^FS like barcodes do; ^GF and the recall commands emit directly.
 */
final class GraphicCommands {

  private GraphicCommands() {
  }

  static void register(List<CommandParser> into) {

    // ^GB — Graphic Box
    into.add(CommandParser.of("^GB", (command, p) -> {
      String[] parts = split(command, "^GB");
      int border = parts.length > 2 ? parsePositiveInt(parts[2], 1) : 1;
      int width = parts.length > 0 ? Math.max(parsePositiveInt(parts[0], 1), border) : border;
      int height = parts.length > 1 ? Math.max(parsePositiveInt(parts[1], 1), border) : border;
      int rounding = parts.length > 4 ? parseInt(parts[4], 0) : 0;
      if (rounding < 0 || rounding > 8) {
        rounding = 0;
      }
      p.nextElementFieldElement = new ShapeConfig.Box(
          width, height, border, lineColor(parts, 3), rounding);
      return null;
    }));

    // ^GC — Graphic Circle
    into.add(CommandParser.of("^GC", (command, p) -> {
      String[] parts = split(command, "^GC");
      int diameter = parts.length > 0 ? parsePositiveInt(parts[0], 3) : 3;
      int border = parts.length > 1 ? parsePositiveInt(parts[1], 1) : 1;
      p.nextElementFieldElement = new ShapeConfig.Circle(
          diameter, border, lineColor(parts, 2));
      return null;
    }));

    // ^GE — Graphic Ellipse. Width and height fall back to the border thickness, so a bare
    // ^GE still describes a shape rather than collapsing to nothing.
    into.add(CommandParser.of("^GE", (command, p) -> {
      String[] parts = split(command, "^GE");
      int border = parts.length > 2 ? parsePositiveInt(parts[2], 1) : 1;
      int width = parts.length > 0 ? parsePositiveInt(parts[0], border) : border;
      int height = parts.length > 1 ? parsePositiveInt(parts[1], border) : border;
      p.nextElementFieldElement = new ShapeConfig.Ellipse(
          width, height, border, lineColor(parts, 3));
      return null;
    }));

    // ^GD — Graphic Diagonal Line
    into.add(CommandParser.of("^GD", (command, p) -> {
      String[] parts = split(command, "^GD");
      int width = parts.length > 0 ? parsePositiveInt(parts[0], 1) : 1;
      int height = parts.length > 1 ? parsePositiveInt(parts[1], 1) : 1;
      int border = parts.length > 2 ? parsePositiveInt(parts[2], 1) : 1;
      char orient = parts.length > 4 && !parts[4].isEmpty()
          ? Character.toUpperCase(parts[4].charAt(0)) : 'R';
      // The guide spells the orientations "R (or /)" and "L (or \)"; only the letters
      // reached the renderer, so a backslash silently produced a right-leaning line.
      if (orient == '\\') {
        orient = 'L';
      }
      p.nextElementFieldElement = new ShapeConfig.DiagonalLine(
          width, height, border, lineColor(parts, 3), orient);
      return null;
    }));

    // ^GF — Graphic Field: bitmap encoded inline
    into.add(CommandParser.of("^GF", (command, p) -> {
      String[] parts = split(command, "^GF");
      char dataFormat = parts.length > 0 && !parts[0].isEmpty()
          ? Character.toUpperCase(parts[0].charAt(0)) : 'A';
      int totalBytes = parts.length > 2 ? parseInt(parts[2], 0) : 0;
      int rowBytes = parts.length > 3 ? Math.min(parseInt(parts[3], 0), 9999999) : 0;

      // The payload may itself contain commas (run-length row fill), so rejoin the tail.
      String data = parts.length > 4
          ? String.join(",", Arrays.copyOfRange(parts, 4, parts.length)).trim()
          : "";

      byte[] decoded = switch (dataFormat) {
        case 'B' -> Encodings.toBytes(data);           // raw binary, sent verbatim
        case 'A', 'C' -> HexData.decodeGraphicFieldData(data, rowBytes);
        default -> new byte[0];
      };

      return new GraphicField(p.nextElementPosition, decoded, totalBytes, rowBytes,
          p.getReversePrint(), 1, 1);
    }));

    // ~DG — Download Graphics: stores a named bitmap for later ^XG / ^IL recall
    into.add(CommandParser.of("~DG", (command, p) -> {
      String raw = command.length() > 3 ? command.substring(3) : "";
      String[] parts = raw.split(",", 4);
      String path = parts.length > 0 && !parts[0].isEmpty() ? parts[0] : "R:UNKNOWN";
      int totalBytes = parts.length > 1 ? parseInt(parts[1], 0) : 0;
      int rowBytes = parts.length > 2 ? Math.min(parseInt(parts[2], 1), 9999999) : 1;
      String data = parts.length > 3 ? parts[3] : "";

      // Normalize extension to .GRF (split on first dot)
      int dot = path.indexOf('.');
      path = (dot >= 0 ? path.substring(0, dot) : path) + ".GRF";

      p.storedGraphics.put(path,
          new StoredGraphics(totalBytes, rowBytes, HexData.decodeGraphicFieldData(data, rowBytes)));
      return null;
    }));

    // ^XG — Recall Graphics: emits a stored bitmap at the current field origin
    into.add(CommandParser.of("^XG", (command, p) -> {
      String[] parts = split(command, "^XG");
      StoredGraphics sg = p.storedGraphics.get(graphicsPath(parts));
      if (sg == null) {
        return null;
      }
      return new GraphicField(p.nextElementPosition, sg.data(), sg.totalBytes(),
          sg.rowBytes(), p.getReversePrint(), magnification(parts, 1), magnification(parts, 2));
    }));

    // ^IL — Image Load: emits a stored bitmap at the label origin, ignoring the field origin
    into.add(CommandParser.of("^IL", (command, p) -> {
      String[] parts = split(command, "^IL");
      StoredGraphics sg = p.storedGraphics.get(graphicsPath(parts));
      if (sg == null) {
        return null;
      }
      return new GraphicField(LabelPosition.ZERO, sg.data(), sg.totalBytes(),
          sg.rowBytes(), false, 1, 1);
    }));
  }

  /** Line colour argument: only an explicit "W" turns a shape white. */
  private static LineColor lineColor(String[] parts, int index) {
    return parts.length > index && !parts[index].isEmpty()
        ? LineColor.fromChar(parts[index].charAt(0))
        : LineColor.BLACK;
  }

  private static String graphicsPath(String[] parts) {
    return parts.length > 0 && !parts[0].isEmpty() ? parts[0] : "R:UNKNOWN.GRF";
  }

  /** ^XG magnification is clamped to 0-10; anything else falls back to 1. */
  private static int magnification(String[] parts, int index) {
    if (parts.length <= index) {
      return 1;
    }
    int v = parseInt(parts[index], 1);
    return (v >= 0 && v <= 10) ? v : 1;
  }
}
