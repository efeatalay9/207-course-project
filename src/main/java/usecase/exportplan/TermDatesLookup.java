package usecase.exportplan;

import java.util.Optional;

/** Finds when classes run for a catalogue session code, such as "20269" for Fall 2026. */
public interface TermDatesLookup {
  /**
   * Finds the class dates for a session.
   *
   * @param sessionCode the session code stored on each meeting time
   * @return the term's dates, or empty when they are not known
   */
  Optional<TermDates> forSession(String sessionCode);
}
