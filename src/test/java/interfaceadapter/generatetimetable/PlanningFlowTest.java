package interfaceadapter.generatetimetable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dataaccess.catalog.InMemoryOfferingLookup;
import dataaccess.catalog.JsonCatalogLoader;
import domain.SelectedSection;
import domain.Timetable;
import interfaceadapter.choosetimetable.ChooseTimetableController;
import interfaceadapter.choosetimetable.ChooseTimetablePresenter.Feedback;
import interfaceadapter.generatetimetable.GenerateTimetablesController.Entry;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import usecase.choosetimetable.ChooseTimetableInteractor;
import usecase.generatetimetable.GenerateTimetablesInteractor;

class PlanningFlowTest {
  @Test
  void editsTheBasketPreviewsOptionsAndAppliesOnlyTheOptionChosen() throws Exception {
    var course = new JsonCatalogLoader().load(Path.of("examples/act240h1-fall-2026.json")).get(0);
    var grid = new Timetable();
    var controller =
        new GenerateTimetablesController(
            grid, new GenerateTimetablesInteractor(new InMemoryOfferingLookup(List.of(course))));
    var entry = new Entry(course.id(), "ACT240H1", List.of("LEC", "TUT"));
    controller.put(entry);
    controller.put(entry);
    assertEquals(1, controller.entries().size());
    var preview = controller.prepareSearch().get();
    assertEquals(5, preview.labels().size());
    assertTrue(preview.summary().contains("20–75"));
    assertTrue(preview.details(1).contains("ACT240H1"));
    assertEquals("", preview.details(-1));
    assertTrue(grid.selections().isEmpty());
    var choose = new ChooseTimetableController(new ChooseTimetableInteractor(grid), controller);
    assertEquals(new Feedback(false, "Select a generated timetable first."), choose.apply(null, 0));
    assertFalse(choose.apply(preview, 50).applied());
    var expected = preview.result().options().get(3).selections();
    assertEquals(new Feedback(true, "Applied the selected timetable."), choose.apply(preview, 3));
    assertEquals(expected, grid.selections());
    assertFalse(choose.apply(preview, 4).applied());
  }

  @Test
  void preservesEditsMadeDuringSearchOrAfterPreview() throws Exception {
    var course = new JsonCatalogLoader().load(Path.of("examples/act240h1-fall-2026.json")).get(0);
    var grid = new Timetable();
    var controller =
        new GenerateTimetablesController(
            grid, new GenerateTimetablesInteractor(new InMemoryOfferingLookup(List.of(course))));
    controller.put(new Entry(course.id(), "ACT240H1", List.of("LEC", "TUT")));
    var choose = new ChooseTimetableController(new ChooseTimetableInteractor(grid), controller);
    var task = controller.prepareSearch();
    grid.addSection(course.id(), "LEC0101");
    assertEquals(
        new Feedback(
            false, "Your basket or timetable has changed. Generate again to keep your edits."),
        choose.apply(task.get(), 0));
    var preview = controller.prepareSearch().get();
    controller.remove(course.id());
    assertFalse(choose.apply(preview, 0).applied());
    assertEquals(List.of(new SelectedSection(course.id(), "LEC0101")), grid.selections());
  }
}
