package usecase.replacesection;

import domain.Timetable;
import java.util.Objects;

/**
 * Swaps a full section for a replacement and remembers the swap so it can be undone.
 *
 * <p>Undo reverses only the swap: it removes the replacement and puts the original section back,
 * so courses added or removed after the swap are kept. If the replacement was removed or the
 * original section was added back in the meantime, there is nothing safe to reverse, so undo
 * changes nothing and says why.
 */
public final class ApplyReplacementInteractor implements ApplyReplacementInputBoundary {
  private final Timetable timetable;
  private final ApplyReplacementOutputBoundary output;
  private ApplyReplacementRequest lastSwap;

  /**
   * Creates the interactor.
   *
   * @param timetable the active timetable
   * @param output where the outcome is sent
   */
  public ApplyReplacementInteractor(Timetable timetable, ApplyReplacementOutputBoundary output) {
    this.timetable = Objects.requireNonNull(timetable, "timetable");
    this.output = Objects.requireNonNull(output, "output");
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

    timetable.removeSection(request.offeringId(), request.oldSection());
    timetable.addSection(request.offeringId(), request.newSection());
    lastSwap = request;
    output.presentReplaced(request.oldSection(), request.newSection());
  }

  @Override
  public void undo() {
    if (lastSwap == null) {
      output.presentNothingToUndo();
      return;
    }
    ApplyReplacementRequest swap = lastSwap;
    lastSwap = null;
    if (!timetable.contains(swap.offeringId(), swap.newSection())
        || timetable.contains(swap.offeringId(), swap.oldSection())) {
      output.presentUndoUnavailable(swap.newSection() + " was removed or "
          + swap.oldSection() + " was added back after the replacement.");
      return;
    }
    timetable.removeSection(swap.offeringId(), swap.newSection());
    timetable.addSection(swap.offeringId(), swap.oldSection());
    output.presentUndone(swap.oldSection(), swap.newSection());
  }

  private static boolean isBlank(String value) {
    return value == null || value.isBlank();
  }
}
