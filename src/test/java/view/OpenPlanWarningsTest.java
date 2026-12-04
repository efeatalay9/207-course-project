package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dataaccess.catalog.InMemoryCourseCatalog;
import dataaccess.catalog.InMemoryOfferingLookup;
import dataaccess.catalog.JsonCatalogLoader;
import dataaccess.plan.CatalogueOfferingSource;
import dataaccess.plan.JsonPlanFileDataAccess;
import domain.CourseOffering;
import domain.SavedPlan;
import domain.SelectedSection;
import domain.Timetable;
import interfaceadapter.addsection.AddSectionController;
import interfaceadapter.addsection.AddSectionPresenter;
import interfaceadapter.openplan.OpenPlanController;
import interfaceadapter.openplan.OpenPlanPresenter;
import interfaceadapter.overlaps.CheckSectionOverlapsController;
import interfaceadapter.overlaps.CheckSectionOverlapsPresenter;
import interfaceadapter.removesection.RemoveSectionController;
import interfaceadapter.removesection.RemoveSectionPresenter;
import interfaceadapter.saveplan.SavePlanController;
import interfaceadapter.saveplan.SavePlanPresenter;
import interfaceadapter.searchcourses.SearchCoursesController;
import interfaceadapter.searchcourses.SearchCoursesPresenter;
import interfaceadapter.searchcourses.SearchCoursesViewModel;
import interfaceadapter.searchcourses.SearchCoursesViewModel.SectionChoice;
import interfaceadapter.viewtimetable.TimetableViewModel;
import interfaceadapter.viewtimetable.ViewTimetableController;
import interfaceadapter.viewtimetable.ViewTimetablePresenter;
import java.io.File;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import usecase.addsection.AddSectionInteractor;
import usecase.openplan.OpenPlanInteractor;
import usecase.overlaps.CheckSectionOverlapsInteractor;
import usecase.overlaps.SectionOverlapChecker;
import usecase.plan.CatalogueScopeLookup;
import usecase.removesection.RemoveSectionInteractor;
import usecase.saveplan.SavePlanInteractor;
import usecase.searchcourses.SearchCoursesInteractor;
import usecase.viewtimetable.ViewTimetableInteractor;

/** Opening a plan through the Plan menu must update the search candidates' overlap warnings. */
class OpenPlanWarningsTest {
  private static final Instant SAVED = Instant.parse("2026-12-03T20:00:00Z");

  @TempDir
  Path folder;

  private Timetable timetable;
  private SearchCoursesViewModel searchModel;
  private AddSectionController add;
  private PlanMenuBar menu;

  @Test
  void openingPlanThatOverlapsFlagsTheCandidate() throws Exception {
    File plan = write("csc108.json", new SelectedSection("overlap-CSC108H1", "LEC0101"));
    SwingUtilities.invokeAndWait(() -> {
      build(false);
      assertTrue(choice("TUT0101").warning().isEmpty(), "Nothing selected yet");

      menu.open(plan);

      assertTrue(choice("TUT0101").label().startsWith("[OVERLAP]"));
      assertTrue(choice("TUT0101").warning().contains("CSC108H1 LEC0101"));
      add.addSection("overlap-CSC148H1", "TUT0101");
      assertEquals(2, timetable.selections().size(), "Overlapping candidates stay addable");
    });
  }

  @Test
  void openingPlanWithoutTheConflictUpdatesTheOldFlag() throws Exception {
    File plan = write("pra.json", new SelectedSection("overlap-CSC148H1", "PRA0101"));
    SwingUtilities.invokeAndWait(() -> {
      build(true);
      assertTrue(choice("TUT0101").warning().contains("CSC108H1 LEC0101"));

      menu.open(plan);

      // The fixture's PRA0101 (10:00-11:00) itself touches TUT0101 (9:30-10:30), so the warning
      // is recomputed against the opened plan instead of keeping the old CSC108H1 reason.
      assertFalse(choice("TUT0101").warning().contains("CSC108H1"));
      assertTrue(choice("TUT0101").warning().contains("CSC148H1 PRA0101"));
      assertTrue(choice("PRA0101").warning().isEmpty(), "A section is not compared with itself");
    });
  }

  // Wires the same pieces as Main for the offline catalogue, with the candidates of CSC148H1.
  private void build(boolean startWithCsc108) {
    try {
      List<CourseOffering> offerings =
          new JsonCatalogLoader().load(Path.of("examples/overlap-courses.json"));
      InMemoryOfferingLookup lookup = new InMemoryOfferingLookup(offerings);
      final InMemoryCourseCatalog catalog = new InMemoryCourseCatalog(offerings);
      timetable = new Timetable();
      searchModel = new SearchCoursesViewModel();
      TimetableViewModel gridModel = new TimetableViewModel();
      CheckSectionOverlapsController warnings = new CheckSectionOverlapsController(
          new CheckSectionOverlapsInteractor(timetable, new SectionOverlapChecker(lookup),
              new CheckSectionOverlapsPresenter(searchModel)));
      add = new AddSectionController(
          new AddSectionInteractor(timetable, lookup, new AddSectionPresenter(gridModel)));
      WeeklyTimetablePanel panel = new WeeklyTimetablePanel(
          new ViewTimetableController(new ViewTimetableInteractor(
              timetable, lookup, new ViewTimetablePresenter(gridModel))),
          new RemoveSectionController(
              new RemoveSectionInteractor(timetable, new RemoveSectionPresenter(gridModel))),
          gridModel);
      panel.setOnSelectionsChanged(() -> warnings.check(searchModel.state().sectionChoices()));
      JsonPlanFileDataAccess files = new JsonPlanFileDataAccess();
      menu = new PlanMenuBar(
          new SavePlanController(new SavePlanInteractor(timetable, files, lookup,
              CatalogueScopeLookup.none(), new SavePlanPresenter(gridModel),
              Clock.systemUTC())),
          new OpenPlanController(new OpenPlanInteractor(timetable, files,
              new CatalogueOfferingSource(lookup, catalog),
              new OpenPlanPresenter(gridModel, ZoneOffset.UTC))),
          panel::selectionsReplaced);
      if (startWithCsc108) {
        add.addSection("overlap-CSC108H1", "LEC0101");
      }
      SearchCoursesController search = new SearchCoursesController(
          new SearchCoursesInteractor(catalog, new SearchCoursesPresenter(searchModel)));
      search.search("CSC148H1");
      warnings.check(searchModel.state().sectionChoices());
    } catch (Exception exception) {
      throw new IllegalStateException(exception);
    }
  }

  private File write(String name, SelectedSection... sections) throws Exception {
    File file = folder.resolve(name).toFile();
    new JsonPlanFileDataAccess().save(file.getPath(), SavedPlan.of(2, SAVED, List.of(sections)));
    return file;
  }

  private SectionChoice choice(String section) {
    return searchModel.state().sectionChoices().stream()
        .filter(item -> item.sectionName().equals(section))
        .findFirst()
        .orElseThrow();
  }
}
