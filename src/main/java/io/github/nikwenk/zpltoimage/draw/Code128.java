package io.github.nikwenk.zpltoimage.draw;

/**
 * Code 128 encoder with ZPL semantics.
 *
 * <p>A generic encoder is not enough here: ^BC mode N lets the label author drive subset
 * selection through {@code >} invocation codes, and in subsets A and C the payload is read
 * as digit pairs rather than characters. Both change the encoded symbol and the
 * human-readable line, so the two are produced together.
 */
final class Code128 {

  static final int CODE_C = 99, CODE_B = 100, CODE_A = 101;
  static final int FNC_1 = 102, FNC_2 = 97, FNC_3 = 96, FNC_4_A = 101, FNC_4_B = 100;
  static final int START_A = 103, START_B = 104, START_C = 105, STOP = 106;
  static final int DEL_B = 95, CIRCUMFLEX = 62, GREATER_THAN = 30, TILDE_B = 94;

  /** Placeholders for control characters that cannot appear literally in the payload. */
  static final char ESCAPE_FNC_1 = 'ñ', ESCAPE_FNC_2 = 'ò',
      ESCAPE_FNC_3 = 'ó', ESCAPE_FNC_4 = 'ô';

  /** Bar/space run lengths per symbol; index 106 (stop) carries a seventh element. */
  private static final int[][] CODE_PATTERNS = {
      { 2, 1, 2, 2, 2, 2 }, { 2, 2, 2, 1, 2, 2 }, { 2, 2, 2, 2, 2, 1 }, { 1, 2, 1, 2, 2, 3 }, { 1, 2, 1, 3, 2, 2 },
      { 1, 3, 1, 2, 2, 2 }, { 1, 2, 2, 2, 1, 3 }, { 1, 2, 2, 3, 1, 2 }, { 1, 3, 2, 2, 1, 2 }, { 2, 2, 1, 2, 1, 3 },
      { 2, 2, 1, 3, 1, 2 }, { 2, 3, 1, 2, 1, 2 }, { 1, 1, 2, 2, 3, 2 }, { 1, 2, 2, 1, 3, 2 }, { 1, 2, 2, 2, 3, 1 },
      { 1, 1, 3, 2, 2, 2 }, { 1, 2, 3, 1, 2, 2 }, { 1, 2, 3, 2, 2, 1 }, { 2, 2, 3, 2, 1, 1 }, { 2, 2, 1, 1, 3, 2 },
      { 2, 2, 1, 2, 3, 1 }, { 2, 1, 3, 2, 1, 2 }, { 2, 2, 3, 1, 1, 2 }, { 3, 1, 2, 1, 3, 1 }, { 3, 1, 1, 2, 2, 2 },
      { 3, 2, 1, 1, 2, 2 }, { 3, 2, 1, 2, 2, 1 }, { 3, 1, 2, 2, 1, 2 }, { 3, 2, 2, 1, 1, 2 }, { 3, 2, 2, 2, 1, 1 },
      { 2, 1, 2, 1, 2, 3 }, { 2, 1, 2, 3, 2, 1 }, { 2, 3, 2, 1, 2, 1 }, { 1, 1, 1, 3, 2, 3 }, { 1, 3, 1, 1, 2, 3 },
      { 1, 3, 1, 3, 2, 1 }, { 1, 1, 2, 3, 1, 3 }, { 1, 3, 2, 1, 1, 3 }, { 1, 3, 2, 3, 1, 1 }, { 2, 1, 1, 3, 1, 3 },
      { 2, 3, 1, 1, 1, 3 }, { 2, 3, 1, 3, 1, 1 }, { 1, 1, 2, 1, 3, 3 }, { 1, 1, 2, 3, 3, 1 }, { 1, 3, 2, 1, 3, 1 },
      { 1, 1, 3, 1, 2, 3 }, { 1, 1, 3, 3, 2, 1 }, { 1, 3, 3, 1, 2, 1 }, { 3, 1, 3, 1, 2, 1 }, { 2, 1, 1, 3, 3, 1 },
      { 2, 3, 1, 1, 3, 1 }, { 2, 1, 3, 1, 1, 3 }, { 2, 1, 3, 3, 1, 1 }, { 2, 1, 3, 1, 3, 1 }, { 3, 1, 1, 1, 2, 3 },
      { 3, 1, 1, 3, 2, 1 }, { 3, 3, 1, 1, 2, 1 }, { 3, 1, 2, 1, 1, 3 }, { 3, 1, 2, 3, 1, 1 }, { 3, 3, 2, 1, 1, 1 },
      { 3, 1, 4, 1, 1, 1 }, { 2, 2, 1, 4, 1, 1 }, { 4, 3, 1, 1, 1, 1 }, { 1, 1, 1, 2, 2, 4 }, { 1, 1, 1, 4, 2, 2 },
      { 1, 2, 1, 1, 2, 4 }, { 1, 2, 1, 4, 2, 1 }, { 1, 4, 1, 1, 2, 2 }, { 1, 4, 1, 2, 2, 1 }, { 1, 1, 2, 2, 1, 4 },
      { 1, 1, 2, 4, 1, 2 }, { 1, 2, 2, 1, 1, 4 }, { 1, 2, 2, 4, 1, 1 }, { 1, 4, 2, 1, 1, 2 }, { 1, 4, 2, 2, 1, 1 },
      { 2, 4, 1, 2, 1, 1 }, { 2, 2, 1, 1, 1, 4 }, { 4, 1, 3, 1, 1, 1 }, { 2, 4, 1, 1, 1, 2 }, { 1, 3, 4, 1, 1, 1 },
      { 1, 1, 1, 2, 4, 2 }, { 1, 2, 1, 1, 4, 2 }, { 1, 2, 1, 2, 4, 1 }, { 1, 1, 4, 2, 1, 2 }, { 1, 2, 4, 1, 1, 2 },
      { 1, 2, 4, 2, 1, 1 }, { 4, 1, 1, 2, 1, 2 }, { 4, 2, 1, 1, 1, 2 }, { 4, 2, 1, 2, 1, 1 }, { 2, 1, 2, 1, 4, 1 },
      { 2, 1, 4, 1, 2, 1 }, { 4, 1, 2, 1, 2, 1 }, { 1, 1, 1, 1, 4, 3 }, { 1, 1, 1, 3, 4, 1 }, { 1, 3, 1, 1, 4, 1 },
      { 1, 1, 4, 1, 1, 3 }, { 1, 1, 4, 3, 1, 1 }, { 4, 1, 1, 1, 1, 3 }, { 4, 1, 1, 3, 1, 1 }, { 1, 1, 3, 1, 4, 1 },
      { 1, 1, 4, 1, 3, 1 }, { 3, 1, 1, 1, 4, 1 }, { 4, 1, 1, 1, 3, 1 }, { 2, 1, 1, 4, 1, 2 }, { 2, 1, 1, 2, 1, 4 },
      { 2, 1, 1, 2, 3, 2 }, { 2, 3, 3, 1, 1, 1, 2 }
  };

