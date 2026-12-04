package usecase.replacesection;

/** Defines swapping a full section for a replacement, and undoing the last swap. */
public interface ApplyReplacementInputBoundary {
  /**
   * Replaces one selected section with another section of the same offering.
   *
   * @param request the section to drop and the one to add
   */
  void execute(ApplyReplacementRequest request);

  /** Reverses the last replacement only, keeping any other changes made since then. */
  void undo();
}
