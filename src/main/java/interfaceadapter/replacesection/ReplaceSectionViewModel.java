package interfaceadapter.replacesection;

import java.util.List;
import java.util.Objects;

/** Display-only result of the latest replacement search. It contains no domain objects. */
public final class ReplaceSectionViewModel {
  private State state = new State("", "", "", List.of());

  /**
   * Replaces the result.
   *
   * @param state the new result
   */
  public void update(State state) {
    this.state = Objects.requireNonNull(state, "state");
  }

  /**
   * Returns the latest result.
   *
   * @return the current state
   */
  public State state() {
    return state;
  }

  /**
   * Everything the dialog needs to show the options.
   *
   * @param heading a one-line summary
   * @param offeringId the offering of the full section, or empty when there are no options
   * @param fullSection the section being replaced, or empty when there are no options
   * @param options the replacement choices, best first
   */
  public record State(
      String heading, String offeringId, String fullSection, List<OptionItem> options) {
    /** Copies the options so the view cannot change the presenter's output. */
    public State {
      Objects.requireNonNull(heading, "heading");
      Objects.requireNonNull(offeringId, "offeringId");
      Objects.requireNonNull(fullSection, "fullSection");
      options = List.copyOf(options);
    }
  }

  /**
   * One choice in the options list.
   *
   * @param sectionName passed back to the controller when chosen
   * @param label the text shown to the student
   * @param fits true when the section fits around the rest of the timetable
   */
  public record OptionItem(String sectionName, String label, boolean fits) {
    @Override
    public String toString() {
      return label;
    }
  }
}