  /** Encoded bar pattern plus the human-readable line the printer would show. */
  record Result(boolean[] bars, String text) {
  }

  private Code128() {
  }

  /**
   * ^BC mode N: the payload steers subset selection itself via {@code >} invocation codes.
   * Without any, encoding starts in subset B.
   */
  static Result encodeNoMode(String content) {
    StringBuilder humanReadable = new StringBuilder();
    java.util.List<Integer> patterns = new java.util.ArrayList<>();

    int currSet = CODE_B;
    patterns.add(START_B);

    for (int i = 1; i < content.length(); i++) {
      if (content.charAt(i - 1) != '>') {
        if (currSet == CODE_A || currSet == CODE_C) {
          // Subsets A and C consume digit pairs. A non-digit in the second
          // position invalidates the whole pair.
          int digit1 = content.charAt(i) - '0';
          if (digit1 < 0 || digit1 >= 10) {
            i++;
            continue;
          }

          int digit0 = content.charAt(i - 1) - '0';
          if (digit0 < 0 || digit0 >= 10) {
            digit0 = 0;
          }

          int patternIdx = digit0 * 10 + digit1;
          patterns.add(patternIdx);

          if (currSet == CODE_C) {
            humanReadable.append(String.format("%02d", patternIdx));
          } else if (patternIdx < 64) {
            humanReadable.append((char) (patternIdx + ' '));
          } else if (patternIdx < 96) {
            humanReadable.append((char) (patternIdx - 64));
          }

          i++;
          continue;
        }

        // Subset B encodes one character at a time.
        patterns.add(content.charAt(i - 1) - ' ');
        humanReadable.append(content.charAt(i - 1));

        if (i == content.length() - 1) {
          patterns.add(content.charAt(i) - ' ');
          humanReadable.append(content.charAt(i));
        }
        continue;
      }

      switch (content.charAt(i)) {
        // Escaped literals
        case '<' -> {
          if (currSet != CODE_C) {
            patterns.add(CIRCUMFLEX);
            humanReadable.append((char) (CIRCUMFLEX + ' '));
          }
        }
        case '0' -> {
          if (currSet != CODE_C) {
            patterns.add(GREATER_THAN);
            humanReadable.append((char) (GREATER_THAN + ' '));
          }
        }
        case '=' -> {
          if (currSet != CODE_C) {
            patterns.add(TILDE_B);
            if (currSet == CODE_B) {
              humanReadable.append((char) (TILDE_B + ' '));
            }
          }
        }
        case '1' -> {
          if (currSet != CODE_C) {
            patterns.add(DEL_B);
          }
        }
        // Special functions
        case '8' -> patterns.add(FNC_1);
        case '2' -> {
          if (currSet != CODE_C) {
            patterns.add(FNC_3);
          }
        }
        case '3' -> {
          if (currSet != CODE_C) {
            patterns.add(FNC_2);
          }
        }
        // Start characters, only valid as the very first invocation
        case '9' -> {
          if (i == 1) {
            currSet = CODE_A;
            patterns.set(0, START_A);
          }
        }
        case ':' -> {
          if (i == 1) {
            currSet = CODE_B;
            patterns.set(0, START_B);
          }
        }
        case ';' -> {
          if (i == 1) {
            currSet = CODE_C;
            patterns.set(0, START_C);
          }
        }
        // Subset switches
        case '7' -> {
          if (currSet == CODE_A) {
            patterns.add(FNC_4_A);
          } else {
            currSet = CODE_A;
            patterns.add(currSet);
          }
        }
        case '6' -> {
          if (currSet == CODE_B) {
            patterns.add(FNC_4_B);
          } else {
            currSet = CODE_B;
            patterns.add(currSet);
          }
        }
        case '5' -> {
          if (currSet != CODE_C) {
            patterns.add(currSet);
          }
        }
        default -> {
        }
      }

      i++;
    }

    boolean[] bars = toBars(patterns);
    return bars == null ? null : new Result(bars, humanReadable.toString());
  }

