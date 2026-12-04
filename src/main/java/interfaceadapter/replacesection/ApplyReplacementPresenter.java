package interfaceadapter.replacesection;

import interfaceadapter.viewtimetable.TimetableViewModel;
import java.util.Objects;
import usecase.replacesection.ApplyReplacementOutputBoundary;

/** Writes the outcome of a replacement or undo into the timetable's status line. */
public final class ApplyReplacementPresenter implements ApplyReplacementOutputBoundary {
  private final TimetableViewModel viewModel;

  /**
   * Creates the presenter.
   *
   * @param viewModel the view model shared with the timetable view
   */
  public ApplyReplacementPresenter(TimetableViewModel viewModel) {
    this.viewModel = Objects.requireNonNull(viewModel, "viewModel");
  }

  @Override
  public void presentReplaced(String oldSection, String newSection) {
    viewModel.setStatus("Replaced " + oldSection + " with " + newSection
        + ". Use Plan → Undo Replace to go back.");
  }

  @Override
  public void presentInvalid(String reason) {
    viewModel.setStatus(reason + " Your timetable is unchanged.");
  }

  @Override
  public void presentUndone(String restoredSection, String removedSection) {
    viewModel.setStatus("Put " + restoredSection + " back in place of " + removedSection
        + ". Your other changes are kept.");
  }

  @Override
  public void presentUndoUnavailable(String reason) {
    viewModel.setStatus("Cannot undo the replacement: " + reason
        + " Your timetable is unchanged.");
  }

  @Override
  public void presentNothingToUndo() {
    viewModel.setStatus("There is no replacement to undo.");
  }
}
