package interfaceadapter.searchcourses;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Display-only state shared by the presenter and view; it contains no domain objects. */
public final class SearchCoursesViewModel {
  private State state =
      new State(
          "Ready to search",
          "Start typing a course code, for example CSC, then choose a suggestion.\n"
              + "You can also enter a full code such as CSC108H1 and click Search.");

  /** Replaces the complete state so previous results cannot leak into errors. */
  public void update(State state) {
    this.state = Objects.requireNonNull(state);
  }

  /** Returns the last state published by a completed search or warning check. */
  public State state() {
    return state;
  }

  /** Holds the search heading, result text, and selectable sections. */
  public static final class State {
    private final String heading;
    private final String details;
    private final List<SectionChoice> sectionChoices;
    private final List<String> offeringIds;
    private final java.util.Map<String, String> offeringLabels;

    /** Creates display text and a read-only list of selectable sections. */
    public State(String heading, String details, List<SectionChoice> sectionChoices) {
      this(
          heading,
          details,
          sectionChoices,
          sectionChoices.stream().map(SectionChoice::offeringId).distinct().toList());
    }

    /** Retains offerings without sections so fit checks can explain missing component data. */
    public State(
        String heading,
        String details,
        List<SectionChoice> sectionChoices,
        List<String> offeringIds) {
      this(heading, details, sectionChoices, offeringIds, java.util.Map.of());
    }

    /** Associates each result with a readable offering label, even if there are no sections. */
    public State(
        String heading,
        String details,
        List<SectionChoice> sectionChoices,
        List<String> offeringIds,
        java.util.Map<String, String> offeringLabels) {
      this.offeringLabels = java.util.Map.copyOf(offeringLabels);
      this.heading = heading;
      this.details = details;
      this.sectionChoices = List.copyOf(sectionChoices);
      this.offeringIds = List.copyOf(offeringIds);
    }

    /** Creates a message with no selectable results. */
    public State(String heading, String details) {
      this(heading, details, List.of());
    }

    /** Returns the result heading. */
    public String heading() {
      return heading;
    }

    /** Returns the formatted offering details. */
    public String details() {
      return details;
    }

    /**
     * Returns exact identities from the successful search, including offerings without sections.
     */
    public List<String> offeringIds() {
      return offeringIds;
    }

    /** Returns the labels of the offerings in this search. */
    public java.util.Map<String, String> offeringLabels() {
      return offeringLabels;
    }

    /** Returns the selectable sections, including their independent warning decorations. */
    public List<SectionChoice> sectionChoices() {
      return sectionChoices;
    }
  }

  /** One selectable section with its stable identity, display text, and optional warning. */
  public static final class SectionChoice {
    private final String offeringId;
    private final String sectionName;
    private final String label;
    private final String meetingDetails;
    private final String warningLabel;
    private final String warning;
    private final String courseCode;
    private final Optional<String> prerequisiteText;
    private final List<String> prerequisiteNotes;

    /** Creates an unflagged section choice; the warning presenter decorates it later. */
    public SectionChoice(
        String offeringId, String sectionName, String label, String meetingDetails) {
      this(offeringId, sectionName, label, meetingDetails, "");
    }

    /** Creates a section choice with its offering code but no prerequisite evidence. */
    public SectionChoice(
        String offeringId,
        String sectionName,
        String label,
        String meetingDetails,
        String courseCode) {
      this(offeringId, sectionName, label, meetingDetails, courseCode, Optional.empty(), List.of());
    }

    /** Keeps prerequisite evidence available alongside the independently decorated warnings. */
    public SectionChoice(
        String offeringId,
        String sectionName,
        String label,
        String meetingDetails,
        String courseCode,
        Optional<String> prerequisiteText,
        List<String> prerequisiteNotes) {
      this(
          offeringId,
          sectionName,
          label,
          meetingDetails,
          courseCode,
          prerequisiteText,
          prerequisiteNotes,
          "",
          "");
    }

    private SectionChoice(
        String offeringId,
        String sectionName,
        String label,
        String meetingDetails,
        String courseCode,
        Optional<String> prerequisiteText,
        List<String> prerequisiteNotes,
        String warningLabel,
        String warning) {
      this.offeringId = offeringId;
      this.sectionName = sectionName;
      this.label = label;
      this.meetingDetails = meetingDetails;
      this.courseCode = courseCode;
      this.warningLabel = warningLabel;
      this.warning = warning;
      this.prerequisiteText = prerequisiteText;
      this.prerequisiteNotes = List.copyOf(prerequisiteNotes);
    }

    /** Returns the source offering identity. */
    public String offeringId() {
      return offeringId;
    }

    /** Returns the catalogue course code for this section's offering. */
    public String courseCode() {
      return courseCode;
    }

    /** Returns the source prerequisite wording when available. */
    public Optional<String> prerequisiteText() {
      return prerequisiteText;
    }

    /** Returns the source notes collected for prerequisite checking. */
    public List<String> prerequisiteNotes() {
      return prerequisiteNotes;
    }

    /** Returns the exact section name within its offering. */
    public String sectionName() {
      return sectionName;
    }

    /** Returns the visible label including any warning prefix. */
    public String label() {
      return warningLabel + label;
    }

    /** Returns the meeting descriptions for this section. */
    public String meetingDetails() {
      return meetingDetails;
    }

    /** Replaces warnings without accumulating prefixes after a timetable refresh. */
    public SectionChoice withWarning(String warningLabel, String warning) {
      return new SectionChoice(
          offeringId,
          sectionName,
          label,
          meetingDetails,
          courseCode,
          prerequisiteText,
          prerequisiteNotes,
          warningLabel,
          warning);
    }

    /** Returns hover text explaining the overlap or uncertainty, or an empty string. */
    public String warning() {
      return warning;
    }

    /** Returns the label shown for this section in the list. */
    @Override
    public String toString() {
      return warningLabel + label;
    }
  }
}
