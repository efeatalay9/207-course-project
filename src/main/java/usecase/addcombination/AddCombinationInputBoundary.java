package usecase.addcombination;

/** Applies an exact complete choice on the timetable's owning thread. */
@FunctionalInterface
public interface AddCombinationInputBoundary {
  /** Revalidates before performing any change. */
  void execute(AddCombinationRequest request);
}
