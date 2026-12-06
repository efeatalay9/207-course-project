package usecase.generatetimetable;

import domain.SelectedSection;
import java.util.List;

/** Generates choices against immutable snapshots of the basket and the active timetable. */
public interface GenerateTimetablesInputBoundary {
  /** Returns alternatives without editing the active timetable. */
  void execute(
      List<BasketCourse> basket,
      List<SelectedSection> current,
      GenerateTimetablesOutputBoundary output);
}
