package usecase.replacesection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import domain.SelectedSection;
import domain.Timetable;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ApplyReplacementInteractorTest {
  private final Timetable timetable = new Timetable();
  private final List<String> events = new ArrayList<>();
  private final ApplyReplacementOutputBoundary output = new ApplyReplacementOutputBoundary() {
    @Override
    public void presentReplaced(String oldSection, String newSection) {
      events.add("replaced " + oldSection + " with " + newSection);
    }

    @Override
    public void presentInvalid(String reason) {
      events.add("invalid " + reason);
    }

    @Override
    public void presentUndone(String restoredSection, String removedSection) {
      events.add("undone " + removedSection + " back to " + restoredSection);
    }

    @Override
    public void presentUndoUnavailable(String reason) {
      events.add("cannot undo: " + reason);
    }

    @Override
    public void presentNothingToUndo() {
      events.add("nothing to undo");
    }
  };
  private final ApplyReplacementInteractor interactor =
      new ApplyReplacementInteractor(timetable, output);

  private List<SelectedSection> original() {
    timetable.addSection("csc207", "LEC0101");
    timetable.addSection("csc207", "TUT0101");
    timetable.addSection("mat137", "LEC0101");
    return timetable.selections();
  }

  @Test
  void swapsTheSectionAndUndoRestoresTheExactOriginal() {
    final List<SelectedSection> before = original();

    interactor.execute(new ApplyReplacementRequest("csc207", "TUT0101", "TUT0103"));
    assertEquals(List.of(new SelectedSection("csc207", "LEC0101"),
        new SelectedSection("csc207", "TUT0103"), new SelectedSection("mat137", "LEC0101")),
        timetable.selections());

    interactor.undo();
    assertEquals(before, timetable.selections());

    interactor.undo();
    assertEquals(List.of("replaced TUT0101 with TUT0103", "undone TUT0103 back to TUT0101",
        "nothing to undo"), events);
  }

  @Test
  void undoKeepsCourseAddedAfterTheSwap() {
    original();
    interactor.execute(new ApplyReplacementRequest("csc207", "TUT0101", "TUT0103"));
    timetable.addSection("sta130", "LEC0101");

    interactor.undo();

    assertEquals(List.of(new SelectedSection("csc207", "LEC0101"),
        new SelectedSection("csc207", "TUT0101"), new SelectedSection("mat137", "LEC0101"),
        new SelectedSection("sta130", "LEC0101")), timetable.selections());
  }

  @Test
  void undoKeepsRemovalMadeAfterTheSwap() {
    original();
    interactor.execute(new ApplyReplacementRequest("csc207", "TUT0101", "TUT0103"));
    timetable.removeSection("mat137", "LEC0101");

    interactor.undo();

    assertEquals(List.of(new SelectedSection("csc207", "LEC0101"),
        new SelectedSection("csc207", "TUT0101")), timetable.selections());
  }

  @Test
  void undoIsRefusedWhenTheReplacementWasRemovedOrTheOriginalAddedBack() {
    original();
    interactor.execute(new ApplyReplacementRequest("csc207", "TUT0101", "TUT0103"));
    timetable.removeSection("csc207", "TUT0103");
    final List<SelectedSection> afterRemoval = timetable.selections();

    interactor.undo();
    assertEquals(afterRemoval, timetable.selections());

    interactor.execute(new ApplyReplacementRequest("csc207", "LEC0101", "LEC0201"));
    timetable.addSection("csc207", "LEC0101");
    final List<SelectedSection> afterReAdd = timetable.selections();
    interactor.undo();
    assertEquals(afterReAdd, timetable.selections());

    interactor.undo();
    assertEquals(List.of("replaced TUT0101 with TUT0103",
        "cannot undo: TUT0103 was removed or TUT0101 was added back after the replacement.",
        "replaced LEC0101 with LEC0201",
        "cannot undo: LEC0201 was removed or LEC0101 was added back after the replacement.",
        "nothing to undo"), events);
  }

  @Test
  void invalidRequestsLeaveTheTimetableUnchanged() {
    final List<SelectedSection> before = original();

    interactor.execute(null);
    interactor.execute(new ApplyReplacementRequest(null, "TUT0101", "TUT0103"));
    interactor.execute(new ApplyReplacementRequest("csc207", " ", "TUT0103"));
    interactor.execute(new ApplyReplacementRequest("csc207", "TUT0101", ""));
    interactor.execute(new ApplyReplacementRequest("csc207", "TUT0999", "TUT0103"));
    interactor.execute(new ApplyReplacementRequest("csc207", "TUT0101", "LEC0101"));
    interactor.undo();

    assertEquals(before, timetable.selections());
    assertEquals(List.of(
        "invalid Choose a section and a replacement first.",
        "invalid Choose a section and a replacement first.",
        "invalid Choose a section and a replacement first.",
        "invalid Choose a section and a replacement first.",
        "invalid TUT0999 is no longer in your timetable.",
        "invalid LEC0101 is already in your timetable.",
        "nothing to undo"), events);
  }

  @Test
  void requiresItsCollaborators() {
    assertThrows(NullPointerException.class,
        () -> new ApplyReplacementInteractor(null, output));
    assertThrows(NullPointerException.class,
        () -> new ApplyReplacementInteractor(timetable, null));
  }
}
