package usecase.exportplan;

import java.util.List;

/** Receives the outcome of an export request. */
public interface ExportPlanOutputBoundary {
  /**
   * Called when the calendar file was written.
   *
   * @param response the exported file's details
   */
  void presentExported(ExportPlanResponse response);

  /** Called when the timetable is empty, so there is nothing to export. */
  void presentNothingToExport();

  /**
   * Called when the timetable has sections, but none of them has a class time that can go on a
   * calendar. No file is written.
   *
   * @param skipped each section that was left out, with a short reason
   */
  void presentNoClassTimes(List<String> skipped);

  /** Called when no location was given. */
  void presentNoLocation();

  /**
   * Called when the calendar file could not be written.
   *
   * @param location the requested location
   * @param reason a short explanation for the student
   */
  void presentExportFailed(String location, String reason);
}
