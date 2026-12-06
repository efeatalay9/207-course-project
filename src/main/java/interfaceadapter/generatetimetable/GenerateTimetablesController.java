package interfaceadapter.generatetimetable;

import domain.Timetable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import usecase.generatetimetable.BasketCourse;
import usecase.generatetimetable.GenerateTimetablesInputBoundary;

/** Keeps the in-window basket and captures immutable inputs before starting background work. */
public final class GenerateTimetablesController {
  private final Timetable timetable;
  private final GenerateTimetablesInputBoundary generate;
  private final List<Entry> entries = new ArrayList<>();

  /** Connects the basket, active selections and generation input boundary. */
  public GenerateTimetablesController(
      Timetable timetable, GenerateTimetablesInputBoundary generate) {
    this.timetable = timetable;
    this.generate = generate;
  }

  /** Holds one editable basket row with its original offering identity. */
  public record Entry(String id, String label, List<String> methods) {
    /** Keeps component selections independent of the UI controls. */
    public Entry {
      methods = List.copyOf(methods);
    }

    @Override
    public String toString() {
      return label + " · " + String.join(" + ", methods);
    }
  }

  /** Adds an offering or updates its component choices in the same position. */
  public void put(Entry entry) {
    for (int i = 0; i < entries.size(); i++) {
      if (entries.get(i).id().equals(entry.id())) {
        entries.set(i, entry);
        return;
      }
    }
    entries.add(entry);
  }

  /** Removes the selected offering from the basket. */
  public void remove(String id) {
    entries.removeIf(entry -> entry.id().equals(id));
  }

  /** Returns a snapshot for the basket display. */
  public List<Entry> entries() {
    return List.copyOf(entries);
  }

  /** Captures the same request state for generating and validating a later choice. */
  public List<BasketCourse> basket() {
    return entries.stream().map(entry -> new BasketCourse(entry.id(), entry.methods())).toList();
  }

  /** Captures on the UI thread and returns a task with its own independent result presenter. */
  public Supplier<GenerateTimetablesPresenter> prepareSearch() {
    var courses = basket();
    var baseline = timetable.selections();
    return () -> {
      var presenter = new GenerateTimetablesPresenter();
      generate.execute(courses, baseline, presenter);
      return presenter;
    };
  }
}
