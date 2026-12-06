# Running and verifying the timetable

Use a full JDK 17 and run commands at the root of the checkout. The Maven wrapper uses the project-local dependency cache. An initial build may need internet even for an offline catalogue. On macOS the **Run Course Search**, **Run Course Fit Demo** and **Run Tests** launchers run the corresponding workflows in Terminal. [Launch options](../README.md#how-to-run)

## Measured build

The verification run on December 5, 2026 used JDK 17.0.15 and the final revision of PR #50, `be61ffd`. The merge commit on `main`, `6aecece`, contains identical files. Leon’s earlier review at `6729ea5` recorded 393 passing tests on JDK 21. The presenter change added six tests covering how the app applies a selected timetable and presents generation results. [Merged PR #50](https://github.com/efeatalay9/207-course-project/pull/50) · [Leon’s review](https://github.com/efeatalay9/207-course-project/pull/50#pullrequestreview-6208021205)

| Check | Recorded result |
| --- | --- |
| Maven `verify`, JUnit and packaged JAR | **399 passed**, zero failures, errors or skips. Includes the compiled package dependency check. |
| Maven Checkstyle in strict mode | **0 violations**. Production and test sources are both included. |
| JaCoCo Entity line coverage (`domain`) | **235/235** lines. |
| JaCoCo Use Case line coverage (all `usecase` packages) | **1,525/1,525** lines. These counts measure executed lines. Assertions and alternate scenarios provide separate evidence of behaviour. |
| Spotless formatting check, invoked separately | **68 of 284** Java files differ from the configured formatter. All ten Java files touched for the review pass Spotless. |
| Live Java gateway, checked separately at `6729ea5` | Three sessions and eight divisions. Fall 2026 Arts & Science CSC108H1 returned one offering with ten sections. |

Maven verified and packaged the catalogue lookup fix on December 6 using JDK 17.0.15. All 399 tests passed, including the compiled dependency check. The run reproduced the Entity and Use Case coverage above, and Checkstyle reported zero violations with the default settings. [Tested revision](https://github.com/efeatalay9/207-course-project/commit/ff7d579407c0222342840b7ae982942a21317092)

## Style and coverage work

Before PR #50 merged, `main` at `2671a13` had **1,071 Checkstyle violations** (440 in production code and 631 in tests). Spotless flagged **128 of 253** Java files. Both revisions used the same Maven rules. Efe Atalay’s cleanup commit in PR #50 reformatted production and test sources and fixed Checkstyle violations. [Style cleanup commit](https://github.com/efeatalay9/207-course-project/commit/16aa27eabce6ac361b861e57c35e3bb7732e4134)

Checkstyle enforces rules such as naming and indentation. Spotless also checks the exact layout produced by the configured formatter, including line breaks.

```sh
./test.sh
MAVEN_USER_HOME=.mvn/user-home ./mvnw -B -ntp \
  -Dcheckstyle.failOnViolation=true -Djacoco.append=false \
  org.jacoco:jacoco-maven-plugin:0.8.12:prepare-agent verify \
  org.jacoco:jacoco-maven-plugin:0.8.12:report
```

Set `JAVA_HOME` to the full JDK 17 installation when multiple JDKs are installed. The build writes JUnit results under `target/surefire-reports`, the style result to `target/checkstyle-result.xml` and the coverage report to `target/site/jacoco/index.html` and `jacoco.xml`. Sum each package’s **LINE** counter under `domain` and `usecase/` for the two course milestones. Use a fresh execution file when rerunning against a different revision. The POM binds Checkstyle to `validate` with non-blocking violations by default. The strict override above makes violations fail the run. Spotless can be checked separately with `./mvnw spotless:check`. [Maven configuration](../pom.xml) · [Course-style rules](../checkstyle/google_checks.xml) · [Review guidance](code-review.md)

## Repeatable acceptance checks

Use unique filenames in a temporary folder for manual save/open and export. The course-code examples in the fit and overlap fixtures are fictional. The archive examples below use the September 5 data. Fixtures and screenshots make the demo repeatable. The live query above verifies the external API call.

| Action | Setup and what to observe |
| --- | --- |
| Search and inspect | Live desktop, Fall 2026, Arts & Science, CSC108H1. Code completion starts after three characters. Opening details reuses the exact offering from the search. If the live catalogue is unavailable, the app gives a service error. |
| Individual Add and Remove | In the offline build add a section twice. It appears once. Remove it from the selected list and verify the grid refresh. For a published link restriction, add Fall CHM327H1 LEC0101 and try to add PRA0201. |
| Course fit and exact-combination add | Start `./run.sh --catalog examples/fit-courses.json`. Keep CSC108H1 LEC0101, search CSC148H1, enable **Fits My Timetable** and select LEC0101 + TUT0301. Show the pair, then add it. For the no-fit case, start again with only the original CSC108 lecture and search CSC207H1. Try MAT137Y1 on an empty grid for **Needs review**. [Full fit walkthrough](uc05-course-fit.md) |
| Prerequisites | Offline, select Fall CSC207H1. Enter `CSC148H1, 60` → **Prerequisites met**. With only `CSC148H1, 59` and **complete history** → **Requirement missing**. With the same 59 and **partial history** → **Needs review**. This three-way boundary was checked against the packaged rules. |
| Walking time | Offline, add Fall CSC108H1 LEC0101 and ECO438H1 LEC0101. The packaged use case returned Monday MP to OI, **11 min / 1,086 m** with **10 min** available. Removing a section clears the transition. |
| Generate, compare and apply | Start offline with an empty grid. Add Fall ACT240H1 (LEC + TUT) and CHM327H1 (LEC + PRA) to the basket. The packaged generator exhausted **10 combinations, five without confirmed clashes**. The CHM Friday practical overlaps an ACT tutorial. Browse, inspect the conflicting pair and apply the option you actually selected. |
| Save and Open | Save the applied weekly plan, **close the app**, relaunch in the same catalogue mode, open the file and compare the exact section labels. Try an unsupported version and confirm the current plan survives. |
| Replacement and undo | Pick a selected section with multiple sections of the same type. Request alternatives, inspect the timing warnings and select a row before confirming. Make an unrelated edit, then undo the swap. [Availability example](https://github.com/efeatalay9/207-course-project/issues/46) |
| Calendar export | Export the applied fall timetable to `.ics`. Check a meeting’s local time, weekday, first/last class and listed breaks. Check the reported skipped sections. [Date and recurrence limitations](https://github.com/efeatalay9/207-course-project/issues/48) |

## Non-blocking overlap warnings

Run `./run.sh --catalog examples/overlap-courses.json`. Add CSC108H1 LEC0101, then search for CSC148H1. TUT0101 overlaps the existing lecture. PRA0101 begins when the lecture ends. Add the tutorial deliberately and inspect both grid blocks. Remove it and check that the warning disappears. [Overlap interaction tests](../src/test/java/view/OverlapWarningsTest.java)

## How to inspect the tests

A use-case test supplies a small catalogue or route gateway and a presenter that records the response. The assertions check the response and any change to the timetable. The gateway tests exercise parsing, scoped requests and file round-trips. The view tests exercise selected Swing controls. They support a separate rehearsal of the actual windows on the presentation laptop.

Start with [fit and unknown-data tests](../src/test/java/usecase/findfit), [prerequisite rules](../src/test/java/usecase/checkprerequisites), [walking transitions](../src/test/java/usecase/walkingtime), [generation limits and ranking](../src/test/java/usecase/generatetimetable/GenerateTimetablesInteractorTest.java), [application of a preview after later edits](../src/test/java/interfaceadapter/generatetimetable/PlanningFlowTest.java) and [reopening after a live-mode restart](../src/test/java/dataaccess/catalog/SavedPlanLiveRestartTest.java). The [direct tests for applying a generated timetable](../src/test/java/usecase/choosetimetable/ChooseTimetableInteractorTest.java) cover valid choices, invalid indices and changes to the basket or timetable after preview. All 18 production interactors have direct tests. Seventeen have a matching test class name, and `SectionOverlapCheckerTest` directly exercises the overlap interactor. `PlanningFlowTest` also checks the apply action through its controller and presenter. The [use-case code map](implementation-guide.md#use-case-code-map) connects each student workflow to these tests.
