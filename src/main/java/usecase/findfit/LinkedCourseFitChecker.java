package usecase.findfit;

import domain.CourseOffering;
import domain.LinkedSection;
import domain.Section;
import domain.SelectedSection;
import domain.StatusFlag;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import usecase.common.CatalogAccessException;
import usecase.findfit.CourseFitResult.Diagnostic;
import usecase.findfit.CourseFitResult.Outcome;
import usecase.findfit.CourseFitResult.Reason;
import usecase.overlaps.SectionOverlapCheck;
import usecase.overlaps.SectionOverlapResult;

/**
 * Searches one offering's verified combinations. Existing selections stay fixed; unknown source
 * rules never become a claim of completeness. The bounded search cannot freeze on a large product.
 */
public final class LinkedCourseFitChecker implements CourseFitCheck {
  private static final int MAX_COMBINATIONS = 10_000;
  private static final int MAX_SUGGESTIONS = 10;
  private final SectionOverlapCheck overlaps;

  /** Uses the same replaceable interval policy as the existing warning displays. */
  public LinkedCourseFitChecker(SectionOverlapCheck overlaps) {
    this.overlaps = java.util.Objects.requireNonNull(overlaps);
  }

  @Override
  public CourseFitResult check(CourseOffering offering, List<SelectedSection> selected)
      throws CatalogAccessException {
    if (offering.cancelled() == StatusFlag.YES) {
      return result(Outcome.NO_FIT, Reason.CANCELLED, "");
    }
    if (!offering.requirements().verified()) {
      return result(Outcome.NEEDS_REVIEW, Reason.REQUIREMENTS_UNKNOWN, "");
    }
    List<String> methods = new ArrayList<>(offering.requirements().requiredMethods());
    List<String> allowed = new ArrayList<>(methods);
    allowed.addAll(offering.requirements().optionalMethods());
    if (offering.sections().stream()
        .anyMatch(section -> !allowed.contains(section.teachingMethod()))) {
      return result(Outcome.NEEDS_REVIEW, Reason.REQUIREMENTS_UNKNOWN, "");
    }
    List<Section> fixed = new ArrayList<>();
    for (SelectedSection selection : selected) {
      if (selection.offeringId().equals(offering.id())) {
        Section section = offering.findSection(selection.sectionName()).orElse(null);
        if (section == null) {
          return result(Outcome.NEEDS_REVIEW, Reason.FIXED_SELECTION, selection.sectionName());
        }
        fixed.add(section);
        if (!methods.contains(section.teachingMethod())) {
          methods.add(section.teachingMethod());
        }
      }
    }
    List<List<Section>> groups = new ArrayList<>();
    for (String method : methods) {
      List<Section> pinned = fixed.stream().filter(s -> s.teachingMethod().equals(method)).toList();
      if (pinned.size() > 1) {
        return result(Outcome.NO_FIT, Reason.FIXED_SELECTION, method);
      }
      List<Section> choices =
          (pinned.isEmpty() ? offering.sections() : pinned)
              .stream()
                  .filter(s -> s.teachingMethod().equals(method) && s.cancelled() != StatusFlag.YES)
                  .sorted(Comparator.comparing(Section::name))
                  .toList();
      if (choices.isEmpty()) {
        boolean supplied =
            offering.sections().stream().anyMatch(s -> s.teachingMethod().equals(method));
        return result(
            supplied ? Outcome.NO_FIT : Outcome.NEEDS_REVIEW,
            supplied ? Reason.CANCELLED : Reason.MISSING_COMPONENT,
            method);
      }
      groups.add(choices);
    }
    Search search = new Search(offering, List.copyOf(selected), groups);
    search.visit(0, new ArrayList<>());
    if (!search.fits.isEmpty()) {
      return new CourseFitResult(Outcome.FITS, search.fits, List.of(), !search.stopped);
    }
    return new CourseFitResult(
        search.uncertain ? Outcome.NEEDS_REVIEW : Outcome.NO_FIT,
        List.of(),
        List.copyOf(search.diagnostics),
        !search.stopped);
  }

  private static CourseFitResult result(Outcome outcome, Reason reason, String section) {
    return new CourseFitResult(outcome, List.of(), List.of(new Diagnostic(reason, section)));
  }

  // Mutable state belongs to one invocation, so independent/background checks cannot interfere.
  private final class Search {
    private final CourseOffering offering;
    private final List<SelectedSection> selected;
    private final List<List<Section>> groups;
    private final Set<Diagnostic> diagnostics = new LinkedHashSet<>();
    private final List<List<SelectedSection>> fits = new ArrayList<>();
    private int examined;
    private boolean uncertain;
    private boolean stopped;

