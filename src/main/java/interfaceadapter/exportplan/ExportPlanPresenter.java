package interfaceadapter.exportplan;

import interfaceadapter.plan.PlanLabels;
import interfaceadapter.viewtimetable.TimetableViewModel;
import java.util.List;
import java.util.Objects;
import usecase.exportplan.ExportPlanOutputBoundary;
import usecase.exportplan.ExportPlanResponse;

/** Writes the outcome of an export into the timetable's status message. */
public final class ExportPlanPresenter implements ExportPlanOutputBoundary {
  private final TimetableViewModel viewModel;

  /**
   * Creates the presenter.
   *
   * @param viewModel the view model shared with the timetable view
   */
  public ExportPlanPresenter(TimetableViewModel viewModel) {
    this.viewModel = Objects.requireNonNull(viewModel, "viewModel");
  }

  @Override
  public void presentExported(ExportPlanResponse response) {
    int count = response.eventCount();
    String message = "Exported " + count + (count == 1 ? " class time" : " class times")
        + " to " + PlanLabels.fileName(response.location())
        + ". Import it into Google or Apple Calendar.";
    if (!response.skipped().isEmpty()) {
      message += " Left out: " + String.join(", ", response.skipped()) + ".";
    }
    viewModel.setStatus(message);
  }

  @Override
  public void presentNothingToExport() {
    viewModel.setStatus("Add at least one section before exporting to a calendar.");
  }

  @Override
  public void presentNoClassTimes(List<String> skipped) {
    viewModel.setStatus("Nothing to export. None of your sections has class times with known "
        + "term dates: " + String.join(", ", skipped) + ".");
  }

  @Override
  public void presentNoLocation() {
    viewModel.setStatus("Choose a file name before exporting.");
  }

  @Override
  public void presentExportFailed(String location, String reason) {
    viewModel.setStatus("Could not export to " + PlanLabels.fileName(location) + ". " + reason);
  }
}
