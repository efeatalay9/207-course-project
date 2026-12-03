package interfaceadapter.findfit;

import java.util.List;

/** Display-only fit state, kept separate from the existing per-section overlap warnings. */
public final class FindFittingCoursesViewModel {
  private String actionMessage = "";
  private State state = new State("Search for a course to check fit.", List.of());

  /** Returns the latest state; access and publication belong to the UI's owning thread. */
  public State state() {
    return state;
  }

  /** Replaces the entire state so stale suggestions cannot survive a failed check. */
  public void update(State replacement) {
    state = java.util.Objects.requireNonNull(replacement);
  }

  /** Returns the latest complete-choice add feedback. */
  public String actionMessage() {
    return actionMessage;
  }

  /** Keeps action feedback separate from a refreshed fit computation. */
  public void setActionMessage(String message) {
    actionMessage = java.util.Objects.requireNonNull(message);
  }

  /** Overall context and one card per offering. */
  public record State(String message, List<Card> cards) {
    /** Copies display cards. */
    public State {
      cards = List.copyOf(cards);
    }
  }

  /** One offering's status, evidence, and suggested sections; tone is independent of Swing. */
  public record Card(
      String title, String status, Tone tone, String explanation, List<Combination> combinations) {
    /** Copies suggested sections. */
    public Card {
      combinations = List.copyOf(combinations);
    }

    /** Supplies the first choice to visualizers that only show one recommendation. */
    public List<Suggestion> suggestions() {
      return combinations.isEmpty() ? List.of() : combinations.get(0).sections();
    }
  }

  /** A selectable complete choice, with its own sections and meeting descriptions. */
  public record Combination(String label, List<Suggestion> sections) {
    /** Copies the selected option so it cannot be changed through the view. */
    public Combination {
      sections = List.copyOf(sections);
    }

    @Override
    public String toString() {
      return label;
    }
  }

  /** A suggested section can be located in the original list using its stable identity. */
  public record Suggestion(String offeringId, String sectionName, String description) {}

  /** A textual status always accompanies the visual emphasis. */
  public enum Tone {
    FIT,
    CONFLICT,
    UNCERTAIN,
    UNAVAILABLE
  }
}
