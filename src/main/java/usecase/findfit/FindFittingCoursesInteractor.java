package usecase.findfit;

import domain.CourseOffering;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import usecase.common.CatalogAccessException;
import usecase.searchcourses.OfferingResult;
import usecase.viewtimetable.OfferingLookup;

/** Coordinates offering lookup and the replaceable checker; it never owns editable plan state. */
public final class FindFittingCoursesInteractor implements FindFittingCoursesInputBoundary {
  private final OfferingLookup offerings;
  private final CourseFitCheck checker;

  /** Connects the catalogue port and scheduling policy. */
  public FindFittingCoursesInteractor(OfferingLookup offerings, CourseFitCheck checker) {
    this.offerings = Objects.requireNonNull(offerings);
    this.checker = Objects.requireNonNull(checker);
  }

  @Override
  public FindFittingCoursesResponse execute(FindFittingCoursesRequest request) {
    List<FindFittingCoursesResponse.Entry> entries = new ArrayList<>();
    for (String id : new LinkedHashSet<>(request.offeringIds())) {
      try {
        CourseOffering offering = offerings.findById(id).orElse(null);
        entries.add(
            offering == null
                ? unavailable(id)
                : new FindFittingCoursesResponse.Entry(
                    id,
                    OfferingResult.from(offering),
                    checker.check(offering, request.selected())));
      } catch (CatalogAccessException exception) {
        entries.add(unavailable(id));
      }
    }
    return new FindFittingCoursesResponse(entries, request.selected().isEmpty());
  }

  private FindFittingCoursesResponse.Entry unavailable(String id) {
    return new FindFittingCoursesResponse.Entry(id, null, null);
  }
}
