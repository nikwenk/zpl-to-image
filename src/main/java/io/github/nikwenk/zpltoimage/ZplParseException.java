package io.github.nikwenk.zpltoimage;

public class ZplParseException extends Exception {
  private static final long serialVersionUID = -5459905065178382841L;

  public ZplParseException(String message) {
    super(message);
  }

  public ZplParseException(String message, Throwable cause) {
    super(message, cause);
  }
}
