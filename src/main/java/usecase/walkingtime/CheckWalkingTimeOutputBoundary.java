package usecase.walkingtime;

/** Receives the result of the walking-time use case. */
public interface CheckWalkingTimeOutputBoundary {
  /**
   * Presents every walk between consecutive classes in the checked session.
   *
   * @param response the walks, the session, and the rule used for available time
   */
  void present(CheckWalkingTimeResponse response);

  /**
   * Presents a failure to read the catalogue. No walk should be shown as confirmed.
   *
   * @param message a short explanation of what failed
   */
  void presentFailure(String message);
}
