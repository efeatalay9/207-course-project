package usecase.exportplan;

import java.util.List;

/**
 * Writes class times to a calendar file.
 *
 * <p>The use case only knows a location chosen by the student. The data access layer picks the
 * file format, so the format can change without touching the interactor.
 */
public interface CalendarWriter {
  /**
   * Writes the events, replacing anything already stored at the location.
   *
   * @param location where to write, for example a file path
   * @param events the class times to write
   * @throws CalendarExportException if the file cannot be written
   */
  void write(String location, List<CalendarEvent> events) throws CalendarExportException;
}
