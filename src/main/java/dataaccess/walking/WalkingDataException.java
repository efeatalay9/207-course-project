package dataaccess.walking;

/** Signals that the saved walking estimates could not be read. */
public class WalkingDataException extends RuntimeException {
  /**
   * Creates the exception.
   *
   * @param message what was wrong with the walking data
   * @param cause the underlying error, or null
   */
  public WalkingDataException(String message, Throwable cause) {
    super(message, cause);
  }
}
