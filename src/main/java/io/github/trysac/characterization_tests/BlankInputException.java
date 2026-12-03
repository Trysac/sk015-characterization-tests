package io.github.trysac.characterization_tests;

/** Thrown when a text input is empty or contains only whitespace. */
public final class BlankInputException extends ChartestException {

  private static final long serialVersionUID = 1L;

  /** Creates a new {@code BlankInputException}. */
  public BlankInputException() {
    super("BLANK_INPUT", "input is blank");
  }
}
