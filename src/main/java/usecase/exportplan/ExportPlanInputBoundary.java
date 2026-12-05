package usecase.exportplan;

/** Defines the action of exporting the active timetable to a calendar file. */
public interface ExportPlanInputBoundary {
  /**
   * Exports the active timetable and reports the outcome to the output boundary.
   *
   * @param request where to write the calendar file
   */
  void execute(ExportPlanRequest request);
}
