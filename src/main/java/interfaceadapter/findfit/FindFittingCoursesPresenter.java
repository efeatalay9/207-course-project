package interfaceadapter.findfit;

import domain.SelectedSection;
import interfaceadapter.findfit.FindFittingCoursesViewModel.Card;
import interfaceadapter.findfit.FindFittingCoursesViewModel.Combination;
import interfaceadapter.findfit.FindFittingCoursesViewModel.State;
import interfaceadapter.findfit.FindFittingCoursesViewModel.Suggestion;
import interfaceadapter.findfit.FindFittingCoursesViewModel.Tone;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import usecase.findfit.CourseFitResult.Diagnostic;
import usecase.findfit.FindFittingCoursesOutputBoundary;
import usecase.findfit.FindFittingCoursesResponse;
import usecase.searchcourses.OfferingResult;

/** Formats scheduling evidence without changing the search results or selected timetable. */
public final class FindFittingCoursesPresenter implements FindFittingCoursesOutputBoundary {
  private final FindFittingCoursesViewModel model;

  /** Connects the replaceable fit display state. */
  public FindFittingCoursesPresenter(FindFittingCoursesViewModel model) {
    this.model = java.util.Objects.requireNonNull(model);
  }

  @Override
  public void present(FindFittingCoursesResponse response) {
    List<Card> cards = new ArrayList<>();
    for (FindFittingCoursesResponse.Entry entry : response.entries()) {
      if (entry.offering() == null) {
        cards.add(
            new Card(
                entry.offeringId(),
                "Could not check fit",
                Tone.UNAVAILABLE,
                "Catalogue information is unavailable. Search again or retry the check.",
                List.of()));
        continue;
      }
      OfferingResult offering = entry.offering();
      String title =
          offering.code()
              + " · "
              + offering.campus()
              + " · "
              + String.join(", ", offering.sessions())
              + " · "
              + offering.termDesignation();
      List<Combination> combinations =
          entry.fit().combinations().stream().map(keys -> combination(offering, keys)).toList();
      String explanation =
          entry.fit().diagnostics().stream()
              .map(this::explain)
              .distinct()
              .collect(Collectors.joining("\n"));
      String status;
      Tone tone;
      switch (entry.fit().outcome()) {
        case FITS -> {
          status =
              "Fits your current timetable · "
                  + (entry.fit().searchComplete() ? "" : "first ")
                  + combinations.size()
                  + (combinations.size() == 1 ? " combination" : " combinations");
          tone = Tone.FIT;
          explanation =
              "Choose a combination and add it together. Existing selections stay fixed."
                  + (entry.fit().searchComplete()
                      ? ""
                      : " More combinations may exist; the list is limited.");
        }
        case NO_FIT -> {
          status = "No fitting combination";
          tone = Tone.CONFLICT;
        }
        default -> {
          status = "Needs review";
          tone = Tone.UNCERTAIN;
        }
      }
      cards.add(new Card(title, status, tone, explanation, combinations));
    }
    String message =
        response.emptyTimetable()
            ? "No sections selected: checking component compatibility and known times."
            : "Checked against current selections. Personal time blocks are not included.";
    if (cards.isEmpty()) {
      message = "Search for a course to check fit.";
    }
    model.update(new State(message + " Fit does not guarantee enrolment availability.", cards));
  }

  private Combination combination(OfferingResult offering, List<SelectedSection> keys) {
    List<Suggestion> suggestions =
        keys.stream()
            .map(key -> {
              OfferingResult.SectionResult section =
                  offering.sections().stream()
                      .filter(candidate -> candidate.name().equals(key.sectionName()))
                      .findFirst()
                      .orElseThrow();
              String meetings =
                  section.meetings().stream()
                      .map(meeting ->
                          meeting.day()
                              + " "
                              + meeting.start()
                              + "–"
                              + meeting.end()
                              + " ("
                              + meeting.session()
                              + ")")
                      .collect(Collectors.joining("; "));
              return new Suggestion(
                  offering.id(), section.name(), section.name() + " — " + meetings);
            })
            .toList();
    String label =
        suggestions.stream().map(Suggestion::sectionName).collect(Collectors.joining(" + "));
    return new Combination(label, suggestions);
  }

  private String explain(Diagnostic issue) {
    String section = issue.section();
    return switch (issue.reason()) {
      case REQUIREMENTS_UNKNOWN ->
          "Component or cancellation rules are not verified. Check published notes.";
      case MISSING_COMPONENT -> "Required " + section + " information is missing.";
      case LINK_UNKNOWN ->
          "Cannot verify the link from " + section + " to " + issue.otherSection() + ".";
      case INCOMPATIBLE_LINK -> section + " cannot be combined with " + issue.otherSection() + ".";
      case FIXED_SELECTION ->
          "Current selection " + section + " needs review; no selection was replaced.";
      case CANCELLED ->
          "No selectable " + section + " choice: the offering or necessary sections are cancelled.";
      case TIMES_UNKNOWN ->
          "Times for " + section + " or an existing selection are not fully known.";
      case POSSIBLE_OVERLAP ->
          section
              + " may overlap "
              + issue.otherCourse()
              + " "
              + issue.otherSection()
              + "; verify recurrence.";
      case OVERLAP ->
          section + " overlaps " + issue.otherCourse() + " " + issue.otherSection() + ".";
      case SEARCH_LIMIT ->
          "Check stopped before all combinations were examined. Fit is unconfirmed.";
    };
  }
}
