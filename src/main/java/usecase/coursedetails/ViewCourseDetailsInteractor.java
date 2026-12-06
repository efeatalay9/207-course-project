package usecase.coursedetails;

import domain.CourseOffering;
import usecase.common.CatalogAccessException;
import usecase.searchcourses.OfferingResult;
import usecase.viewtimetable.OfferingLookup;

/** Reads details from the same offering that the student selected in search. */
public final class ViewCourseDetailsInteractor implements ViewCourseDetailsInputBoundary {
  private final OfferingLookup offerings;
  private final ViewCourseDetailsOutputBoundary output;

  /** Connects the catalogue lookup and the detail presenter. */
  public ViewCourseDetailsInteractor(
      OfferingLookup offerings, ViewCourseDetailsOutputBoundary output) {
    this.offerings = offerings;
    this.output = output;
  }

  @Override
  public void execute(String offeringId) {
    try {
      CourseOffering offering =
          offeringId == null ? null : offerings.findById(offeringId).orElse(null);
      if (offering == null) {
        output.unavailable("Choose a course from the search results.");
      } else {
        output.present(OfferingResult.from(offering), offering.details(), offering.requirements());
      }
    } catch (CatalogAccessException ex) {
      output.unavailable("Course details could not be loaded. Search for the course again.");
    }
  }
}
