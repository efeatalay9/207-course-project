package interfaceadapter.replacesection;

import java.util.Objects;
import usecase.replacesection.ApplyReplacementInputBoundary;
import usecase.replacesection.ApplyReplacementRequest;
import usecase.replacesection.FindReplacementsInputBoundary;
import usecase.replacesection.FindReplacementsRequest;

/** Turns the Find Replacement dialog's actions into requests for the two use cases. */
public final class ReplaceSectionController {
  private final FindReplacementsInputBoundary find;
  private final ApplyReplacementInputBoundary apply;

  /**
   * Creates the controller.
   *
   * @param find the find-replacements input boundary
   * @param apply the apply-replacement input boundary
   */
  public ReplaceSectionController(
      FindReplacementsInputBoundary find, ApplyReplacementInputBoundary apply) {
    this.find = Objects.requireNonNull(find, "find");
    this.apply = Objects.requireNonNull(apply, "apply");
  }

  /**
   * Looks for sections that could replace a full one.
   *
   * @param offeringId the offering that owns the full section
   * @param sectionName the full section
   */
  public void find(String offeringId, String sectionName) {
    find.execute(new FindReplacementsRequest(offeringId, sectionName));
  }

  /**
   * Swaps the full section for the chosen replacement.
   *
   * @param offeringId the offering that owns both sections
   * @param oldSection the full section
   * @param newSection the chosen replacement
   */
  public void apply(String offeringId, String oldSection, String newSection) {
    apply.execute(new ApplyReplacementRequest(offeringId, oldSection, newSection));
  }

  /** Undoes the last replacement. */
  public void undo() {
    apply.undo();
  }
}
