package usecase.choosetimetable;

/** Receives the result of applying a generated timetable. */
public interface ChooseTimetableOutputBoundary {
  /** Reports whether the active selections changed and supplies an explanation. */
  void present(boolean applied, String message);
}
