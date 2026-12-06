package interfaceadapter.openplan;

import domain.SavedSection;
import interfaceadapter.plan.PlanLabels;
import interfaceadapter.viewtimetable.TimetableViewModel;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import usecase.openplan.OpenPlanOutputBoundary;
import usecase.openplan.OpenPlanResponse;

/**
 * Writes the outcome of opening a plan into the timetable's status message.
 *
 * <p>The grid itself is redrawn by the view-timetable use case after the view refreshes.
 */
public final class OpenPlanPresenter implements OpenPlanOutputBoundary {
  private static final DateTimeFormatter SAVED_AT =
      DateTimeFormatter.ofPattern("MMM d, yyyy 'at' h:mm a", Locale.ENGLISH);

  private final TimetableViewModel viewModel;
  private final ZoneId zone;

  /**
   * Creates the presenter.
   *
   * @param viewModel the view model shared with the timetable view
   * @param zone the time zone used to show when the plan was saved
   */
  public OpenPlanPresenter(TimetableViewModel viewModel, ZoneId zone) {
    this.viewModel = Objects.requireNonNull(viewModel, "viewModel");
    this.zone = Objects.requireNonNull(zone, "zone");
  }

  @Override
  public void presentOpened(OpenPlanResponse response) {
    StringBuilder status = new StringBuilder("Opened ")
        .append(PlanLabels.fileName(response.location())).append(" with ")
        .append(PlanLabels.sections(response.sectionCount())).append(", saved ")
        .append(SAVED_AT.format(response.savedAt().atZone(zone))).append('.');
    if (!response.missing().isEmpty()) {
      status.append(" Couldn't find ").append(labels(response.missing()))
          .append(". Your saved selections are still on your timetable.");
    }
    if (!response.unchecked().isEmpty()) {
      status.append(" Could not reach the catalogue to load ")
          .append(labels(response.unchecked()))
          .append(". Search for the course again to see its times.");
    }
    viewModel.setStatus(status.toString());
  }

  private static String labels(List<SavedSection> sections) {
    StringBuilder text = new StringBuilder();
    for (SavedSection section : sections) {
      if (text.length() > 0) {
        text.append("; ");
      }
      text.append(section.label());
    }
    return text.toString();
  }

  @Override
  public void presentNoLocation() {
    viewModel.setStatus("Choose a plan file to open.");
  }

  @Override
  public void presentUnsupportedVersion(String location, int version) {
    viewModel.setStatus(PlanLabels.fileName(location) + " uses plan version " + version
        + ", which this app cannot open. Your current timetable is still open.");
  }

  @Override
  public void presentOpenFailed(String location, String reason) {
    viewModel.setStatus("Could not open " + PlanLabels.fileName(location) + ". " + reason
        + " Your current timetable is still open.");
  }
}
