package usecase.addcombination;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dataaccess.catalog.InMemoryOfferingLookup;
import dataaccess.catalog.JsonCatalogLoader;
import domain.CourseOffering;
import domain.SelectedSection;
import domain.Timetable;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import usecase.addcombination.AddCombinationResponse.Outcome;
import usecase.common.CatalogAccessException;
import usecase.findfit.LinkedCourseFitChecker;
import usecase.overlaps.SectionOverlapChecker;
import usecase.viewtimetable.OfferingLookup;

class AddCombinationInteractorTest {
  private final Timetable timetable = new Timetable();
  private final AtomicReference<AddCombinationResponse> result = new AtomicReference<>();

  @Test
  void addsTheExactAlternativeTogetherPreservesOtherCoursesAndIsIdempotent() throws Exception {
    AddCombinationInteractor interactor = interactor(lookup());
    timetable.addSection("fit-CSC108H1", "LEC0101");
    AddCombinationRequest request = choice("LEC0101", "TUT0301");
    interactor.execute(request);
    assertEquals(new AddCombinationResponse(Outcome.ADDED, 2), result.get());
    assertEquals(
        List.of(
            new SelectedSection("fit-CSC108H1", "LEC0101"),
            new SelectedSection("fit-CSC148H1", "LEC0101"),
            new SelectedSection("fit-CSC148H1", "TUT0301")),
        timetable.selections());
    interactor.execute(request);
    assertEquals(new AddCombinationResponse(Outcome.ALREADY_SELECTED, 0), result.get());
    assertEquals(3, timetable.selections().size());
  }

  @Test
  void fillsAnExistingLectureWithoutDuplicatingOrReplacingIt() throws Exception {
    timetable.addSection("fit-CSC148H1", "LEC0101");
    interactor(lookup()).execute(choice("LEC0101", "TUT0201"));
    assertEquals(new AddCombinationResponse(Outcome.ADDED, 1), result.get());
    assertEquals(2, timetable.selections().size());
  }

  @Test
  void changedTimetableRejectsTheRequestedPairInsteadOfChoosingAnother() throws Exception {
    timetable.addSection("fit-CSC108H1", "LEC0101");
    List<SelectedSection> before = timetable.selections();
    interactor(lookup()).execute(choice("LEC0101", "TUT0101"));
    assertEquals(Outcome.NO_LONGER_FITS, result.get().outcome());
    assertEquals(before, timetable.selections());
  }

  @Test
  void incompatibleExistingTutorialIsNeverReplaced() throws Exception {
    timetable.addSection("fit-CSC148H1", "TUT0201");
    List<SelectedSection> before = timetable.selections();
    interactor(lookup()).execute(choice("LEC0101", "TUT0301"));
    assertEquals(Outcome.NO_LONGER_FITS, result.get().outcome());
    assertEquals(before, timetable.selections());
  }

  @Test
  void rejectsPartialMalformedAndCrossOfferingChoicesBeforeAddingAnything() throws Exception {
    AddCombinationInteractor interactor = interactor(lookup());
    for (AddCombinationRequest request :
        java.util.Arrays.asList(
            null,
            choice(),
            choice("LEC0101"),
            choice("LEC0101", "missing"),
            choice("LEC0101", "LEC0101"),
            choice(" "),
            new AddCombinationRequest(List.of(new SelectedSection("", "LEC0101"))),
            new AddCombinationRequest(
                List.of(
                    new SelectedSection("fit-CSC148H1", "LEC0101"),
                    new SelectedSection("fit-CSC108H1", "LEC0101"))))) {
      interactor.execute(request);
      assertEquals(Outcome.INVALID_COMBINATION, result.get().outcome());
      assertTrue(timetable.selections().isEmpty());
    }
  }

  @Test
  void missingAndFailedCatalogueLookupsLeaveCurrentTimetableUntouched() {
    timetable.addSection("existing", "LEC0101");
    for (OfferingLookup lookup :
        List.<OfferingLookup>of(
            id -> Optional.empty(),
            id -> {
              throw new CatalogAccessException("offline", null);
            })) {
      interactor(lookup).execute(choice("LEC0101", "TUT0201"));
      assertEquals(Outcome.CATALOGUE_UNAVAILABLE, result.get().outcome());
      assertEquals(List.of(new SelectedSection("existing", "LEC0101")), timetable.selections());
    }
  }

  @Test
  void unknownRulesOrTimesAreNotAddedAsVerifiedCombinations() throws Exception {
    for (String id : List.of("fit-MAT137Y1", "fit-CSC209H1")) {
      interactor(lookup())
          .execute(
              new AddCombinationRequest(
                  List.of(new SelectedSection(id, "LEC0101"), new SelectedSection(id, "TUT0101"))));
      assertEquals(Outcome.NO_LONGER_FITS, result.get().outcome());
      assertTrue(timetable.selections().isEmpty());
    }
  }

  private AddCombinationInteractor interactor(OfferingLookup lookup) {
    return new AddCombinationInteractor(
        timetable,
        lookup,
        new LinkedCourseFitChecker(new SectionOverlapChecker(lookup)),
        result::set);
  }

  private InMemoryOfferingLookup lookup() throws Exception {
    List<CourseOffering> catalog =
        new JsonCatalogLoader().load(Path.of("examples/fit-courses.json"));
    return new InMemoryOfferingLookup(catalog);
  }

  private AddCombinationRequest choice(String... names) {
    return new AddCombinationRequest(
        java.util.Arrays.stream(names)
            .map(name -> new SelectedSection("fit-CSC148H1", name))
            .toList());
  }
}
