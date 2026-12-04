package domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * An immutable snapshot of the sections chosen in a timetable, used to save and reopen a plan.
 *
 * <p>Each section is kept by its stable identifiers (offering ID and section name). Since version
 * 2 a plan also keeps each section's course code, title, term, and live catalogue session and
 * division (see {@link SavedSection}), so the app can fetch the offering again after a restart and
 * can still name a section that is no longer in the catalogue. Version 1 plans have only the
 * identifiers and can still be opened. Restoring a snapshot replaces every selection in the target
 * timetable.
 */
public final class SavedPlan {
  /** The plan format version this build writes. Every version from 1 to this one can be opened. */
  public static final int CURRENT_VERSION = 2;

  private final int version;
  private final Instant savedAt;
  private final List<SavedSection> sections;

  /**
   * Creates a snapshot.
   *
   * @param version the plan format version, at least 1
   * @param savedAt when the plan was saved
   * @param sections the chosen sections with their saved details, in display order
   */
  public SavedPlan(int version, Instant savedAt, List<SavedSection> sections) {
    if (version < 1) {
      throw new IllegalArgumentException("Plan version must be at least 1.");
    }
    this.version = version;
    this.savedAt = Objects.requireNonNull(savedAt, "savedAt");
    this.sections = List.copyOf(Objects.requireNonNull(sections, "sections"));
  }

  /**
   * Creates a snapshot whose sections have no saved details.
   *
   * @param version the plan format version, at least 1
   * @param savedAt when the plan was saved
   * @param selections the chosen sections in display order
   * @return the snapshot
   */
  public static SavedPlan of(int version, Instant savedAt, List<SelectedSection> selections) {
    Objects.requireNonNull(selections, "selections");
    List<SavedSection> sections = new ArrayList<>();
    for (SelectedSection selection : selections) {
      sections.add(SavedSection.of(selection));
    }
    return new SavedPlan(version, savedAt, sections);
  }

  /**
   * Takes a snapshot of a timetable's current selections in the current format, without details.
   *
   * @param timetable the timetable to copy
   * @param savedAt when the snapshot is taken
   * @return a snapshot that is not affected by later timetable changes
   */
  public static SavedPlan capture(Timetable timetable, Instant savedAt) {
    Objects.requireNonNull(timetable, "timetable");
    return of(CURRENT_VERSION, savedAt, timetable.selections());
  }

  /**
   * Replaces every selection in the timetable with the sections in this snapshot.
   *
   * @param timetable the timetable to update
   */
  public void restoreInto(Timetable timetable) {
    Objects.requireNonNull(timetable, "timetable");
    for (SelectedSection current : timetable.selections()) {
      timetable.removeSection(current.offeringId(), current.sectionName());
    }
    for (SavedSection saved : sections) {
      timetable.addSection(saved.selection().offeringId(), saved.selection().sectionName());
    }
  }

  /**
   * Reports whether this build can open the snapshot.
   *
   * @return true when the version is between 1 and {@link #CURRENT_VERSION}
   */
  public boolean isSupported() {
    return version <= CURRENT_VERSION;
  }

  /**
   * Reports whether the snapshot holds no sections.
   *
   * @return true when nothing was selected
   */
  public boolean isEmpty() {
    return sections.isEmpty();
  }

  /**
   * Returns the plan format version.
   *
   * @return the version number
   */
  public int version() {
    return version;
  }

  /**
   * Returns when the plan was saved.
   *
   * @return the save time
   */
  public Instant savedAt() {
    return savedAt;
  }

  /**
   * Returns the saved sections with their details.
   *
   * @return a read-only list in display order
   */
  public List<SavedSection> sections() {
    return sections;
  }

  /**
   * Returns only the identities of the saved sections.
   *
   * @return a read-only list in display order
   */
  public List<SelectedSection> selections() {
    List<SelectedSection> result = new ArrayList<>();
    for (SavedSection section : sections) {
      result.add(section.selection());
    }
    return List.copyOf(result);
  }
}
