package usecase.replacesection;

/** Defines swapping a full section for a replacement, and undoing the last swap. */
public interface ApplyReplacementInputBoundary {
  /**
   * Replaces one selected section with another section of the same offering.
   *
   * @param request the section to drop and the one to add
   */
  void execute(ApplyReplacementRequest request);

  /** Restores the timetable exactly as it was before the last replacement. */
  void undo();
}
