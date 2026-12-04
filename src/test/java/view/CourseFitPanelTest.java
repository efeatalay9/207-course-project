package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dataaccess.catalog.InMemoryOfferingLookup;
import dataaccess.catalog.JsonCatalogLoader;
import domain.Timetable;
import interfaceadapter.addcombination.AddCombinationController;
import interfaceadapter.addcombination.AddCombinationPresenter;
import interfaceadapter.findfit.FindFittingCoursesController;
import interfaceadapter.findfit.FindFittingCoursesPresenter;
import interfaceadapter.findfit.FindFittingCoursesViewModel;
import interfaceadapter.viewtimetable.TimetableViewModel;
import java.awt.Component;
import java.awt.Container;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import usecase.addcombination.AddCombinationInteractor;
import usecase.findfit.FindFittingCoursesInteractor;
import usecase.findfit.LinkedCourseFitChecker;
import usecase.overlaps.SectionOverlapChecker;

class CourseFitPanelTest {
  @Test
  void actualControlsShowRecommendationsWithoutAddingAndRefreshAfterPlanChanges() throws Exception {
    InMemoryOfferingLookup lookup =
        new InMemoryOfferingLookup(
            new JsonCatalogLoader().load(Path.of("examples/fit-courses.json")));
    Timetable timetable = new Timetable();
    FindFittingCoursesViewModel model = new FindFittingCoursesViewModel();
    AtomicReference<String> located = new AtomicReference<>();
    CourseFitPanel[] panel = new CourseFitPanel[1];
    SwingUtilities.invokeAndWait(() -> {
      timetable.addSection("fit-CSC108H1", "LEC0101");
      panel[0] =
          new CourseFitPanel(
              new FindFittingCoursesController(
                  timetable,
                  new FindFittingCoursesInteractor(
                      lookup, new LinkedCourseFitChecker(new SectionOverlapChecker(lookup))),
                  new FindFittingCoursesPresenter(model)),
              model,
              (id, section) -> located.set(id + ":" + section));
      panel[0].refresh(List.of("fit-CSC148H1"));
      find(panel[0], JCheckBox.class).get(0).doClick();
    });
    awaitText(panel[0], "Fits your current timetable");
    SwingUtilities.invokeAndWait(() -> {
      JButton tutorial =
          find(panel[0], JButton.class).stream()
              .filter(button -> button.getText().startsWith("Show TUT0201"))
              .findFirst()
              .orElseThrow();
      tutorial.doClick();
      assertEquals("fit-CSC148H1:TUT0201", located.get());
      assertEquals(1, timetable.selections().size(), "Showing a suggestion must not add it");
      panel[0].refresh(List.of("fit-CSC207H1"));
    });
    awaitText(panel[0], "No fitting combination");
    SwingUtilities.invokeAndWait(() -> {
      timetable.removeSection("fit-CSC108H1", "LEC0101");
      panel[0].refresh(List.of("fit-CSC207H1"));
    });
    awaitText(panel[0], "Fits your current timetable");
    SwingUtilities.invokeAndWait(() -> {
      panel[0].refresh(List.of("fit-MAT137Y1"));
    });
    awaitText(panel[0], "Needs review");
    SwingUtilities.invokeAndWait(() -> {
      find(panel[0], JCheckBox.class).get(0).doClick();
      assertTrue(
          find(panel[0], JButton.class).stream()
              .noneMatch(button -> button.getText().startsWith("Show ")),
          "Disabling clears all suggested actions");
      assertFalse(
          find(panel[0], JButton.class).stream()
              .filter(button -> button.getText().equals("Check again"))
              .findFirst()
              .orElseThrow()
              .isEnabled());
    });
  }

  @Test
  void choosesTheSecondPairAndAddsItDirectlyFromTheMenu() throws Exception {
    InMemoryOfferingLookup lookup =
        new InMemoryOfferingLookup(
            new JsonCatalogLoader().load(Path.of("examples/fit-courses.json")));
    Timetable timetable = new Timetable();
    TimetableViewModel gridModel = new TimetableViewModel();
    FindFittingCoursesViewModel model = new FindFittingCoursesViewModel();
    LinkedCourseFitChecker checker = new LinkedCourseFitChecker(new SectionOverlapChecker(lookup));
    CourseFitPanel[] panel = new CourseFitPanel[1];
    java.util.concurrent.atomic.AtomicInteger refreshed =
        new java.util.concurrent.atomic.AtomicInteger();
    SwingUtilities.invokeAndWait(() -> {
      timetable.addSection("fit-CSC108H1", "LEC0101");
      panel[0] =
          new CourseFitPanel(
              new FindFittingCoursesController(
                  timetable,
                  new FindFittingCoursesInteractor(lookup, checker),
                  new FindFittingCoursesPresenter(model)),
              model,
              (id, section) -> {},
              new AddCombinationController(
                  new AddCombinationInteractor(
                      timetable, lookup, checker, new AddCombinationPresenter(model, gridModel))),
              () -> {
                refreshed.incrementAndGet();
                panel[0].refresh(List.of("fit-CSC148H1"));
              });
      panel[0].refresh(List.of("fit-CSC148H1"));
      find(panel[0], JCheckBox.class).get(0).doClick();
    });
    awaitText(panel[0], "2 combinations");
    SwingUtilities.invokeAndWait(() -> {
      JComboBox<?> choices = find(panel[0], JComboBox.class).get(0);
      assertEquals(2, choices.getItemCount());
      choices.setSelectedIndex(1);
      assertEquals(1, timetable.selections().size(), "Browsing must not add anything");
      assertTrue(
          find(panel[0], JButton.class).stream()
              .anyMatch(button -> button.getText().equals("Show TUT0301")));
      find(panel[0], JButton.class).stream()
          .filter(button -> button.getText().equals("Add this combination"))
          .findFirst()
          .orElseThrow()
          .doClick();
      assertTrue(timetable.contains("fit-CSC108H1", "LEC0101"));
      assertTrue(timetable.contains("fit-CSC148H1", "LEC0101"));
      assertTrue(timetable.contains("fit-CSC148H1", "TUT0301"));
      assertFalse(timetable.contains("fit-CSC148H1", "TUT0201"));
      assertEquals(3, timetable.selections().size());
      assertEquals(1, refreshed.get());
      assertTrue(gridModel.status().contains("Added 2"));
    });
    awaitText(panel[0], "1 combination");
  }

  private void awaitText(Container panel, String text) throws Exception {
    long deadline = System.nanoTime() + 5_000_000_000L;
    boolean[] found = {false};
    while (!found[0] && System.nanoTime() < deadline) {
      SwingUtilities.invokeAndWait(() ->
          found[0] =
              find(panel, JLabel.class).stream().anyMatch(label -> label.getText().contains(text)));
      if (!found[0]) {
        Thread.sleep(20);
      }
    }
    assertTrue(found[0], "Expected visible text: " + text);
  }

  private <T extends Component> List<T> find(Container root, Class<T> type) {
    List<T> matches = new ArrayList<>();
    for (Component component : root.getComponents()) {
      if (type.isInstance(component)) {
        matches.add(type.cast(component));
      }
      if (component instanceof Container container) {
        matches.addAll(find(container, type));
      }
    }
    return matches;
  }
}
