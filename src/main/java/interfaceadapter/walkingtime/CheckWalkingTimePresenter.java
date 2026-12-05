package interfaceadapter.walkingtime;

import interfaceadapter.walkingtime.WalkingTimeViewModel.Level;
import interfaceadapter.walkingtime.WalkingTimeViewModel.Row;
import interfaceadapter.walkingtime.WalkingTimeViewModel.State;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import usecase.walkingtime.CheckWalkingTimeOutputBoundary;
import usecase.walkingtime.CheckWalkingTimeResponse;
import usecase.walkingtime.CheckWalkingTimeResponse.ClassStop;
import usecase.walkingtime.CheckWalkingTimeResponse.Walk;

/** Formats walking-time results into text for the walking-time panel. */
public final class CheckWalkingTimePresenter implements CheckWalkingTimeOutputBoundary {
  private final WalkingTimeViewModel viewModel;

  /**
   * Creates the presenter.
   *
   * @param viewModel the view model the walking-time panel reads
   */
  public CheckWalkingTimePresenter(WalkingTimeViewModel viewModel) {
    this.viewModel = Objects.requireNonNull(viewModel, "viewModel");
  }

  @Override
  public void present(CheckWalkingTimeResponse response) {
    if (response.walks().isEmpty()) {
      viewModel.update(
          State.message("No back-to-back classes on the same day, so there is nothing to walk."));
      return;
    }
    List<Row> rows = new ArrayList<>();
    for (Walk walk : response.walks()) {
      rows.add(row(walk));
    }
    viewModel.update(
        new State(summary(rows), rows, "Available time: " + response.allowanceDescription() + "."));
  }

  @Override
  public void presentFailure(String message) {
    viewModel.update(State.message("Walking times could not be checked: " + message));
  }

  private static String summary(List<Row> rows) {
    long late = rows.stream().filter(row -> row.level() == Level.WARNING).count();
    if (late == 0) {
      return rows.size() == 1 ? "1 walk between classes" : rows.size() + " walks between classes";
    }
    return late == 1 ? "1 walk may make you late" : late + " walks may make you late";
  }

  private static Row row(Walk walk) {
    String day = walk.day().getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
    String title = stop(walk.from(), true) + " to " + stop(walk.to(), false);
    String detail;
    Level level = Level.INFO;
    switch (walk.status()) {
      case OK -> {
        detail = estimate(walk);
        level = Level.OK;
      }
      case TOO_LONG -> {
        detail = estimate(walk) + " - may be late";
        level = Level.WARNING;
      }
      case SAME_BUILDING -> detail = "Same building (" + walk.from().buildingCode() + "), no walk";
      case DIFFERENT_CAMPUS -> detail = "Different campuses - walking estimate does not apply";
      case UNKNOWN_LOCATION -> detail = "Location unknown or online - walk not checked";
      default ->
          detail =
              "No walking estimate for "
                  + walk.from().buildingCode()
                  + " to "
                  + walk.to().buildingCode();
    }
    if (walk.weeksUncertain()) {
      detail += " (not every week)";
    }
    return new Row(day, title, detail, level);
  }

  private static String estimate(Walk walk) {
    return walk.walkMinutes().getAsInt()
        + " min walk, "
        + walk.distanceMeters().getAsInt()
        + " m, "
        + walk.availableMinutes()
        + " min available";
  }

  // The earlier class shows when it ends; the later class shows when it starts.
  private static String stop(ClassStop stop, boolean leaving) {
    String place = stop.location().isBlank() ? "" : " (" + stop.location() + ")";
    return stop.courseCode()
        + " "
        + stop.sectionName()
        + place
        + (leaving ? " ends " + stop.end() : " starts " + stop.start());
  }
}
