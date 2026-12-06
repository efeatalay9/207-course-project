package interfaceadapter.choosetimetable;

import interfaceadapter.generatetimetable.GenerateTimetablesController;
import interfaceadapter.generatetimetable.GenerateTimetablesPresenter;
import usecase.choosetimetable.ChooseTimetableInputBoundary;

/** Applies an option by its position in the exact preview the student inspected. */
public record ChooseTimetableController(
    ChooseTimetableInputBoundary input, GenerateTimetablesController basket) {
  /** Rechecks the current basket immediately before changing the active timetable. */
  public ChooseTimetablePresenter.Feedback apply(GenerateTimetablesPresenter preview, int index) {
    var presenter = new ChooseTimetablePresenter();
    input.execute(preview == null ? null : preview.result(), index, basket.basket(), presenter);
    return presenter.feedback();
  }
}
