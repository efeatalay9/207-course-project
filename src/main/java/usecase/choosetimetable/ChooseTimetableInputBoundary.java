package usecase.choosetimetable;

import java.util.List;
import usecase.generatetimetable.BasketCourse;
import usecase.generatetimetable.GeneratedTimetables;

/** Applies the student's choice from a particular set of generated timetables. */
public interface ChooseTimetableInputBoundary {
  /** Selects an option if the basket and the active timetable are still current. */
  void execute(
      GeneratedTimetables results,
      int index,
      List<BasketCourse> currentBasket,
      ChooseTimetableOutputBoundary output);
}
