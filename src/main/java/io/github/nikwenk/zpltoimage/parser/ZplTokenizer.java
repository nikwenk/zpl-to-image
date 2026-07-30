package io.github.nikwenk.zpltoimage.parser;

import java.util.ArrayList;
import java.util.List;


/** Splits a ZPL string into individual command tokens. */
public final class ZplTokenizer {

  private ZplTokenizer() {
  }

  public static List<String> tokenize(String zpl) {
    // Strip whitespace that ZPL ignores between commands
    String data = zpl.replace("\n", "").replace("\r", "").replace("\t", "");

    char caret = '^';
    char tilde = '~';

    StringBuilder buf = new StringBuilder();
    List<String> results = new ArrayList<>();

    for (int i = 0; i < data.length(); i++) {
      char c = data.charAt(i);
      String command = buf.toString();

      boolean isCt = false, isCc = false;
      // Only an actual command may redefine a prefix. Without the leading-prefix check, a
      // preamble that merely reads like "?CC?" would redefine the caret, after which nothing
      // splits the stream any more and the whole label parses as one unknown token.
      if (buf.length() == 4 && (command.charAt(0) == caret || command.charAt(0) == tilde)) {
        String up = command.toUpperCase();
        isCt = up.indexOf("CT") == 1;
        isCc = up.indexOf("CC") == 1;
      }

      if (c == caret || c == tilde || isCt || isCc) {
        buf.setLength(0);
        command = normalizeCommand(command, tilde, caret);

        if (isCt) {
          if (command.length() > 3) {
            tilde = command.charAt(3);
          }
        } else if (isCc) {
          if (command.length() > 3) {
            caret = command.charAt(3);
          }
        } else {
          results.add(command);
        }
      }

      buf.append(c);
    }

    String last = buf.toString();
    if (!last.isEmpty()) {
      results.add(normalizeCommand(last, tilde, caret));
    }

    return results;
  }

  private static String normalizeCommand(String command, char tilde, char caret) {
    if (command.isEmpty()) {
      return command;
    }
    char first = command.charAt(0);
    if (caret != '^' && first == caret) {
      command = "^" + command.substring(1);
    }
    if (tilde != '~' && first == tilde) {
      command = "~" + command.substring(1);
    }
    // trim leading spaces
    int start = 0;
    while (start < command.length() && command.charAt(start) == ' ') {
      start++;
    }
    return start == 0 ? command : command.substring(start);
  }
}
