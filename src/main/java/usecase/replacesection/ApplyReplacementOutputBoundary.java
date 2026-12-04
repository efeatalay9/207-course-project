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
   * Called after the last swap was reversed. Other changes made since the swap are kept.
   *
   * @param restoredSection the original section that is back in the timetable
   * @param removedSection the replacement that was taken out
   */
  void presentUndone(String restoredSection, String removedSection);

  /**
   * Called when the last swap can no longer be reversed safely. The timetable is unchanged.
   *
   * @param reason a short explanation for the student
   */
  void presentUndoUnavailable(String reason);

  /** Called when there is no replacement to undo. */
  void presentNothingToUndo();
}
