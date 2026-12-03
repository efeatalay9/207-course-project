package usecase.addcombination;

import domain.SelectedSection;
import java.util.List;

/** The exact complete choice selected by the student, rather than a new search for any fit. */
public record AddCombinationRequest(List<SelectedSection> sections) {
  /** Captures the requested choice before validation. */
  public AddCombinationRequest {
    sections = List.copyOf(sections);
  }
}
