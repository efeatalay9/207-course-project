package interfaceadapter.coursedetails;

import domain.ComponentRequirements;
import domain.CourseDetails;
import domain.StatusFlag;
import interfaceadapter.searchcourses.SearchCoursesPresenter;
import java.util.List;
import usecase.coursedetails.PublishedText;
import usecase.coursedetails.ViewCourseDetailsOutputBoundary;
import usecase.searchcourses.OfferingResult;

/** Builds plain selectable text and component choices for a single offering. */
public final class ViewCourseDetailsPresenter implements ViewCourseDetailsOutputBoundary {
  private Page page;

  /** Read-only fields used by the details dialog and by the basket's component selector. */
  public record Page(
      String id,
      String title,
      String text,
      List<String> sessions,
      List<String> methods,
      List<String> required,
      boolean verified,
      boolean cancelled) {}

  /** Returns the latest detail or error page. */
  public Page page() {
    return page;
  }

  @Override
  public void unavailable(String message) {
    page = new Page("", "Course details", message, List.of(), List.of(), List.of(), false, false);
  }

  @Override
  public void present(
      OfferingResult offering, CourseDetails details, ComponentRequirements requirements) {
    String title =
        offering.title().isBlank() ? offering.code() : offering.code() + " — " + offering.title();
    StringBuilder text =
        new StringBuilder(title)
            .append("\nCampus: ")
            .append(offering.campus().isBlank() ? "Not published" : offering.campus())
            .append("\nSession: ")
            .append(
                offering.sessions().isEmpty()
                    ? "Not published"
                    : String.join(
                        ", ",
                        offering.sessions().stream().map(SearchCoursesPresenter::session).toList()))
            .append(offering.termDesignation().isBlank() ? "" : " · " + offering.termDesignation())
            .append('\n');
    if (offering.cancelled() == StatusFlag.YES) {
      text.append("This offering is cancelled.\n");
    }
    appendFields(text, details.course());
    if (details.course().stream().noneMatch(field -> field.label().equals("Prerequisites"))) {
      offering
          .prerequisiteText()
          .map(PublishedText::plain)
          .filter(value -> !value.isBlank())
          .ifPresent(value -> text.append("Prerequisites: ").append(value).append('\n'));
    }
    for (String rawNote : offering.prerequisiteNotes()) {
      String note = PublishedText.plain(rawNote);
      if (!note.isBlank()
          && details.course().stream().noneMatch(field -> field.value().equals(note))) {
        text.append("Course note: ").append(note).append('\n');
      }
    }
    text.append(
        "\n"
            + "Availability is from this catalogue. Enrolment notes and controls still apply."
            + " Confirm registration in ACORN.\n");
    if (offering.sections().isEmpty()) {
      text.append("\nNo section information has been published.");
    }
    for (var section : offering.sections()) {
      SearchCoursesPresenter.appendSection(text, section);
      appendFields(text, details.sections().getOrDefault(section.name(), List.of()));
    }
    List<String> methods =
        offering.sections().stream()
            .map(OfferingResult.SectionResult::teachingMethod)
            .distinct()
            .sorted()
            .toList();
    page =
        new Page(
            offering.id(),
            title,
            text.toString(),
            offering.sessions(),
            methods,
            requirements.requiredMethods(),
            requirements.verified(),
            offering.cancelled() == StatusFlag.YES);
  }

  private static void appendFields(StringBuilder text, List<CourseDetails.Field> fields) {
    for (var field : fields) {
      text.append(field.label()).append(": ").append(field.value()).append('\n');
    }
  }
}