  /** ^BC modes A, D and U: subsets are chosen automatically to minimise symbol length. */
  static boolean[] encodeAuto(String content) {
    int length = content.length();
    if (length < 1 || length > 80) {
      return null;
    }

    for (int i = 0; i < length; i++) {
      char c = content.charAt(i);
      boolean special = c == ESCAPE_FNC_1 || c == ESCAPE_FNC_2
          || c == ESCAPE_FNC_3 || c == ESCAPE_FNC_4;
      if (!special && c > 127) {
        return null;
      }
    }

    java.util.List<Integer> patterns = new java.util.ArrayList<>();
    int codeSet = 0;
    int position = 0;

    while (position < length) {
      int newCodeSet = chooseCode(content, position, codeSet);
      int patternIndex;

      if (newCodeSet == codeSet) {
        char c = content.charAt(position);
        if (c == ESCAPE_FNC_1) {
          patternIndex = FNC_1;
        } else if (c == ESCAPE_FNC_2) {
          patternIndex = FNC_2;
        } else if (c == ESCAPE_FNC_3) {
          patternIndex = FNC_3;
        } else if (c == ESCAPE_FNC_4) {
          patternIndex = (codeSet == CODE_A) ? FNC_4_A : FNC_4_B;
        } else {
          switch (codeSet) {
            case CODE_A -> {
              patternIndex = c - ' ';
              // Control characters sit past the underscore in the pattern table.
              if (patternIndex < 0) {
                patternIndex += '`';
              }
            }
            case CODE_B -> patternIndex = c - ' ';
            default -> {
              if (position + 1 == length) {
                return null; // subset C needs pairs
              }
              patternIndex = (c - '0') * 10 + (content.charAt(position + 1) - '0');
              position++;
            }
          }
        }
        position++;
      } else {
        if (codeSet == 0) {
          patternIndex = switch (newCodeSet) {
            case CODE_A -> START_A;
            case CODE_B -> START_B;
            default -> START_C;
          };
        } else {
          patternIndex = newCodeSet;
        }
        codeSet = newCodeSet;
      }

      patterns.add(patternIndex);
    }

    return toBars(patterns);
  }

