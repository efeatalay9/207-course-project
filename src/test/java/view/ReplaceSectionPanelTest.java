package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import domain.CourseOffering;
import domain.MeetingTime;
import domain.Section;
import domain.SelectedSection;
import domain.StatusFlag;
import domain.Timetable;
import interfaceadapter.replacesection.ApplyReplacementPresenter;
import interfaceadapter.replacesection.FindReplacementsPresenter;
import interfaceadapter.replacesection.ReplaceSectionController;
import interfaceadapter.replacesection.ReplaceSectionViewModel;
import interfaceadapter.viewtimetable.TimetableViewModel;
import interfaceadapter.viewtimetable.ViewTimetablePresenter;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import usecase.overlaps.SectionOverlapChecker;
import usecase.replacesection.ApplyReplacementInteractor;
import usecase.replacesection.FindReplacementsInteractor;
import usecase.viewtimetable.OfferingLookup;
import usecase.viewtimetable.ViewTimetableInteractor;
import usecase.viewtimetable.ViewTimetableRequest;

class ReplaceSectionPanelTest {
  private static MeetingTime weekly(DayOfWeek day, int start, int end) {
    return new MeetingTime(day, LocalTime.of(start, 0), LocalTime.of(end, 0), "20269", "",
        "WEEKLY", "ONCE_A_WEEK");
  }

  private static Section section(String name, MeetingTime meeting) {
    return new Section(name, name.substring(0, 3), StatusFlag.NO, StatusFlag.NO,
        List.of(meeting), List.of());
  }

  @Test
  void findsFittingTutorialAndReplacesTheFullOne() throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      Map<String, CourseOffering> catalogue = Map.of(
          "csc207", new CourseOffering("csc207", "CSC207H1", "Software Design", "St. George",
              List.of("20269"), "F", StatusFlag.NO, List.of(
                  section("TUT0101", weekly(DayOfWeek.MONDAY, 11, 12)),
                  section("TUT0102", weekly(DayOfWeek.MONDAY, 10, 11)),
                  section("TUT0103", weekly(DayOfWeek.THURSDAY, 13, 14)))),
          "mat137", new CourseOffering("mat137", "MAT137Y1", "Calculus", "St. George",
              List.of("20269"), "Y", StatusFlag.NO, List.of(
                  section("LEC0101", weekly(DayOfWeek.MONDAY, 10, 11)))));
      OfferingLookup lookup = id -> Optional.ofNullable(catalogue.get(id));
      Timetable timetable = new Timetable();
      timetable.addSection("csc207", "TUT0101");
      timetable.addSection("mat137", "LEC0101");
      SectionOverlapChecker checker = new SectionOverlapChecker(lookup);
      TimetableViewModel timetableModel = new TimetableViewModel();
      new ViewTimetableInteractor(timetable, lookup, checker,
          new ViewTimetablePresenter(timetableModel)).execute(new ViewTimetableRequest(""));

      ReplaceSectionViewModel model = new ReplaceSectionViewModel();
      ReplaceSectionController controller = new ReplaceSectionController(
          new FindReplacementsInteractor(timetable, lookup, checker,
              new FindReplacementsPresenter(model)),
          new ApplyReplacementInteractor(timetable, new ApplyReplacementPresenter(timetableModel)));
      AtomicInteger replaced = new AtomicInteger();
      ReplaceSectionPanel panel =
          new ReplaceSectionPanel(controller, model, timetableModel, replaced::incrementAndGet);

      panel.replaceWith(0);
      assertEquals(0, replaced.get());

      panel.chooseSection(0);
      panel.find();
      assertEquals("1 section fits in place of CSC207H1 TUT0101.", panel.headingText());
      assertEquals(2, panel.optionCount());
      assertTrue(panel.option(0).fits());
      assertEquals("TUT0103", panel.option(0).sectionName());
      assertFalse(panel.replaceEnabled(), "Nothing is chosen for the student");

      panel.selectOption(1);
      assertTrue(panel.replaceEnabled(), "A clashing section can still be chosen on purpose");
      panel.find();
      assertFalse(panel.replaceEnabled(), "A new search clears the old choice");

      panel.selectOption(0);
      assertTrue(panel.replaceEnabled());
      panel.replaceWith(0);
      assertEquals(1, replaced.get());
      assertEquals(List.of(new SelectedSection("mat137", "LEC0101"),
          new SelectedSection("csc207", "TUT0103")), timetable.selections());
    });
  }

  @Test
  void emptyTimetableAsksForSection() throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      Timetable timetable = new Timetable();
      ReplaceSectionViewModel model = new ReplaceSectionViewModel();
      ReplaceSectionController controller = new ReplaceSectionController(
          new FindReplacementsInteractor(timetable, id -> Optional.empty(),
              (c, s) -> List.of(), new FindReplacementsPresenter(model)),
          new ApplyReplacementInteractor(timetable,
              new ApplyReplacementPresenter(new TimetableViewModel())));
      ReplaceSectionPanel panel =
          new ReplaceSectionPanel(controller, model, new TimetableViewModel(), () -> {});

      panel.find();
      assertEquals("Choose a section from your timetable first.", panel.headingText());
      assertEquals(0, panel.optionCount());
    });
  }
}
