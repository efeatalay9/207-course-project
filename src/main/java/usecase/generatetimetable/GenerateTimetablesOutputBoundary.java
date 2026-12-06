package usecase.generatetimetable;

/** Receives generated choices, including unsuccessful and bounded searches. */
public interface GenerateTimetablesOutputBoundary {
  /** Publishes an entire search result in one operation. */
  void present(GeneratedTimetables result);
}
