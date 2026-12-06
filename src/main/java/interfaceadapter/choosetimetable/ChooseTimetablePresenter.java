package interfaceadapter.choosetimetable;

import usecase.choosetimetable.ChooseTimetableOutputBoundary;

/** Holds the feedback for one Apply action. */
public final class ChooseTimetablePresenter implements ChooseTimetableOutputBoundary {
  private Feedback feedback;

  /** Tells the desktop whether to refresh the grid and what message to show. */
  public record Feedback(boolean applied, String message) {}

  @Override
  public void present(Outcome outcome) {
    String message =
        switch (outcome) {
          case NO_SELECTION -> "Select a generated timetable first.";
          case STALE_PREVIEW ->
              "Your basket or timetable has changed. Generate again to keep your edits.";
          case APPLIED -> "Applied the selected timetable.";
        };
    feedback = new Feedback(outcome == Outcome.APPLIED, message);
  }

  /** Returns the completed action's feedback. */
  public Feedback feedback() {
    return feedback;
  }
}
