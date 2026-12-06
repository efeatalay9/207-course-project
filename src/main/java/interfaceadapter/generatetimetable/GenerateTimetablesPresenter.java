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
    String message = searchMessage();
    if (!result.unverifiedCourses().isEmpty()) {
      message +=
          " Check the published component requirements for "
              + String.join(", ", result.unverifiedCourses())
              + ". These choices use the component types you selected.";
    }
    return message
        + (result.options().isEmpty()
            ? ""
            : "\nShowing "
                + result.options().size()
                + ". Options with known schedules come first, then fewer overlaps, fewer"
                + " uncertainties and fewer 20–75 minute breaks. Check enrolment notes and current"
                + " availability before registering.");
  }

  private String searchMessage() {
    var outcome = result.outcome();
    return switch (outcome.status()) {
      case COMPLETE ->
          result.options().isEmpty()
              ? "No complete combination satisfies the selected components"
                  + " and published section links."
              : "Compared all " + result.combinations() + " complete combinations.";
      case STOPPED ->
          result.options().isEmpty()
              ? "Search stopped before finding a complete option. A timetable may still exist."
              : "Search stopped early. Showing the best complete options found so far.";
      case EMPTY_BASKET -> "Add at least one course to the basket.";
      case BASKET_OFFERING_MISSING -> "A basket offering is missing. Search for it again.";
      case DUPLICATE_COURSE -> "Choose one offering per course.";
      case OFFERING_CANCELLED -> outcome.courseCode() + " is cancelled.";
      case NO_COMMON_SESSION -> "Choose offerings with a published session in common.";
      case INVALID_COMPONENT_TYPES ->
          "Select the required component types for " + outcome.courseCode() + ".";
      case NO_USABLE_SECTION ->
          outcome.courseCode()
              + " has no usable "
              + outcome.teachingMethod()
              + " choice with these component types."
              + " Check its section links and cancellation status.";
      case FIXED_SECTION_MISSING ->
          "An existing timetable section is missing from the catalogue: "
              + outcome.sectionName()
              + ".";
      case FIXED_SECTION_CANCELLED ->
          outcome.courseCode()
              + " "
              + outcome.sectionName()
              + " on your timetable is cancelled. Remove or replace it before generating.";
      case CATALOGUE_UNAVAILABLE ->
          "The catalogue could not be read. Search for the courses again.";
    };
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
