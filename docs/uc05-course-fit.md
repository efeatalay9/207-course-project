# UC-05 · Complete course-fit suggestions

In **Fits My Timetable**, a student checks whether a searched offering has a complete section combination that fits the selected timetable. The student can inspect the result or choose **Add this combination** to add that exact option. Matthew Chen implemented this workflow. [UC-05 specification](project-specification.md#uc-05) · [PR #36](https://github.com/efeatalay9/207-course-project/pull/36)

## Try the desktop flow

Double-click **Run Course Fit Demo** on macOS or run `./run.sh --catalog examples/fit-courses.json`. The course codes in this file label fictional meetings for testing.

1. Search **CSC108H1**, select **LEC0101**, and choose **Add to Timetable**. This class meets Monday 10:00–11:00.
2. Enable **Fits My Timetable** and search **CSC148H1**. A lecture and either TUT0201 or TUT0301 fit. TUT0201 starts at 11:00, just as CSC108H1 finishes. TUT0101 overlaps at 10:30.
3. Choose the second combination. **Details** shows meeting times. **Show** selects a section in the original result list. **Add this combination** adds LEC0101 and TUT0301 together. Inspect the grid to see which pair was added.
4. Start a fresh fixture window containing **only CSC108H1 LEC0101**. Search **CSC207H1**. Every complete choice conflicts. Remove CSC108H1 and observe the fit change. A CSC148H1 lecture left over from step 3 would introduce its own Tuesday clash.
5. With an empty grid, search **MAT137Y1** for unverified component requirements or **CSC209H1** for a required tutorial with TBA times. Both show **Needs review**.
6. Turning the checkbox off clears the fit suggestions. The original section rows remain available. **Check again** retries a failed lookup.

![Fit combination picker in the earlier PR 36 desktop, with the second tutorial selected](images/uc05-combinations.png)

## Outcome rules

| Result | Evidence required |
| --- | --- |
| Fits | The checker found a complete, verified combination with compatible meetings and section links. The result can show up to ten exact choices. If the search or output bound is reached, it identifies the limited list. |
| No fitting combination | Known cancellation or exhaustive checking of the relevant choices rules out a fit. A lecture alone cannot establish a fit when its required practical conflicts. |
| Needs review | Component requirements, sessions, relevant meeting times, cancellation or links are uncertain, or the search did not establish a definitive answer. A known meeting on a different day can still be ruled out as a clash even when recurrence is irregular. |
| Could not check fit | The offering lookup or catalogue failed. The student can retry. |

The checker holds selections fixed, including already selected sections of the searched offering. It checks compatibility among the sections in **one** candidate and against the active timetable. It omits a verified optional method unless already selected. On Add, the app revalidates the exact selected combination. Existing entries stay in place and an invalid option produces no partial addition. Academic eligibility, enrolment availability and walking time are separate questions.

## Requirement evidence and supported catalogue scope

The [component rules file](../src/main/resources/fit/component-rules.json) contains four fixture rules and one archived real offering, Fall **CHM327H1** (`69dd3ea4830c3634bbb69919`). Its notes specify **LEC0101 + PRA0101** or **LEC0102 + PRA0201**, consistent with its published links. Other real offerings can show **Needs review** even with an empty timetable. In the generator the student can confirm the component types to try.

Matching uses the offering ID and course evidence, including methods, session, notes, sections and links. The matcher ignores the order in which the catalogue lists the sections. A substantive change to the reviewed evidence can invalidate the rule. Meeting times and cancellations are checked using the offering being evaluated.

## Classes and verification

`VerifiedComponentRules` reads the evidence in data access. `LinkedCourseFitChecker` implements `CourseFitCheck`, checks up to 10,000 complete combinations and returns up to ten alternatives. `FindFittingCoursesInteractor` reads the searched offerings and a snapshot of timetable selections. `AddCombinationInteractor` rechecks the selected candidate before mutation. The Swing panel owns the chooser and checks for stale background results. [Fit use case](../src/main/java/usecase/findfit) · [Add use case](../src/main/java/usecase/addcombination) · [Swing tests](../src/test/java/view/CourseFitPanelTest.java)

The current measured build and its JDK, test count, style result and line-coverage denominators are in the [testing guide](testing.md#measured-build).
