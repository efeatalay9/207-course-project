package usecase.coursedetails;

import domain.ComponentRequirements;
import domain.CourseDetails;
import usecase.searchcourses.OfferingResult;

/** Receives published course details or an explanation when they cannot be retrieved. */
public interface ViewCourseDetailsOutputBoundary {
  /** Presents the section schedule alongside supplementary course information. */
  void present(OfferingResult offering, CourseDetails details, ComponentRequirements requirements);

  /** Replaces any previous selection with an error message. */
  void unavailable(String message);
}
