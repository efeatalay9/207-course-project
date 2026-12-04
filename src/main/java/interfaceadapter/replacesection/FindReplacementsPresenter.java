package interfaceadapter.replacesection;

import interfaceadapter.replacesection.ReplaceSectionViewModel.OptionItem;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import usecase.replacesection.FindReplacementsOutputBoundary;
import usecase.replacesection.FindReplacementsResponse;
import usecase.replacesection.FindReplacementsResponse.Meeting;
import usecase.replacesection.FindReplacementsResponse.Option;

/** Turns replacement options into short labels such as "TUT0202 · Thu 13:00–14:00 · fits". */
public final class FindReplacementsPresenter implements FindReplacementsOutputBoundary {
  private static final DateTimeFormatter TIME =
      DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH);

  private final ReplaceSectionViewModel viewModel;

  /**
   * Creates the presenter.
   *
   * @param viewModel where the options are stored for the dialog
   */
  public FindReplacementsPresenter(ReplaceSectionViewModel viewModel) {
    this.viewModel = Objects.requireNonNull(viewModel, "viewModel");
  }

  @Override
  public void presentOptions(FindReplacementsResponse response) {
    List<OptionItem> items = new ArrayList<>();
    int fitting = 0;
    int uncertain = 0;
    for (Option option : response.options()) {
      items.add(new OptionItem(option.sectionName(), label(option), option.fits()));
      if (option.fits()) {
        fitting++;
      } else if (option.uncertain()) {
        uncertain++;
      }
    }
    String course = response.courseCode() + " " + response.fullSection();
    String heading;
    if (fitting > 0) {
      heading = fitting + (fitting == 1 ? " section fits" : " sections fit") + " in place of "
          + course + ".";
    } else if (uncertain > 0) {
      heading = "No confirmed fit yet for " + course
          + ". Some options may fit, so check their times.";
    } else {
      heading = "No other section of " + course + " fits. The closest options are listed.";
    }
    viewModel.update(new ReplaceSectionViewModel.State(
        heading, response.offeringId(), response.fullSection(), items));
  }

  @Override
  public void presentNotSelected(String sectionName) {
    empty(sectionName.isEmpty()
        ? "Choose a section from your timetable first."
        : sectionName + " is not in your timetable.");
  }

  @Override
  public void presentNoAlternatives(String courseCode, String sectionName) {
    String course = courseCode.isEmpty() ? sectionName : courseCode + " " + sectionName;
    empty("There is no other open, linked section to replace " + course + ".");
  }

  @Override
  public void presentFailure(String message) {
    empty("Could not look for replacements. " + message);
  }

  private void empty(String heading) {
    viewModel.update(new ReplaceSectionViewModel.State(heading, "", "", List.of()));
  }

  private static String label(Option option) {
    List<String> times = new ArrayList<>();
    for (Meeting meeting : option.meetings()) {
      times.add(meeting.day().getDisplayName(TextStyle.SHORT, Locale.ENGLISH) + " "
          + TIME.format(meeting.start()) + "–" + TIME.format(meeting.end()));
    }
    String when = times.isEmpty() ? "time TBA" : String.join(", ", times);
    String verdict;
    if (option.fits()) {
      verdict = "fits";
    } else if (!option.clashesWith().isEmpty()) {
      verdict = "clashes with " + String.join(", ", option.clashesWith());
    } else if (!option.mayOverlapWith().isEmpty()) {
      verdict = "may overlap with " + String.join(", ", option.mayOverlapWith());
    } else {
      verdict = "check times";
    }
    return option.sectionName() + " · " + when + " · " + verdict;
  }
}
