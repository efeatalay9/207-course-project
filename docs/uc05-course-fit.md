# UC-05: complete course-fit suggestions

This implementation targets issue #11: check complete course choices against existing selected sections. Personal blocks, whole-timetable generation, and automatic replacement are outside this slice. A student can explicitly add a chosen complete combination in one action. The broader UC-05 specification is not fully complete until its personal-block scope is resolved.

## Try the desktop flow

Double-click `Run Course Fit Demo.command`, or run:

```sh
./run.sh --catalog examples/fit-courses.json
```

1. Search **CSC108H1**, select **LEC0101**, and click **Add to Timetable**. This fictional class meets Monday 10:00–11:00.
2. Enable **Fits My Timetable**, then search **CSC148H1**. Search and Enter use the same search path. The course-fit panel recommends LEC0101 and TUT0201: Monday 11:00 is allowed immediately after the existing class. TUT0101 overlaps at 10:30 and remains flagged and addable.
3. The fit summary uses a compact row. **Details** expands the explanation and meeting times; hovering a **Show** button also gives its meeting times. Click **Show TUT0201**. It selects the original section row; it does not add anything. The combination selector also offers LEC0101 + TUT0301. Choose that second option and click **Add this combination** to add exactly that lecture and tutorial together. The app revalidates the whole choice first, preserves existing sections, and adds nothing on failure. Individual Add remains available. Recommendations and the grid refresh after either kind of addition or removal.
4. Search **CSC207H1** while the original CSC108 lecture is selected. Every complete choice conflicts, so the panel says **No fitting combination**. Remove CSC108 and the result becomes **Fits** automatically.
5. Search **MAT137Y1** for unverified component requirements or **CSC209H1** for a required tutorial with TBA times. Both show **Needs review**. They never receive a false complete-fit label.
6. Turn the checkbox off to clear recommendations. All original search rows and overlap warnings remain available. **Check again** retries the current offerings after a lookup failure.

All five codes in this fixture are fictional demonstrations, not authoritative schedules. The regular launcher still uses live TTB; `--offline` uses the supplied archive. The console remains an exact-course search tester and does not expose the new graphical fit action.

## Outcome rules

- **Fits:** at least one complete, verified linked combination has known compatible times. Show up to ten deterministic choices, ordered by component rules and section name. The selector and Show buttons follow the chosen option. If enumeration stops at the output/search limit, the heading says **first N combinations** and Details explains that more may exist. This does not guarantee seats, academic eligibility, or walking time.
- **No fitting combination:** every allowed choice has been ruled out, or a known cancellation prevents the choice. The lecture cannot qualify alone when its required tutorial fails. Selections already made for this offering remain fixed; two selected sections of the same required type need manual resolution.
- **Needs review:** unverified requirements, missing components or links, unknown cancellation, TBA/absent times, unknown sessions, a possible overlap with unverified recurrence, or an interrupted/bounded search prevents confirmation. Unknown asynchronous delivery remains uncertain in the current model.
- **Could not check fit:** a missing offering or catalogue exception is a retrieval failure, not proof that a course cannot fit.

Required tutorials/practicals are checked against the lecture, each other, and all existing selections. Links to the same teaching method are alternatives; constraints in both directions apply. A verified optional component is omitted unless already selected. Conditional/contradictory requirements are unsupported until reviewed rather than guessed. Every selection is retained and checking never calls add/remove. The separate Add Combination use case pins the exact requested sections during revalidation, verifies completeness, then adds the missing sections as one owning-thread action. It never substitutes a different option or replaces an existing lecture/tutorial.

## Requirement evidence and supported catalogue scope

`src/main/resources/fit/component-rules.json` is a deliberately small reviewed rule registry. It currently covers four explicit fictional rules and **one real CHM327H1 offering** (`69dd3ea4830c3634bbb69919`) from the September 5, 2026 archive. Its course notes explicitly require LEC0101/PRA0101 or LEC0102/PRA0201, matching the structured section links. Other real offerings currently report **Needs review** unless their rules are added and verified. This is limited catalogue coverage, not complete automatic interpretation of U of T requirements.

The adapter matches the exact offering ID and source evidence: code, sessions, primary teaching method, course notes, section identities/topics/notes, and linked sections. Any changed evidence invalidates the rule. The match is order-sensitive and deliberately conservative. Meeting times and cancellation are read afresh and checked at runtime; they are not copied from the registry. A reviewed requirement rule cannot override a conflict in the current catalogue. Unknown rules remain explicit in the domain.

To expand coverage, review the source's actual requirement statements, optional/conditional components, and linkage semantics. Add the exact evidence plus required/optional teaching methods and tests for the new case. Do not label every teaching method present in a course as required. Match changed live notes afresh; do not attach an old rule only by course code.

## Classes and boundaries

- `ComponentRequirements`: immutable verified/unknown rules. The backward-compatible `CourseOffering` constructor defaults to unknown, preserving existing callers without inventing facts.
- `VerifiedComponentRules`: outer JSON evidence adapter. `JsonOfferingMapper` attaches its result to the offering. The domain does not know JSON or the registry.
- `CourseFitCheck`: replaceable, read-only checker port. `LinkedCourseFitChecker` is this branch's working implementation. It reuses `SectionOverlapCheck`, validates links, searches at most 10,000 complete combinations, and returns up to ten verified alternatives. Finding an eleventh fit marks the displayed list as limited. An interrupted or incomplete search never claims no fit.
- `FindFittingCoursesInteractor`: receives exact searched offering IDs and an immutable selection snapshot, resolves offerings, and calls the checker. No Swing or writable timetable dependency.
- `FindFittingCoursesController`: captures selections on the owning UI thread. A prepared check computes in the worker and only publishes on the UI thread if both its request generation and selection snapshot still match. A changed search/scope/checkbox invalidates old work.
- `FindFittingCoursesPresenter` and its separate view model: format statuses, diagnostics, and suggested section descriptions without overwriting overlap decorations.
- `AddCombinationInteractor`, controller, and presenter: revalidate the exact selected option against current catalogue/timetable state, reject partial/uncertain/conflicting choices without mutation, and report addition or already-selected outcomes. Current catalogue lookups are in memory; this action runs on the timetable-owning UI thread.
- `CourseFitPanel`: owns the checkbox, asynchronous worker, retry, compact combination selector, Add this combination action, Details, and Show buttons. It never decides scheduling rules.
- `SearchView.refreshSelectionFeedback()`: refreshes both overlap and fit views. Add/remove use it. When Open Plan is integrated, call it after a successful replacement as well as refreshing the grid; PR #32 is not merged into this branch.

