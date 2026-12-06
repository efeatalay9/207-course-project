package usecase.choosetimetable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import domain.SelectedSection;
import domain.Timetable;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import usecase.choosetimetable.ChooseTimetableOutputBoundary.Outcome;
import usecase.generatetimetable.BasketCourse;
import usecase.generatetimetable.GeneratedTimetables;
import usecase.generatetimetable.TimetableOption;

class ChooseTimetableInteractorTest {
  private final Timetable grid = new Timetable();
  private final ChooseTimetableInteractor interactor = new ChooseTimetableInteractor(grid);
  private final AtomicReference<Outcome> outcome = new AtomicReference<>();
  private final List<BasketCourse> basket = List.of(new BasketCourse("A", List.of("LEC")));
  private final List<SelectedSection> sections = List.of(new SelectedSection("A", "LEC0101"));
  private final TimetableOption option =
      new TimetableOption(sections, List.of(), List.of(), List.of(), 0, 0);
  private final GeneratedTimetables preview =
      new GeneratedTimetables(
          basket,
          List.of(),
          List.of(option),
          1,
          new GeneratedTimetables.Outcome(GeneratedTimetables.Status.COMPLETE),
          List.of());

  @Test
  void missingPreviewOrInvalidIndexLeavesTheTimetableUntouched() {
    interactor.execute(null, 0, basket, outcome::set);
    assertEquals(Outcome.NO_SELECTION, outcome.get());
    for (int index : List.of(-1, 1)) {
      interactor.execute(preview, index, basket, outcome::set);
      assertEquals(Outcome.NO_SELECTION, outcome.get());
    }
    assertTrue(grid.selections().isEmpty());
  }

  @Test
  void rejectsAnEditedBasketAndPreservesTheGrid() {
    interactor.execute(preview, 0, List.of(), outcome::set);
    assertEquals(Outcome.STALE_PREVIEW, outcome.get());
    assertTrue(grid.selections().isEmpty());
  }

  @Test
  void rejectsAnEditedGridAndPreservesTheNewSection() {
    grid.addSection("B", "TUT0101");
    interactor.execute(preview, 0, basket, outcome::set);
    assertEquals(Outcome.STALE_PREVIEW, outcome.get());
    assertEquals(List.of(new SelectedSection("B", "TUT0101")), grid.selections());
  }

  @Test
  void appliesTheChosenSectionsWhenThePreviewIsCurrent() {
    interactor.execute(preview, 0, basket, outcome::set);
    assertEquals(Outcome.APPLIED, outcome.get());
    assertEquals(sections, grid.selections());
  }
}
