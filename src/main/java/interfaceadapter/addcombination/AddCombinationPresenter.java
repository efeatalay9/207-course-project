package interfaceadapter.addcombination;

import interfaceadapter.findfit.FindFittingCoursesViewModel;
import interfaceadapter.viewtimetable.TimetableViewModel;
import usecase.addcombination.AddCombinationOutputBoundary;
import usecase.addcombination.AddCombinationResponse;

/** Displays the same action outcome beside the recommendation and below the updated timetable. */
public final class AddCombinationPresenter implements AddCombinationOutputBoundary {
  private final FindFittingCoursesViewModel fit;
  private final TimetableViewModel timetable;

  /** Connects display-only models; neither model owns scheduling rules. */
  public AddCombinationPresenter(FindFittingCoursesViewModel fit, TimetableViewModel timetable) {
    this.fit = java.util.Objects.requireNonNull(fit);
    this.timetable = java.util.Objects.requireNonNull(timetable);
  }

  @Override
  public void present(AddCombinationResponse response) {
    String message =
        switch (response.outcome()) {
          case ADDED -> "Added " + response.addedCount() + " section(s) from this combination.";
          case ALREADY_SELECTED -> "This combination is already on your timetable.";
          case INVALID_COMBINATION -> "Choose a complete valid combination. Nothing was added.";
          case NO_LONGER_FITS ->
              "This combination no longer fits. Nothing was added; check the updated options.";
          case CATALOGUE_UNAVAILABLE ->
              "Could not verify the combination. Nothing was added; try again.";
        };
    fit.setActionMessage(message);
    timetable.setStatus(message);
  }
}