  // ------------------------------------------------------------------

  private static final int UNCODABLE = 0, ONE_DIGIT = 1, TWO_DIGITS = 2, IS_FNC_1 = 3;

  private static int findCType(String value, int start) {
    int last = value.length();
    if (start >= last) {
      return UNCODABLE;
    }

    char c = value.charAt(start);
    if (c == ESCAPE_FNC_1) {
      return IS_FNC_1;
    }
    if (c < '0' || c > '9') {
      return UNCODABLE;
    }
    if (start + 1 >= last) {
      return ONE_DIGIT;
    }

    c = value.charAt(start + 1);
    return (c < '0' || c > '9') ? ONE_DIGIT : TWO_DIGITS;
  }

  private static int chooseCode(String value, int start, int oldCode) {
    int lookahead = findCType(value, start);

    if (lookahead == ONE_DIGIT) {
      return oldCode == CODE_A ? CODE_A : CODE_B;
    }

    if (lookahead == UNCODABLE) {
      if (start < value.length()) {
        char c = value.charAt(start);
        if (c < ' ' || (oldCode == CODE_A
            && (c < '`' || (c >= ESCAPE_FNC_1 && c <= ESCAPE_FNC_4)))) {
          return CODE_A;
        }
      }
      return CODE_B;
    }

    if (oldCode == CODE_A && lookahead == IS_FNC_1) {
      return CODE_A;
    }
    if (oldCode == CODE_C) {
      return CODE_C;
    }

    if (oldCode == CODE_B) {
      if (lookahead == IS_FNC_1) {
        return CODE_B;
      }

      // Two digits seen; only switch to C if enough digits follow to pay for it.
      lookahead = findCType(value, start + 2);
      if (lookahead == UNCODABLE || lookahead == ONE_DIGIT) {
        return CODE_B;
      }
      if (lookahead == IS_FNC_1) {
        return findCType(value, start + 3) == TWO_DIGITS ? CODE_C : CODE_B;
      }

      int index = start + 4;
      while (findCType(value, index) == TWO_DIGITS) {
        index += 2;
      }
      // An odd digit run is better switched on the next round.
      return findCType(value, index) == ONE_DIGIT ? CODE_B : CODE_C;
    }

    // Choosing the initial code set
    if (lookahead == IS_FNC_1) {
      lookahead = findCType(value, start + 1);
    }
    return lookahead == TWO_DIGITS ? CODE_C : CODE_B;
  }

  /** Expands symbol indices into a bar pattern, appending the checksum and stop code. */
  private static boolean[] toBars(java.util.List<Integer> patterns) {
    if (patterns.isEmpty()) {
      return null;
    }

    java.util.List<Boolean> result = new java.util.ArrayList<>();
    int checkSum = patterns.getFirst();

    for (int i = 0; i < patterns.size(); i++) {
      int idx = patterns.get(i);
      if (idx < 0 || idx >= CODE_PATTERNS.length) {
        return null;
      }
      appendPattern(result, CODE_PATTERNS[idx]);
      checkSum += idx * i;
    }

    appendPattern(result, CODE_PATTERNS[checkSum % 103]);
    appendPattern(result, CODE_PATTERNS[STOP]);

    boolean[] bars = new boolean[result.size()];
    for (int i = 0; i < bars.length; i++) {
      bars[i] = result.get(i);
    }
    return bars;
  }

  private static void appendPattern(java.util.List<Boolean> target, int[] pattern) {
    boolean bar = true;
    for (int len : pattern) {
      for (int j = 0; j < len; j++) {
        target.add(bar);
      }
      bar = !bar;
    }
  }
}
