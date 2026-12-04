package usecase.findfit;

import domain.SelectedSection;
import java.util.List;
import java.util.Objects;

/** A scheduling conclusion with stable identities and typed explanations, independent of the UI. */
public record CourseFitResult(
    Outcome outcome,
    List<List<SelectedSection>> combinations,
    List<Diagnostic> diagnostics,
    boolean searchComplete) {
  /** Copies nested results; only verified fits carry complete suggested combinations. */
  public CourseFitResult {
    Objects.requireNonNull(outcome, "outcome");
    combinations = combinations.stream().map(List::copyOf).toList();
    diagnostics = List.copyOf(diagnostics);
    if ((outcome != Outcome.FITS && !combinations.isEmpty())
        || combinations.stream().anyMatch(List::isEmpty)) {
      throw new IllegalArgumentException("Only verified fits may suggest nonempty combinations.");
    }
  }

  /** Supports producers that return one suggestion rather than alternatives. */
  public CourseFitResult(
      Outcome outcome, List<SelectedSection> suggestion, List<Diagnostic> diagnostics) {
    this(outcome, suggestion.isEmpty() ? List.of() : List.of(suggestion), diagnostics, true);
  }

  /** Returns the first suggestion for consumers that only need one verified choice. */
  public List<SelectedSection> suggestion() {
    return combinations.isEmpty() ? List.of() : combinations.get(0);
  }

  /** Whether a complete compatible choice was established. */
  public enum Outcome {
    FITS,
    NO_FIT,
    NEEDS_REVIEW
  }

  /** Evidence that explains a result without embedding presentation rules in scheduling logic. */
  public record Diagnostic(Reason reason, String section, String otherCourse, String otherSection) {
    /** Creates a diagnostic without a related section. */
    public Diagnostic(Reason reason, String section) {
      this(reason, section, "", "");
    }
  }

  /** Reasons are formatted by the presenter and may be reused by other visualizers. */
  public enum Reason {
    REQUIREMENTS_UNKNOWN,
    MISSING_COMPONENT,
    LINK_UNKNOWN,
    INCOMPATIBLE_LINK,
    FIXED_SELECTION,
    CANCELLED,
    TIMES_UNKNOWN,
    POSSIBLE_OVERLAP,
    OVERLAP,
    SEARCH_LIMIT
  }
}
