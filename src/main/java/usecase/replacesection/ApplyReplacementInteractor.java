package usecase.replacesection;

import domain.SavedPlan;
import domain.Timetable;
import java.time.Clock;
import java.util.Objects;

/**
 * Swaps a full section for a replacement and keeps a backup so the swap can be undone.
 *
 * <p>This is the caretaker in the Memento pattern: before changing the {@link Timetable} (the
 * originator) it stores a {@link SavedPlan} snapshot (the memento), and {@link #undo()} hands the
 * snapshot back without knowing anything about the timetable's internals.
 */
public final class ApplyReplacementInteractor implements ApplyReplacementInputBoundary {
  private final Timetable timetable;
  private final ApplyReplacementOutputBoundary output;
  private final Clock clock;
  private SavedPlan backup;

  /**
   * Creates the interactor.
   *
   * @param timetable the active timetable
   * @param output where the outcome is sent
   * @param clock supplies the backup time
   */
  public ApplyReplacementInteractor(
      Timetable timetable, ApplyReplacementOutputBoundary output, Clock clock) {
    this.timetable = Objects.requireNonNull(timetable, "timetable");
    this.output = Objects.requireNonNull(output, "output");
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  @Override
  public void execute(ApplyReplacementRequest request) {
    if (request == null || isBlank(request.offeringId()) || isBlank(request.oldSection())
        || isBlank(request.newSection())) {
      output.presentInvalid("Choose a section and a replacement first.");
      return;
    }
    if (!timetable.contains(request.offeringId(), request.oldSection())) {
      output.presentInvalid(request.oldSection() + " is no longer in your timetable.");
      return;
    }
    if (timetable.contains(request.offeringId(), request.newSection())) {
      output.presentInvalid(request.newSection() + " is already in your timetable.");
      return;
    }

    backup = SavedPlan.capture(timetable, clock.instant());
    timetable.removeSection(request.offeringId(), request.oldSection());
    timetable.addSection(request.offeringId(), request.newSection());
    output.presentReplaced(request.oldSection(), request.newSection());
  }

  @Override
  public void undo() {
    if (backup == null) {
      output.presentNothingToUndo();
      return;
    }
    backup.restoreInto(timetable);
    int count = backup.selections().size();
    backup = null;
    output.presentUndone(count);
  }

  private static boolean isBlank(String value) {
    return value == null || value.isBlank();
  }
}
