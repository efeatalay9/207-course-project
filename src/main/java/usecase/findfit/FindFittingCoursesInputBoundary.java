package usecase.findfit;

/** Computes an immutable response; returning it allows the outer layer to discard stale work. */
@FunctionalInterface
public interface FindFittingCoursesInputBoundary {
  /** Checks the requested offerings without changing the timetable. */
  FindFittingCoursesResponse execute(FindFittingCoursesRequest request);
}
