package usecase.checkprerequisites;

import java.util.List;

/** Finds a prerequisite rule and the source evidence to show to the student. */
public interface PrerequisiteRuleLookup {
  /** Finds a rule for an offering from the bundled snapshot. */
  Match findBundled(String offeringId, String courseCode);

  /** Finds a rule only when the selected catalogue's evidence matches it. */
  Match findCurrent(String offeringId, String courseCode, String text, List<String> notes);

  /** Holds the parsed rule, published wording, and qualifying notes. */
  record Match(PrerequisiteRule rule, String publishedText, List<String> notes) {
    public Match {
      notes = List.copyOf(notes);
    }
  }
}