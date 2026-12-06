package interfaceadapter.generatetimetable;

import java.util.List;
import usecase.generatetimetable.GenerateTimetablesOutputBoundary;
import usecase.generatetimetable.GeneratedTimetables;
import usecase.generatetimetable.TimetableOption;

/** Presents ordered alternatives, their timetable and the reason for their order. */
public final class GenerateTimetablesPresenter implements GenerateTimetablesOutputBoundary {
  private GeneratedTimetables result;

  @Override
  public void present(GeneratedTimetables result) {
    this.result = result;
  }

  /** Returns the exact immutable search for a later Apply request. */
  public GeneratedTimetables result() {
    return result;
  }

  /** Describes the search scope and the order in plain language. */
  public String summary() {
    return result.message()
        + (result.options().isEmpty()
            ? ""
            : "\nShowing "
                + result.options().size()
                + ". Options with known schedules come first, then fewer overlaps, fewer"
                + " uncertainties and fewer 20–75 minute breaks. Check enrolment notes and current"
                + " availability before registering.");
  }

  /** Lists the counts students compare when choosing an option. */
  public List<String> labels() {
    return result.options().stream()
        .map(
            o ->
                o.conflicts().size()
                    + (o.conflicts().size() == 1 ? " overlap · " : " overlaps · ")
                    + o.shortGaps()
                    + (o.shortGaps() == 1 ? " short break" : " short breaks")
                    + (o.warnings().isEmpty() ? "" : " · needs review"))
        .toList();
  }

  /** Explains the selected result and its position relative to the preceding alternative. */
  public String details(int index) {
    if (index < 0 || index >= result.options().size()) {
      return "";
    }
    var option = result.options().get(index);
    String reason =
        index == 0
            ? "First in the displayed order."
            : difference(result.options().get(index - 1), option);
    return reason
        + "\n\n"
        + String.join("\n", option.sections())
        + "\n\n"
        + (option.conflicts().isEmpty()
            ? "No confirmed overlaps."
            : "Overlapping sections:\n" + String.join("\n", option.conflicts()))
        + "\nShort breaks between classes on the same day: "
        + option.shortGaps()
        + (option.warnings().isEmpty()
            ? ""
            : "\nCheck these details:\n" + String.join("\n", option.warnings()));
  }

  private static String difference(TimetableOption previous, TimetableOption option) {
    if (previous.warnings().isEmpty() && !option.warnings().isEmpty()) {
      return "The preceding option has a known schedule. This one has details to check.";
    }
    if (previous.conflicts().size() != option.conflicts().size()) {
      return "The preceding option has fewer confirmed overlaps.";
    }
    if (previous.warnings().size() != option.warnings().size()) {
      return "The preceding option has fewer unresolved details.";
    }
    if (previous.shortGaps() != option.shortGaps()) {
      return "The preceding option has fewer short breaks between classes.";
    }
    return "Tied with the preceding option on overlaps, uncertainties and short breaks.";
  }
}
