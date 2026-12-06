package usecase.choosetimetable;

import domain.Timetable;
import java.util.List;
import usecase.generatetimetable.BasketCourse;
import usecase.generatetimetable.GeneratedTimetables;

/** Validates a preview and applies its selected timetable in one edit. */
public final class ChooseTimetableInteractor implements ChooseTimetableInputBoundary {
  private final Timetable timetable;

  /** Uses the same active timetable as manual section selection. */
  public ChooseTimetableInteractor(Timetable timetable) {
    this.timetable = timetable;
  }

  @Override
  public void execute(
      GeneratedTimetables results,
      int index,
      List<BasketCourse> currentBasket,
      ChooseTimetableOutputBoundary output) {
    if (results == null || index < 0 || index >= results.options().size()) {
      output.present(false, "Select a generated timetable first.");
    } else if (!results.basket().equals(currentBasket)
        || !timetable.replaceSelections(
            results.baseline(), results.options().get(index).selections())) {
      output.present(
          false, "Your basket or timetable has changed. Generate again to keep your edits.");
    } else {
      output.present(true, "Applied the selected timetable.");
    }
  }
}
