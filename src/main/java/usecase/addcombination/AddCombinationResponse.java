package usecase.addcombination;

/** Outcome of an all-or-nothing addition, formatted by an outer presenter. */
public record AddCombinationResponse(Outcome outcome, int addedCount) {
  /** Expected validation and application outcomes. */
  public enum Outcome {
    ADDED,
    ALREADY_SELECTED,
    INVALID_COMBINATION,
    NO_LONGER_FITS,
    CATALOGUE_UNAVAILABLE
  }
}
