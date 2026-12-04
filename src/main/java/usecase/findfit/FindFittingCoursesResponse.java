package usecase.findfit;

import java.util.List;
import usecase.searchcourses.OfferingResult;

/** Fit results and display facts for one immutable search snapshot. */
public record FindFittingCoursesResponse(List<Entry> entries, boolean emptyTimetable) {
  /** Copies entries before publishing them across the boundary. */
  public FindFittingCoursesResponse {
    entries = List.copyOf(entries);
  }

  /** One offering; unavailable entries have no offering or fit, but retain their original ID. */
  public record Entry(String offeringId, OfferingResult offering, CourseFitResult fit) {}
}
