package io.github.trysac.characterization_tests;

import java.util.Objects;

/** Base exception for the characterization-tests library with a stable machine-readable code. */
public class ChartestException extends IllegalArgumentException {

  private static final long serialVersionUID = 1L;
  private static final int MAX_MESSAGE_LENGTH = 200;

  private final String code;

  /**
   * Creates a new exception with a machine-readable code and message.
   *
   * @param code stable error code
   * @param message descriptive error message (truncated if over 200 chars)
   */
  public ChartestException(String code, String message) {
    super(sanitize(message));
    this.code = Objects.requireNonNull(code, "code");
  }

  /**
   * Creates a new exception with a machine-readable code, message, and cause.
   *
   * @param code stable error code
   * @param message descriptive error message (truncated if over 200 chars)
   * @param cause underlying cause
   */
  public ChartestException(String code, String message, Throwable cause) {
    super(sanitize(message), cause);
    this.code = Objects.requireNonNull(code, "code");
  }

  /**
   * Returns the machine-readable error code.
   *
   * @return the error code
   */
  public String code() {
    return code;
  }

  private static String sanitize(String message) {
    if (message == null) {
      return "error";
    }
    if (message.length() <= MAX_MESSAGE_LENGTH) {
      return message;
    }
    return message.substring(0, MAX_MESSAGE_LENGTH - 3) + "...";
  }
}
