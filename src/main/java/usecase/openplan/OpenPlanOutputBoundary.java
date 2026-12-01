package usecase.openplan;

/** Receives the outcome of an open request. Every failure leaves the active timetable intact. */
public interface OpenPlanOutputBoundary {
  /**
   * Called when the saved plan replaced the active timetable.
   *
   * @param response the opened plan's details
   */
  void presentOpened(OpenPlanResponse response);

  /** Called when no location was given. */
  void presentNoLocation();

  /**
   * Called when the plan was written by a newer or unknown version of the app.
   *
   * @param location the requested location
   * @param version the version found in the plan
   */
  void presentUnsupportedVersion(String location, int version);

  /**
   * Called when the plan is missing, unreadable, or broken.
   *
   * @param location the requested location
   * @param reason a short explanation for the student
   */
  void presentOpenFailed(String location, String reason);
}
