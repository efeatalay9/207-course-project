package interfaceadapter.choosetimetable;

import usecase.choosetimetable.ChooseTimetableOutputBoundary;

/** Holds the feedback for one Apply action. */
public final class ChooseTimetablePresenter implements ChooseTimetableOutputBoundary {
  private Feedback feedback;

  /** Tells the desktop whether to refresh the grid and what message to show. */
  public record Feedback(boolean applied, String message) {}

  @Override
  public void present(boolean applied, String message) {
    feedback = new Feedback(applied, message);
  }

  /** Returns the completed action's feedback. */
  public Feedback feedback() {
    return feedback;
  }
}
