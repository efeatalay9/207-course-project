package usecase.replacesection;

/** Receives the outcome of applying or undoing a replacement. */
public interface ApplyReplacementOutputBoundary {
  /**
   * Called when the swap was made.
   *
   * @param oldSection the section that was removed
   * @param newSection the section that was added
   */
  void presentReplaced(String oldSection, String newSection);

  /**
   * Called when the request cannot be applied. The timetable is unchanged.
   *
   * @param reason a short explanation for the student
   */
  void presentInvalid(String reason);

  /**
   * Called after the timetable was restored from the backup.
   *
   * @param sectionCount how many sections the restored timetable holds
   */
  void presentUndone(int sectionCount);

  /** Called when there is no replacement to undo. */
  void presentNothingToUndo();
}
