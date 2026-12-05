package usecase.exportplan;

/** Signals that a calendar file could not be written. */
public class CalendarExportException extends Exception {
  private static final long serialVersionUID = 1L;

  /**
   * Creates the exception.
   *
   * @param message a short explanation for the student
   */
  public CalendarExportException(String message) {
    super(message);
  }
}
