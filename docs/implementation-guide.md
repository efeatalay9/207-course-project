# Implementation guide

Start with the [student-facing specification](project-specification.md) to identify the action. This guide explains how to follow it in the Java code. The desktop runs on the student’s computer. Live searches go to the official catalogue. Academic evaluation, timetable generation, walking estimates and file operations run locally. The team chose Java 17, Swing, ordinary collections and a small Maven build so each workflow is approachable for a first Java team project.

<a id="implementation-handoff-for-the-five-leads"></a>

## Use-case code map

Start under [production use cases](../src/main/java/usecase) for the rules, [interface adapters](../src/main/java/interfaceadapter) for Controllers and Presenters, and [tests](../src/test/java) for expected results. These are the classes to find by name in IntelliJ.

| Student goal in the specification | Interactor and a representative test |
| --- | --- |
| [UC-01 · Find Course Sections](project-specification.md#uc-01) | `SearchCoursesInteractor` and `SuggestCourseCodesInteractor` each have direct tests. |
| [UC-02 · View Full Course Details](project-specification.md#uc-02) | `ViewCourseDetailsInteractor` retrieves the exact offering. `ViewCourseDetailsInteractorTest` checks the published details. |
| [UC-03 · Add a Section and View Its Meeting Times](project-specification.md#uc-03) | `AddSectionInteractor` validates the selection and reports the result. `AddSectionInteractorTest` exercises success and rejection. |
| [UC-04 · View and Edit My Weekly Timetable](project-specification.md#uc-04) | `ViewTimetableInteractor` and `RemoveSectionInteractor` have direct tests. `WeeklyTimetablePanelTest` exercises the grid and removal controls. |
| [UC-05 · Find Courses That Fit My Timetable](project-specification.md#uc-05) | `FindFittingCoursesInteractor` checks each searched offering. `AddCombinationInteractor` rechecks the chosen sections before adding them together. `FindFittingCoursesInteractorTest`, `AddCombinationInteractorTest` and `CourseFitPanelTest` exercise this flow. |
| [UC-07 · Check Prerequisites Against My Completed Courses](project-specification.md#uc-07) | `CheckPrerequisitesInteractorTest` covers the check. `RuleEvaluatorTest` exercises compound academic rules. |
| [UC-08 · Check Walking Time Between Classes](project-specification.md#uc-08) | `CheckWalkingTimeInteractorTest` exercises transition warnings, routes and available minutes. |
| [UC-10 · Generate a Timetable](project-specification.md#uc-10) | `GenerateTimetablesController` holds the basket edited in `TimetablePlannerPanel`. `GenerateTimetablesInteractor` reports the search outcome, options and relevant course or section identifiers. `GenerateTimetablesPresenter` supplies the message. Both have direct tests, and `PlanningFlowTest` covers basket edits. |
| [UC-11 · Compare Generated Timetables](project-specification.md#uc-11) | `TimetableOption` orders results and `GenerateTimetablesPresenter` explains their differences. `ChooseTimetableInteractorTest` checks the apply decision directly. `PlanningFlowTest` exercises the full path through the controller and presenter. |
| [UC-12 · Save and Reopen My Timetable](project-specification.md#uc-12) | `SavePlanInteractor` and `OpenPlanInteractor` have direct tests. `SavedPlanLiveRestartTest` exercises section lookup across a restart. |
| [UC-13 · Replace a Section That Filled Up](project-specification.md#uc-13) | `FindReplacementsInteractor` and `ApplyReplacementInteractor` have direct tests. `ReplaceSectionPanelTest` covers selecting a candidate. |
| [UC-15 · Export a Timetable to a Calendar](project-specification.md#uc-15) | `ExportPlanInteractorTest` exercises export. `IcsCalendarWriterTest` checks the calendar file. |
| [UC-16 · Flag Overlapping Section Times](project-specification.md#uc-16) | `CheckSectionOverlapsInteractor` checks candidate sections. The weekly grid also uses `SectionOverlapChecker`. `SectionOverlapCheckerTest` covers the rules and `OverlapWarningsTest` covers the search and grid displays. |

## Catalogue ingestion and search

The live catalogue uses Java’s HTTP client against `https://api.easi.utoronto.ca/ttb/`. The table documents the contract observed by this project. U of T can change the service. [Official timetable](https://ttb.utoronto.ca/) · [HTTP adapter](../src/main/java/dataaccess/catalog/TtbCourseCatalog.java) · [Request and failure tests](../src/test/java/dataaccess/catalog/TtbCourseCatalogTest.java)

| When | Request | What Java consumes |
| --- | --- | --- |
| Opening the live desktop | `GET reference-data` | The current session and division choices, with codes and labels. |
| Typing a prefix of at least three characters with a selected scope | `GET getOptimizedMatchingCourseTitles` | The parameters are `term` for the typed prefix, `divisions` and `sessions`. The adapter retains matching codes from the chosen division. |
| Searching the exact code in that scope | `POST getPageableCourses` | A JSON request with `courseCodeAndTitleProps.courseCode`, `sessions`, `divisions`, `page` and `pageSize`. The adapter reads `pageableCourse.courses`, checks page and total, and fetches the next page if needed. |
| Opening full details, drawing a selected section or applying a section link | Look up the offering by ID in the loaded data | The offline lookup checks the loaded archive. The live lookup checks the offerings returned by successful searches in this run. An empty result means the lookup could not find the ID in that data. |

When reopening a plan, the app first tries that ID lookup. If it comes back empty and the file contains the course code, session and division, the app repeats the scoped search and checks for the same ID. An older file with only identifiers keeps the selection on the timetable so the student can search again. [Saved offering lookup](../src/main/java/dataaccess/plan/CatalogueOfferingSource.java)

The API supports fields that the app does not expose as filters. The implemented search sets those fields to empty/default values. The live search page size is 20 and the adapter allows up to 100 pages per submitted code. It rejects incomplete or duplicate pages before caching a result. The service’s no-match response is distinct from a failed request. On December 5 the packaged adapter fetched three sessions, eight divisions and one Fall 2026 Arts & Science CSC108H1 offering with ten sections.

The offline path reads JSON or a ZIP with `courses.json`. The supplied September 5, 2026 capture has 8,172 offerings and 7,094 distinct codes. Offline autocomplete uses a sorted local index. Both paths use `JsonOfferingMapper`. The catalogue gateway retains the offering ID used by selections. A section is identified by that ID and its section name. A missing selection in a reopened file keeps its old identity. Public course counts describe the specified collection date. [Capture and field mapping](../reference/timetable-data/README.md)

## Course and section details

`PublishedDetailsMapper` gathers supplementary fields into one immutable `CourseDetails` object. It groups course fields and per-section fields, preserving readable labels for prerequisites, notes, locations, delivery, availability and enrolment controls. `ViewCourseDetailsInteractor` retrieves the chosen offering. Its presenter formats the supplied values for Swing. A displayed place count can coexist with a closed section or a restriction on who may enrol. [Mapping](../src/main/java/dataaccess/catalog/PublishedDetailsMapper.java) · [Details use case](../src/main/java/usecase/coursedetails) · [Published ACT240H1 example](../examples/act240h1-fall-2026.json)

## Section choices and conflicts

| Entry point | What is checked | Where to read |
| --- | --- | --- |
| Individual Add | Exact selection, existing duplicates, cancellation and known incompatible component links. A timing clash is a warning and manual addition can proceed. | [Add Section](../src/main/java/usecase/addsection/AddSectionInteractor.java) |
| Overlap flags and weekly grid | Compare sessions, days and intervals. Touching end/start times can coexist. Uncertain timing or recurrence has its own warning. Drawing simultaneous blocks in separate lanes is a view responsibility. | [MeetingOverlap](../src/main/java/domain/MeetingOverlap.java) · [WeeklyGrid](../src/main/java/view/WeeklyGrid.java) |
| Find a course that fits | The searched offerings and the current fixed selections feed the complete-combination checker. It respects reviewed required and optional methods and links in both directions. **Add this combination** then revalidates the exact option. | [Fit checker](../src/main/java/usecase/findfit/LinkedCourseFitChecker.java) · [Add combination](../src/main/java/usecase/addcombination/AddCombinationInteractor.java) |
| Find a replacement | Exclude the original, selected alternatives and known cancellations. Compare candidates of the same method and offering with the retained sections. Apply validates selection state and undo reverses the last swap when safe. Availability is a separate concern. | [Find and apply](../src/main/java/usecase/replacesection) · [Known availability limitation](https://github.com/efeatalay9/207-course-project/issues/46) |

The fit checker can retain ten options and examines up to 10,000 complete combinations. Matching component evidence includes section identities, relevant text and links. A reviewed rule still matches if the catalogue lists the same sections in a different order. A change in the evidence can invalidate it. Reviewed completeness currently covers four fixture cases and one archived CHM327H1 offering. [Fit evidence and demonstration](uc05-course-fit.md)

<a id="check-times-and-generate"></a>

## Generation and comparison

1. The controller holds the editable course basket and takes a snapshot of it and the active timetable. The student confirms component types for offerings without reviewed requirements. A worker runs generation so the Swing window can respond.
2. The interactor validates one offering per course and a common published session across basket offerings. Grid selections outside the basket are fixed. For each course and chosen teaching method it forms the list of usable sections. The search tries one per group, rejects incompatible published links, and measures complete choices. Known cancelled choices are excluded.
3. The desktop limits the search to 50,000 attempted section choices and keeps at most 30 results. Completion, hitting the bound without a solution, hitting the bound with results, and missing input receive different messages. A student can also stop a running search.
4. The comparison order is warning-free first, then confirmed overlapping section-pair count, warning count, number of same-day 20–75 minute breaks, then original search order. Gap calculation merges the occupied intervals of regularly scheduled meetings within one day and session. It counts an hour between classes and ignores an overnight or cross-term gap. The presenter explains the comparison with the preceding option.
5. **Use this timetable** verifies the basket and the timetable snapshot before replacing selections. If either has changed, the interactor reports `STALE_PREVIEW`. The presenter asks the student to generate again. After a successful apply, the ordinary Save command keeps the chosen schedule. There is no preference-weight editor or persisted list of candidates in this release. [Generation](../src/main/java/usecase/generatetimetable/GenerateTimetablesInteractor.java) · [Ranking and measurements](../src/main/java/usecase/generatetimetable/TimetableOption.java) · [Apply](../src/main/java/usecase/choosetimetable/ChooseTimetableInteractor.java)

## Prerequisites and academic history

The project’s reference compiler reads published catalogue fields and qualifying notes. It emits a tree for supported conditions and records ambiguous wording for review. The shipped desktop reads a bundled copy. An optional HTTP refresh demonstration belongs to the standalone reference tests. Student courses and grades stay local. [Rebuild instructions and rule coverage](../reference/prerequisites/README.md)

The September capture contains 3,632 compiled offerings, 1,439 with no prerequisite listed and 3,101 needing review. The UI asks for a course code and numeric grade per entered line and a declaration of complete history. The evaluator can represent aggregate credits, GPA and conditions, but the form supplies only completed codes, grades and completeness. Missing evidence can therefore yield **Needs review**. In a live or custom catalogue the exact offering, course code, normalized prerequisite wording and relevant notes must match the archived evidence. The bundled-snapshot path uses its dated offering identity. A course exclusion, alternate campus course or purported equivalent alone cannot prove a prerequisite. [Runtime adapter](../src/main/java/dataaccess/prerequisites/ArchivedPrerequisiteEvaluator.java) · [Rule evaluator](../src/main/java/usecase/checkprerequisites/RuleEvaluator.java)

## Walking distance and transition warnings

The desktop uses a local table keyed by campus and building code. For the September archive it covers 2,281 within-campus pairs. The U of T map supplied 2,215 estimates. The 66 routes to or from 700 University Avenue were filled using OpenStreetMap pedestrian routing. Each row has provenance and a collection date. The file contains estimates between buildings, excluding indoor travel and an individual’s pace. [Sources and attribution](../reference/timetable-data/README.md)

The interactor groups timed meetings by day within the selected session, considers successive non-overlapping classes, and compares the estimated walk with the published gap plus ten minutes. The app can warn for a short positive gap as well as for a back-to-back pair. Exactly enough time passes the comparison. Unknown routes and different campuses are explained. Alternating weeks, multiple possible buildings and restored cancelled sections have documented limitations. [Walking use case](../src/main/java/usecase/walkingtime) · [Recorded examples](https://github.com/efeatalay9/207-course-project/issues/47)

<a id="local-persistence-share-and-output"></a>

## Local files and calendar export

Save writes version 2 JSON with the save time, selected keys and, where available, course code, title, term and search scope. Open accepts versions 1 and 2 and attempts to resolve the original sections. Invalid files leave the active plan intact. Missing or unchecked sections retain their saved keys and are reported to the student. [Save](../src/main/java/usecase/saveplan) · [Open](../src/main/java/usecase/openplan) · [Local file adapters](../src/main/java/dataaccess/plan)

Calendar export creates recurring meetings using `America/Toronto`. The term-date table includes Fall/Winter 2026–27 and 2027–28, with configured holidays and reading-week dates. Other fall/winter sessions use approximate dates and summer has no export dates. An explicitly every-second-week meeting repeats every two weeks. Its initial week, manual meeting schedules, campus-specific make-ups, repeated imports and cancelled saved selections need care. [Calendar writer and dates](../src/main/java/dataaccess/calendar) · [Known calendar limitations](https://github.com/efeatalay9/207-course-project/issues/48)
