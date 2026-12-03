package usecase.findfit;

/** Accepts a completed, current fit result for presentation by any UI. */
@FunctionalInterface
public interface FindFittingCoursesOutputBoundary {
  /** Presents a response after the caller verifies that its snapshot is still current. */
  void present(FindFittingCoursesResponse response);
}
