package usecase.addcombination;

/** Presents the outcome of adding a complete choice, without a dependency on Swing. */
@FunctionalInterface
public interface AddCombinationOutputBoundary {
  /** Reports success or why the unchanged timetable could not accept the choice. */
  void present(AddCombinationResponse response);
}
