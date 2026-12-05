package usecase.walkingtime;

/** Defines the action of checking the walks between consecutive classes. */
public interface CheckWalkingTimeInputBoundary {
  /**
   * Finds consecutive classes, estimates each walk, and sends the result to the output boundary.
   *
   * @param request which academic session to check
   */
  void execute(CheckWalkingTimeRequest request);
}
