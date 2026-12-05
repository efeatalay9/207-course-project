package view;

import static org.junit.jupiter.api.Assertions.assertEquals;

import domain.CourseOffering;
import domain.MeetingTime;
import domain.Section;
import domain.StatusFlag;
import domain.Timetable;
import domain.WalkingRoute;
import interfaceadapter.addsection.AddSectionController;
import interfaceadapter.addsection.AddSectionPresenter;
import interfaceadapter.removesection.RemoveSectionController;
import interfaceadapter.removesection.RemoveSectionPresenter;
import interfaceadapter.viewtimetable.TimetableViewModel;
import interfaceadapter.viewtimetable.ViewTimetableController;
import interfaceadapter.viewtimetable.ViewTimetablePresenter;
import interfaceadapter.walkingtime.CheckWalkingTimeController;
import interfaceadapter.walkingtime.CheckWalkingTimePresenter;
import interfaceadapter.walkingtime.WalkingTimeViewModel;
import java.awt.BorderLayout;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import usecase.addsection.AddSectionInteractor;
import usecase.removesection.RemoveSectionInteractor;
import usecase.viewtimetable.OfferingLookup;
import usecase.viewtimetable.ViewTimetableInteractor;
import usecase.walkingtime.CheckWalkingTimeInteractor;
import usecase.walkingtime.TenMinuteStartAllowance;

class WeeklyTimetablePanelTest {
  @Test
  void refreshingAfterAddShowsTheMeetingAndPreservesActionFeedback() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          Timetable timetable = new Timetable();
          TimetableViewModel model = new TimetableViewModel();
          OfferingLookup lookup =
              id -> id.equals("fall") ? Optional.of(offering()) : Optional.empty();
          AddSectionController addController =
              new AddSectionController(
                  new AddSectionInteractor(timetable, lookup, new AddSectionPresenter(model)));
          ViewTimetableController viewController =
              new ViewTimetableController(
                  new ViewTimetableInteractor(
                      timetable, lookup, new ViewTimetablePresenter(model)));
          RemoveSectionController removeController =
              new RemoveSectionController(
                  new RemoveSectionInteractor(timetable, new RemoveSectionPresenter(model)));
          WeeklyTimetablePanel panel =
              new WeeklyTimetablePanel(viewController, removeController, model);
          BorderLayout layout = (BorderLayout) panel.getLayout();
          JLabel status = (JLabel) layout.getLayoutComponent(BorderLayout.SOUTH);

          addController.addSection("fall", "LEC0101");
          panel.refresh();
          assertEquals("Added CSC108H1 LEC0101 to your timetable.", status.getText());
          assertEquals(1, model.state().blocks().size());

          addController.addSection("fall", "LEC0101");
          panel.refresh();
          assertEquals("CSC108H1 LEC0101 is already in your timetable.", status.getText());
          assertEquals(1, model.state().sections().size());

          addController.addSection("missing", "LEC0101");
          panel.refresh();
          assertEquals(
              "That section is no longer in the catalogue. Search again to refresh it.",
              status.getText());
          assertEquals(1, model.state().blocks().size());
        });
  }

  @Test
  void walkingTimesFollowTimetableChanges() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          Timetable timetable = new Timetable();
          TimetableViewModel model = new TimetableViewModel();
          OfferingLookup lookup =
              id ->
                  switch (id) {
                    case "fall" -> Optional.of(offering());
                    case "next" -> Optional.of(offering("next", "MAT137Y1", 11, "MP 102"));
                    default -> Optional.empty();
                  };
          AddSectionController addController =
              new AddSectionController(
                  new AddSectionInteractor(timetable, lookup, new AddSectionPresenter(model)));
          WeeklyTimetablePanel panel =
              new WeeklyTimetablePanel(
                  new ViewTimetableController(
                      new ViewTimetableInteractor(
                          timetable, lookup, new ViewTimetablePresenter(model))),
                  new RemoveSectionController(
                      new RemoveSectionInteractor(timetable, new RemoveSectionPresenter(model))),
                  model);
          WalkingTimeViewModel walkingModel = new WalkingTimeViewModel();
          panel.showWalkingTimes(
              new WalkingTimePanel(
                  new CheckWalkingTimeController(
                      new CheckWalkingTimeInteractor(
                          timetable,
                          lookup,
                          (from, to) -> Optional.of(new WalkingRoute(from, to, 9, 720)),
                          new TenMinuteStartAllowance(),
                          new CheckWalkingTimePresenter(walkingModel))),
                  walkingModel));
          assertEquals(
              "No back-to-back classes on the same day, so there is nothing to walk.",
              walkingModel.state().summary());

          addController.addSection("fall", "LEC0101");
          addController.addSection("next", "LEC0101");
          panel.refresh();
          assertEquals("1 walk between classes", walkingModel.state().summary());
          assertEquals(
              "9 min walk, 720 m, 10 min available", walkingModel.state().rows().get(0).detail());
        });
  }

  private static CourseOffering offering() {
    return offering("fall", "CSC108H1", 10, "BA");
  }

  private static CourseOffering offering(String id, String code, int hour, String location) {
    MeetingTime meeting =
        new MeetingTime(
            DayOfWeek.MONDAY,
            LocalTime.of(hour, 0),
            LocalTime.of(hour + 1, 0),
            "20269",
            location,
            "WEEKLY",
            "ONCE_A_WEEK");
    Section section =
        new Section("LEC0101", "LEC", StatusFlag.NO, StatusFlag.NO, List.of(meeting), List.of());
    return new CourseOffering(
        id,
        code,
        "Sample course",
        "St. George",
        List.of("20269"),
        "F",
        StatusFlag.NO,
        List.of(section));
  }
}
