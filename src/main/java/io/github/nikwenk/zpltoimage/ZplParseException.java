package io.github.nikwenk.zpltoimage;

public class ZplParseException extends Exception {
    public ZplParseException(String message) {
        super(message);
    }

    public ZplParseException(String message, Throwable cause) {
        super(message, cause);
    }
}
