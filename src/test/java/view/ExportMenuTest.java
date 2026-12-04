package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dataaccess.calendar.IcsCalendarWriter;
import dataaccess.plan.JsonPlanFileDataAccess;
import domain.CourseOffering;
import domain.MeetingTime;
import domain.Section;
import domain.StatusFlag;
import domain.Timetable;
import interfaceadapter.exportplan.ExportPlanController;
import interfaceadapter.exportplan.ExportPlanPresenter;
import interfaceadapter.openplan.OpenPlanController;
import interfaceadapter.openplan.OpenPlanPresenter;
import interfaceadapter.saveplan.SavePlanController;
import interfaceadapter.saveplan.SavePlanPresenter;
import interfaceadapter.viewtimetable.TimetableViewModel;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import usecase.exportplan.ExportPlanInteractor;
import usecase.exportplan.TermDates;
import usecase.openplan.OpenPlanInteractor;
import usecase.plan.CatalogueScopeLookup;
import usecase.saveplan.SavePlanInteractor;

class ExportMenuTest {
  @TempDir
  Path folder;

  @Test
  void exportItemWritesAnIcsFileAndRedraws() throws Exception {
    Section lecture = new Section("LEC0101", "LEC", StatusFlag.NO, StatusFlag.NO,
        List.of(new MeetingTime(DayOfWeek.MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0),
            "20269", "BA 1130", "WEEKLY", "")), List.of());
    CourseOffering csc207 = new CourseOffering("csc207", "CSC207H1", "Software Design",
        "St. George", List.of("20269"), "F", StatusFlag.NO, List.of(lecture));
    TermDates fall =
        new TermDates(LocalDate.of(2026, 9, 8), LocalDate.of(2026, 12, 7), List.of());
    File file = PlanMenuBar.withExtension(folder.resolve("fall").toFile(), "ics");

    SwingUtilities.invokeAndWait(() -> {
      Timetable timetable = new Timetable();
      TimetableViewModel model = new TimetableViewModel();
      JsonPlanFileDataAccess files = new JsonPlanFileDataAccess();
      AtomicInteger refreshes = new AtomicInteger();
      PlanMenuBar menu = new PlanMenuBar(
          new SavePlanController(new SavePlanInteractor(timetable, files,
              id -> Optional.empty(), CatalogueScopeLookup.none(),
              new SavePlanPresenter(model), Clock.systemUTC())),
          new OpenPlanController(new OpenPlanInteractor(timetable, files,
              saved -> Optional.empty(), new OpenPlanPresenter(model, ZoneOffset.UTC))),
          refreshes::incrementAndGet);
      ExportPlanController export = new ExportPlanController(new ExportPlanInteractor(
          timetable, id -> Optional.of(csc207), session -> Optional.of(fall),
          new IcsCalendarWriter(Clock.systemUTC()), new ExportPlanPresenter(model)));

      menu.addExport(export);
      timetable.addSection("csc207", "LEC0101");
      menu.export(export, file);

      assertEquals(4, menu.getMenu(0).getItemCount());
      assertEquals("Export to Calendar...", menu.getMenu(0).getItem(3).getText());
      assertEquals("Exported 1 class time to fall.ics. Import it into Google or Apple Calendar.",
          model.status());
      assertEquals(1, refreshes.get());
    });
    assertTrue(Files.readString(file.toPath()).contains("SUMMARY:CSC207H1 LEC0101"));
  }

  @Test
  void addsTheIcsExtensionOnlyWhenMissing() {
    assertEquals("a.ics", PlanMenuBar.withExtension(new File("a"), "ics").getName());
    assertEquals("b.ICS", PlanMenuBar.withExtension(new File("b.ICS"), "ics").getName());
  }
}
