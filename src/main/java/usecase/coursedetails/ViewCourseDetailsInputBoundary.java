package usecase.coursedetails;

/** Opens one exact offering previously returned by the catalogue. */
public interface ViewCourseDetailsInputBoundary {
  /** Reads the offering without changing the student's timetable. */
  void execute(String offeringId);
}
