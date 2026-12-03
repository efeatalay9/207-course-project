package interfaceadapter.addcombination;

import domain.SelectedSection;
import interfaceadapter.findfit.FindFittingCoursesViewModel.Suggestion;
import java.util.List;
import usecase.addcombination.AddCombinationInputBoundary;
import usecase.addcombination.AddCombinationRequest;

/** Translates the chosen display option into stable selection identities. */
public final class AddCombinationController {
  private final AddCombinationInputBoundary input;

  /** Connects the replaceable complete-choice add operation. */
  public AddCombinationController(AddCombinationInputBoundary input) {
    this.input = java.util.Objects.requireNonNull(input);
  }

  /** Adds only the choice explicitly selected by the student. */
  public void add(List<Suggestion> choice) {
    input.execute(
        new AddCombinationRequest(
            choice.stream()
                .map(section -> new SelectedSection(section.offeringId(), section.sectionName()))
                .toList()));
  }
}
