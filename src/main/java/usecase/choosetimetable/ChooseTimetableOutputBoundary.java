package usecase.choosetimetable;

/** Receives the result of applying a generated timetable. */
public interface ChooseTimetableOutputBoundary {
  /** Reports whether the choice was applied or why it could not be used. */
  void present(Outcome outcome);

  /** The possible results of applying the selected option. */
  enum Outcome {
    NO_SELECTION,
    STALE_PREVIEW,
    APPLIED
  }
}
