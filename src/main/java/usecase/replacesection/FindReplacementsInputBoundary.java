package usecase.replacesection;

/** Defines the action of looking for sections that could replace one that filled up. */
public interface FindReplacementsInputBoundary {
  /**
   * Finds replacement options and reports them to the output boundary. The timetable is never
   * changed.
   *
   * @param request the section that filled up
   */
  void execute(FindReplacementsRequest request);
}
