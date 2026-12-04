package interfaceadapter.walkingtime;

import java.util.List;
import java.util.Objects;

/** Display-only state for the walking-time panel. It contains no domain objects. */
public final class WalkingTimeViewModel {
  private State state = State.message("Add sections to see the walks between your classes.");

  /**
   * Replaces the panel state.
   *
   * @param state the new state
   */
  public void update(State state) {
    this.state = Objects.requireNonNull(state, "state");
  }

  /**
   * Returns the current panel state.
   *
   * @return what the panel should show
   */
  public State state() {
    return state;
  }

  /** How strongly a row should stand out. */
  public enum Level {
    /** The walk fits in the time available. */
    OK,
    /** The walk may make the student late. */
    WARNING,
    /** The walk could not be checked or does not apply. */
    INFO
  }

  /**
   * Everything the walking-time panel shows.
   *
   * @param summary a heading, such as "1 walk may make you late"
   * @param rows one row per walk between consecutive classes
   * @param footnote how available time was counted, or empty
   */
  public record State(String summary, List<Row> rows, String footnote) {
    /** Copies the rows so the view cannot change the presenter's output. */
    public State {
      Objects.requireNonNull(summary, "summary");
      Objects.requireNonNull(footnote, "footnote");
      rows = List.copyOf(rows);
    }

    /**
     * Creates a state with only a message.
     *
     * @param summary the message to show
     * @return a state with no rows
     */
    public static State message(String summary) {
      return new State(summary, List.of(), "");
    }

    /**
     * Reports whether any row is a warning.
     *
     * @return true if a walk may make the student late
     */
    public boolean hasWarning() {
      return rows.stream().anyMatch(row -> row.level() == Level.WARNING);
    }
  }

  /**
   * One walk, ready to display.
   *
   * @param day the weekday, such as "Mon"
   * @param title the two classes and times, such as "CSC207H1 10:00 to MAT137Y1 11:00"
   * @param detail the walk estimate or the reason it was not checked
   * @param level how strongly the row should stand out
   */
  public record Row(String day, String title, String detail, Level level) {}
}
