package io.github.nikwenk.zpltoimage.parser;

import io.github.nikwenk.zpltoimage.model.FontOrientation;

/**
 * Reads the comma-separated argument values of a ZPL command.
 *
 * <p>ZPL is lenient about its numbers — fields may be empty, fractional, or garbage, and a
 * printer falls back to a default rather than rejecting the label. These helpers encode
 * that leniency in one place so the individual command parsers stay readable.
 */
final class CommandArgs {

  private CommandArgs() {
  }

  /** Splits "^XX<data>" into parts by comma, starting after the prefix. */
  static String[] split(String command, String prefix) {
    String data = command.length() > prefix.length()
        ? command.substring(prefix.length())
        : "";
    return data.split(",", -1);
  }

  static int parseInt(String s, int def) {
    try {
      return Integer.parseInt(s.trim());
    } catch (Exception e) {
      return def;
    }
  }

  static double parseDouble(String s, double def) {
    try {
      return Double.parseDouble(s.trim());
    } catch (Exception e) {
      return def;
    }
  }

  /**
   * Parses a ZPL dimension field. Label generators routinely emit fractional dots
   * (e.g. "^FO18.64,81.5"), which the printer rounds; a plain integer parse would
   * silently drop the entire field.
   *
   * @return the rounded magnitude, or null if the field is absent or unparsable
   */
  static Integer parseDimension(String s) {
    if (s == null || s.trim().isEmpty()) {
      return null;
    }
    try {
      return (int) Math.abs(Math.round(Double.parseDouble(s.trim())));
    } catch (NumberFormatException e) {
      return null;
    }
  }

  /** Like {@link #parseDimension} but ignores zero and negative values. */
  static int parsePositiveInt(String s, int def) {
    Integer v = parseDimension(s);
    return (v != null && v > 0) ? v : def;
  }

  /** Barcode heights are rounded up, so a fractional value never loses a dot row. */
  static int parseBarcodeHeight(String s, int def) {
    if (s == null || s.trim().isEmpty()) {
      return def;
    }
    try {
      return (int) Math.ceil(Double.parseDouble(s.trim()));
    } catch (NumberFormatException e) {
      return def;
    }
  }

  static boolean parseBool(char c) {
    return c == 'Y' || c == 'y' || c == '1';
  }

  /** Reads a boolean argument, falling back to {@code def} when the field is empty. */
  static boolean parseBool(String[] parts, int index, boolean def) {
    return parts.length > index && !parts[index].isEmpty()
        ? parseBool(parts[index].charAt(0))
        : def;
  }

  /**
   * Reads a command's orientation argument. An omitted one falls back to the ^FW default
   * rather than to N: "^FW affects only the orientation in commands where the rotation
   * parameter has not been specifically set" (ZPL II Programming Guide, p. 208).
   */
  static FontOrientation parseOrientation(String[] parts, FontOrientation fieldWriteDefault) {
    String s = parts.length > 0 ? parts[0] : "";
    return s.isEmpty() ? fieldWriteDefault : FontOrientation.fromChar(s.charAt(0));
  }
}
