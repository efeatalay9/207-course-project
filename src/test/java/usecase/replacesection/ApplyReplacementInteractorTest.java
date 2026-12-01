package usecase.replacesection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import domain.SelectedSection;
import domain.Timetable;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ApplyReplacementInteractorTest {
  private final Clock clock = Clock.fixed(Instant.parse("2026-12-02T15:00:00Z"), ZoneOffset.UTC);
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
    public void presentUndone(int sectionCount) {
      events.add("undone " + sectionCount);
    }

    @Override
    public void presentNothingToUndo() {
      events.add("nothing to undo");
    }
  };
  private final ApplyReplacementInteractor interactor =
      new ApplyReplacementInteractor(timetable, output, clock);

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
    assertEquals(List.of("replaced TUT0101 with TUT0103", "undone 3", "nothing to undo"), events);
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
        () -> new ApplyReplacementInteractor(null, output, clock));
    assertThrows(NullPointerException.class,
        () -> new ApplyReplacementInteractor(timetable, null, clock));
    assertThrows(NullPointerException.class,
        () -> new ApplyReplacementInteractor(timetable, output, null));
  }
}
