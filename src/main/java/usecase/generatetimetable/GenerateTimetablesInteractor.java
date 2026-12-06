package usecase.generatetimetable;

import domain.CourseOffering;
import domain.Section;
import domain.SectionLinkage;
import domain.SelectedSection;
import domain.StatusFlag;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Set;
import usecase.common.CatalogAccessException;
import usecase.generatetimetable.TimetableOption.Slot;
import usecase.viewtimetable.OfferingLookup;

/** Picks one section of each requested component and keeps the best complete combinations. */
public final class GenerateTimetablesInteractor implements GenerateTimetablesInputBoundary {
  private final OfferingLookup catalogue;
  private final int nodeLimit;
  private final int resultLimit;

  /** Runs a bounded search suitable for the desktop planner. */
  public GenerateTimetablesInteractor(OfferingLookup catalogue) {
    this(catalogue, 50_000, 30);
  }

  GenerateTimetablesInteractor(OfferingLookup catalogue, int nodeLimit, int resultLimit) {
    this.catalogue = catalogue;
    this.nodeLimit = nodeLimit;
    this.resultLimit = resultLimit;
  }

  @Override
  public void execute(
      List<BasketCourse> basket,
      List<SelectedSection> current,
      GenerateTimetablesOutputBoundary output) {
    basket = List.copyOf(basket);
    current = List.copyOf(current);
    Search search = new Search();
    String message;
    try {
      message = prepare(basket, current, search);
    } catch (CatalogAccessException ex) {
      message = "The catalogue could not be read. Search for the courses again.";
    }
    boolean ready = message.isEmpty();
    if (ready) {
      search.visit(0);
      if (search.stopped) {
        message =
            search.best.isEmpty()
                ? "Search stopped before finding a complete option. A timetable may still exist."
                : "Search stopped early. Showing the best complete options found so far.";
      } else if (search.best.isEmpty()) {
        message =
            "No complete combination satisfies the selected components and published section"
                + " links.";
      } else {
        message = "Compared all " + search.examined + " complete combinations.";
      }
      if (!search.unverified.isEmpty()) {
        message +=
            " Check the published component requirements for "
                + String.join(", ", search.unverified)
                + ". These choices use the component types you selected.";
      }
    }
    output.present(
        new GeneratedTimetables(
            basket,
            current,
            search.best.stream().sorted(TimetableOption.BEST_FIRST).toList(),
            ready && !search.stopped,
            search.examined,
            message));
  }

  private String prepare(List<BasketCourse> basket, List<SelectedSection> current, Search search)
      throws CatalogAccessException {
    if (basket.isEmpty()) {
      return "Add at least one course to the basket.";
    }
    Set<String> ids = new HashSet<>();
    Set<String> codes = new HashSet<>();
    Set<String> commonSessions = null;
    for (BasketCourse chosen : basket) {
      CourseOffering offering = catalogue.findById(chosen.offeringId()).orElse(null);
      if (offering == null) {
        return "A basket offering is missing. Search for it again.";
      }
      if (!ids.add(offering.id()) || !codes.add(offering.code())) {
        return "Choose one offering per course.";
      }
      if (offering.cancelled() == StatusFlag.YES) {
        return offering.code() + " is cancelled.";
      }
      if (commonSessions == null) {
        commonSessions = new HashSet<>(offering.sessions());
      } else {
        commonSessions.retainAll(offering.sessions());
      }
      if (commonSessions.isEmpty()) {
        return "Choose offerings with a published session in common.";
      }
      String problem = addGroups(chosen, offering, search);
      if (!problem.isEmpty()) {
        return problem;
      }
    }
    for (SelectedSection key : current) {
      if (!ids.contains(key.offeringId())) {
        CourseOffering offering = catalogue.findById(key.offeringId()).orElse(null);
        Section section =
            offering == null ? null : offering.findSection(key.sectionName()).orElse(null);
        if (section == null) {
          return "An existing timetable section is missing from the catalogue: "
              + key.sectionName()
              + ".";
        }
        if (offering.cancelled() == StatusFlag.YES || section.cancelled() == StatusFlag.YES) {
          return offering.code()
              + " "
              + section.name()
              + " on your timetable is cancelled. Remove or replace it before generating.";
        }
        search.chosen.add(Slot.from(offering, section));
      }
    }
    return "";
  }

  private static String addGroups(BasketCourse course, CourseOffering offering, Search search) {
    Set<String> methods = new HashSet<>(course.methods());
    if (methods.isEmpty()
        || methods.size() != course.methods().size()
        || !methods.containsAll(offering.requirements().requiredMethods())) {
      return "Select the required component types for " + offering.code() + ".";
    }
    if (!offering.requirements().verified()) {
      search.unverified.add(offering.code());
    }
    for (String method : course.methods()) {
      List<Slot> choices =
          offering.sections().stream()
              .filter(s -> method.equals(s.teachingMethod()) && s.cancelled() != StatusFlag.YES)
              .filter(
                  s ->
                      s.linkedSections().stream()
                          .noneMatch(
                              link ->
                                  !methods.contains(link.teachingMethod())
                                      && offering
                                          .findSection(link.teachingMethod() + link.sectionNumber())
                                          .isPresent()))
              .sorted(Comparator.comparing(Section::name))
              .map(s -> Slot.from(offering, s))
              .toList();
      if (choices.isEmpty()) {
        return offering.code()
            + " has no usable "
            + method
            + " choice with these component types. Check its section links and cancellation"
            + " status.";
      }
      search.groups.add(choices);
    }
    return "";
  }

  // All mutable search state is local to this request, including its bounded result queue.
  private final class Search {
    private final List<List<Slot>> groups = new ArrayList<>();
    private final List<Slot> chosen = new ArrayList<>();
    private final List<String> unverified = new ArrayList<>();
    private final PriorityQueue<TimetableOption> best =
        new PriorityQueue<>(TimetableOption.BEST_FIRST.reversed());
    private int nodes;
    private int examined;
    private boolean stopped;

    private void visit(int depth) {
      if (depth == groups.size()) {
        var option = TimetableOption.measure(chosen, examined++);
        if (best.size() < resultLimit
            || TimetableOption.BEST_FIRST.compare(option, best.element()) < 0) {
          if (best.size() == resultLimit) {
            best.remove();
          }
          best.add(option);
        }
        return;
      }
      for (Slot slot : groups.get(depth)) {
        if (++nodes > nodeLimit || Thread.currentThread().isInterrupted()) {
          stopped = true;
          return;
        }
        boolean incompatible =
            chosen.stream()
                .anyMatch(
                    other ->
                        other.offering().id().equals(slot.offering().id())
                            && SectionLinkage.incompatible(
                                slot.offering(), other.section(), slot.section()));
        if (!incompatible) {
          chosen.add(slot);
          visit(depth + 1);
          chosen.remove(chosen.size() - 1);
          if (stopped) {
            return;
          }
        }
      }
    }
  }
}