    private Search(
        CourseOffering offering, List<SelectedSection> selected, List<List<Section>> groups) {
      this.offering = offering;
      this.selected = selected;
      this.groups = groups;
    }

    private void visit(int depth, List<Section> bundle) throws CatalogAccessException {
      if (Thread.currentThread().isInterrupted() || examined >= MAX_COMBINATIONS) {
        stopped = true;
        uncertain = true;
        diagnostics.add(new Diagnostic(Reason.SEARCH_LIMIT, ""));
        return;
      }
      if (depth == groups.size()) {
        examined++;
        evaluate(bundle);
        return;
      }
      for (Section section : groups.get(depth)) {
        bundle.add(section);
        visit(depth + 1, bundle);
        bundle.remove(bundle.size() - 1);
        if (stopped) {
          break;
        }
      }
    }

    private void evaluate(List<Section> bundle) throws CatalogAccessException {
      List<Diagnostic> issues = checkLinks(offering, bundle);
      List<SelectedSection> keys =
          bundle.stream()
              .map(section -> new SelectedSection(offering.id(), section.name()))
              .toList();
      Set<SelectedSection> together = new LinkedHashSet<>(selected);
      together.addAll(keys);
      for (SectionOverlapResult checked : overlaps.check(keys, List.copyOf(together))) {
        if (checked.incomplete()) {
          issues.add(new Diagnostic(Reason.TIMES_UNKNOWN, checked.candidate().sectionName()));
        }
        for (SectionOverlapResult.Conflict conflict : checked.conflicts()) {
          issues.add(
              new Diagnostic(
                  conflict.confirmed() ? Reason.OVERLAP : Reason.POSSIBLE_OVERLAP,
                  checked.candidate().sectionName(),
                  conflict.existingCourseCode(),
                  conflict.existingSection().sectionName()));
        }
      }
      if (offering.cancelled() == StatusFlag.UNKNOWN
          || bundle.stream().anyMatch(section -> section.cancelled() == StatusFlag.UNKNOWN)) {
        issues.add(new Diagnostic(Reason.REQUIREMENTS_UNKNOWN, "Cancellation status"));
      }
      boolean rejected =
          issues.stream()
              .anyMatch(issue ->
                  issue.reason() == Reason.OVERLAP || issue.reason() == Reason.INCOMPATIBLE_LINK);
      if (issues.isEmpty()) {
        if (fits.size() < MAX_SUGGESTIONS) {
          fits.add(keys);
        } else {
          // The eleventh fit proves that the displayed list is a subset, not an exhaustive list.
          stopped = true;
        }
      } else {
        uncertain |= !rejected;
        // Keep explanations bounded even if a catalogue produces thousands of rejected choices.
        issues.stream()
            .limit(8)
            .forEach(issue -> {
              if (diagnostics.size() < 12) {
                diagnostics.add(issue);
              }
            });
      }
    }
  }

  // Links to the same teaching method are alternatives. Constraints in both directions apply.
  private static List<Diagnostic> checkLinks(CourseOffering offering, List<Section> bundle) {
    List<Diagnostic> issues = new ArrayList<>();
    for (Section source : bundle) {
      Set<String> methods = new LinkedHashSet<>();
      for (LinkedSection link : source.linkedSections()) {
        methods.add(link.teachingMethod());
        String target = link.teachingMethod() + link.sectionNumber();
        if (offering.findSection(target).isEmpty()) {
          issues.add(new Diagnostic(Reason.LINK_UNKNOWN, source.name(), "", target));
        }
      }
      for (String method : methods) {
        boolean unresolvedTarget =
            source.linkedSections().stream()
                .filter(link -> link.teachingMethod().equals(method))
                .anyMatch(link ->
                    offering.findSection(link.teachingMethod() + link.sectionNumber()).isEmpty());
        if (unresolvedTarget) {
          continue;
        }
        List<Section> targets =
            bundle.stream().filter(s -> s.teachingMethod().equals(method)).toList();
        if (targets.isEmpty()) {
          issues.add(new Diagnostic(Reason.LINK_UNKNOWN, source.name(), "", method));
        } else if (targets.stream()
            .noneMatch(target ->
                source.linkedSections().stream()
                    .anyMatch(link ->
                        (link.teachingMethod() + link.sectionNumber()).equals(target.name())))) {
          issues.add(
              new Diagnostic(Reason.INCOMPATIBLE_LINK, source.name(), "", targets.get(0).name()));
        }
      }
    }
    return issues;
  }
}