The input boundary returns immutable results so stale background computations can be discarded before reaching the output boundary. The view sees only adapter types. Public classes and methods are documented, variables use explicit types, and the compiled architecture test enforces inward dependencies.

## Team integration

Issue #10 remains assigned to Efe. This local checker is isolated behind `CourseFitCheck` and can be replaced at composition time by the team's agreed implementation. Coordinate its contract and ownership before publishing the PR; this branch does not close #10 or implement timetable generation/replacement.

The prerequisites PR #35 also changes `CourseOffering`, `JsonOfferingMapper`, search presentation, and `SearchView`. Preserve its fields and view wiring during integration. Keep fit state independent. Include both optional features when resolving shared-file conflicts instead of choosing an entire file from one branch.

## Verification

Run `./test.sh`, the documented JaCoCo command, and Checkstyle on changed Java files. New tests cover complete fits, back-to-back times, all tutorials/lectures conflicting, internal overlaps, pinned sections, required practicals, optional tutorials, unknown data, cancelled sections, broken links, bounded search, source-evidence invalidation, replacement checker injection, stale completion rejection, and actual headless Swing controls. Manual review should also try Search/Enter, add a conflicting section anyway, remove it, change filters, and inspect the panel at different window sizes.

Coverage reports describe the current branch only. Tests for SavedPlan remain in the separate save/open PR; do not claim that the whole main branch reaches 100% inner-layer coverage until the actual report establishes it.

### Initial local validation — December 3, 2026 (before alternative/add extension)

- Maven `verify`: **154 tests passed**, zero failures/errors/skips; packaged JAR built.
- Google Checkstyle: **0 violations** across all **28 changed Java files** (fresh cache).
- Compiled dependency-direction test passed; no `var` declarations under production sources.
- JaCoCo: new `usecase/findfit` package **191/191 lines (100%)**. Whole domain **100/122** and all use cases **492/496**; existing SavedPlan/plan-exception gaps remain outside this slice. These are line metrics, not proof of every branch.
- Checks used JDK 25 compiling for Java 17. JaCoCo 0.8.12 logs warnings about unsupported JDK 25 runtime classes; project classes target Java 17 and the project coverage report was generated. A separate Java 17 runtime run has not been performed.
- Headless Swing tests exercise fit controls and add/remove-state refresh. The assembled macOS desktop passed automated interaction checks for Show, nonblocking Add, Remove refresh, no-fit, unknown requirements, TBA, and Enter search. It was left open with a verified pair and the existing class visible; its rendered layout was inspected.

These initial checks were completed locally before preparing the feature pull request. Merging remains a separate teammate-reviewed step.

### Alternative combinations and direct addition

The compact menu now lists each retained valid combination instead of only the first. A complete exhaustive result shows its count; a bounded result explicitly says **first N combinations**. Browse the selector to update Show buttons and meeting details without changing the timetable. **Add this combination** adds the exact option after a fresh check; duplicate clicks do not duplicate sections.

Regression coverage includes the second tutorial choice, exact selected-pair addition, preserving other courses, completing an already-selected lecture, rejecting stale/conflicting/partial/cross-offering/missing/unknown choices without partial changes, and a ten-option limit that does not claim the list is exhaustive.

December 3 validation after the alternative/add extension: **164 tests passed**, packaged build and architecture checks passed. JaCoCo reports **198/198 lines** for `usecase/findfit` and **54/54** for `usecase/addcombination`. The assembled desktop check selected the second pair, added exactly that pair, rejected duplicate additions, and restored both alternatives after removal. The fit panel remains compact.

Pre-PR verification on December 3 repeated Maven `verify`: **164 tests passed**, zero failures/errors/skips. Google Checkstyle reports **0 violations** across all **38 changed Java files** with a fresh cache.

![Compact fit menu showing the second lecture/tutorial combination and its direct-add button](images/uc05-combinations.png)

### Review fixes and integration

Non-weekly meetings with known intervals no longer make unrelated offerings uncertain. Different days, nonoverlapping times (including adjacent meetings), and different known sessions can fit. An intersecting bi-weekly interval still reports **Possible overlap** and the complete-choice checker returns **Needs review**. Missing/TBA meetings and unknown sessions remain uncertain.

The main-branch integration retains prerequisite wording/notes alongside component requirements, both desktop actions, and the existing individual-add warnings.

December 4 integration validation: **184 tests pass**, including recurrence regression cases and preservation of both component requirements and prerequisite evidence through mapping/presentation/warning refresh.

The December 4 scoped Google Checkstyle run reports **0 violations across 43 changed Java files**. JaCoCo reports **198/198 lines** for find-fit, **54/54** for add-combination, and **57/57** for overlap use cases. The packaged desktop passed the alternative-selection/add/remove flow and the prerequisite dialog regression checks after integration.
