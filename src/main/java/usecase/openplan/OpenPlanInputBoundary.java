package usecase.openplan;

/** Defines the action of opening a saved plan into the active timetable. */
public interface OpenPlanInputBoundary {
  /**
   * Opens the saved plan and reports the outcome to the output boundary.
   *
   * @param request which plan to open
   */
  void execute(OpenPlanRequest request);
}
