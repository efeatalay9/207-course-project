# U of T Timetable Builder

## Team Information

### Team Members

- Matthew Chen
- Efe Atalay
- Jingyan Lin
- Vincent He
- Leon Ren

## Project Description

**Domain:** Education and student productivity.

### Description

This CSC207 Java Swing project helps U of T students browse courses, plan a weekly timetable, and prepare alternatives
for enrolment. The target includes the official builder's planning workflows plus checks for course fit, prerequisites
and walking time, comparison of generated schedules, and fast replacement of an unavailable section.

## User Stories

### 1. Find course sections (Matthew) — Implemented

As a student, I want to search by course code and see the matching offerings, their sections, and their meeting times,
so I can choose sections that fit my schedule.

### 2. Add a section and view its meeting times (Jingyan) — Implemented

As a student, I want to add a course section and see its scheduled meetings so I can keep track of the sections I’ve
chosen.

### 3. View and edit my weekly timetable (Vincent) — Implemented

As a student, I want to see my selected sections on a weekly grid and remove sections I no longer want so I can adjust my
schedule.

### 4. Flag overlapping section times (Matthew) — Implemented

As a student, I want to see which of my selected meetings overlap and
when they overlap so I can decide which sections to change.

Search results flag lectures, tutorials, and practicals that overlap any existing
selection. Hover over a flagged row to see the other course, section, day, time,
and session. Adding the section is still allowed. The weekly grid then highlights
both conflicting meetings; removing a section refreshes the warnings immediately.
Back-to-back meetings do not overlap. Unverified recurrence shows **Possible
overlap**, while missing or TBA data shows **Check times**.

These per-section time warnings remain independent of the **Fits My Timetable**
combination checker described below. Missing-component badges for manual edits
remain separate planned work. See the
[separate component-completeness design](docs/architecture.md#required-components-and-view-updates-planned).

### 5. Save and reopen my timetable (Leon) — In progress

As a student, I want to save my timetable and reopen it after closing the app
so I can continue planning without rebuilding my schedule.

https://github.com/efeatalay9/207-course-project/issues/14

### 6. Find courses that fit my timetable (Matthew) — Implemented on this branch
Use **Plan → Save Plan...** to write the selected sections to a small versioned
JSON file, and **Plan → Open Plan...** to load them again after a restart. The
file also keeps each section's course code, title, term, and section label, so a
section that is no longer in the catalogue is still named clearly.

If a section fills up, **Plan → Find Replacement...** lists the other sections of
that course and type that are linked to the lecture you are keeping, with the ones
that fit around the rest of the timetable first. A row says **clashes with** for a
confirmed overlap and **may overlap with** when the times are uncertain (for
example, alternating weeks). Nothing is selected at first: **Replace** stays off
until you click a row, so you can still choose a clashing section on purpose.
**Plan → Undo Replace** swaps the original section back and keeps any other
changes made after the swap. Undo is turned off if the swapped-in section was
removed or replaced since then.

**Plan → Export to Calendar...** writes your classes to an `.ics` file. Import it
into Google Calendar, Apple Calendar, or Outlook and each class repeats every week
(or every second week) until the last day of classes, with Thanksgiving, Good
Friday, and reading week left out. Term dates come from the U of T sessional
dates for 2026–27 and 2027–28; other fall and winter terms use typical dates.

Current scope: only the selected sections are saved. Settings, locks, and time
blocks from the wider UC-12 plan are future work.

### 6. Find courses that fit my timetable (Matthew) - In progress

As a student, I want to find courses with a complete set of sections that
fits my current timetable so I can narrow down my options.

https://github.com/efeatalay9/207-course-project/issues/11

Enable **Fits My Timetable** to check the searched offerings against existing
selected course sections. The compact menu shows complete, verified
lecture/tutorial/practical combinations, **No fitting combination**, or
**Needs review**. Choose among up to ten alternatives; **Details** and **Show**
follow the selected option. A limited search explicitly says **first N
combinations**, so the displayed list is not mistaken for every possible choice.

**Add this combination** rechecks the exact selected option and adds its missing
sections together. It preserves existing selections, prevents duplicates, and
adds nothing if the option is no longer valid. Checking or browsing options does
not change the timetable. The individual **Add to Timetable** action accepts overlapping times and checks the selected sections against published lecture, tutorial and practical links.

**Scope:** this UC-05 slice covers selected course meetings, complete linked
choices, alternative suggestions, and explicit addition of a chosen combination.
Personal time blocks, whole-timetable generation, automatic replacement, and
missing-component badges after manual edits remain outside this slice. Current
component-rule coverage is four fictional demo rules and one reviewed archived
CHM327H1 offering; other unverified offerings show **Needs review**. The broader
UC-05 requirement is not fully complete until the personal-block scope is resolved.

**Try it:** double-click `Run Course Fit Demo.command`. See the
[demo steps, architecture, supported data, and team handoff](docs/uc05-course-fit.md).


### 7. Check prerequisites against my completed courses (Jingyan)

As a student, I want to check a course's prerequisites against the courses
I have completed so I can see which requirements I meet and which I need
to verify.

https://github.com/efeatalay9/207-course-project/issues/12

### 8. Check walking time between classes (Vincent) — Implemented

As a student, I want to see the estimated walking time between consecutive
classes so I can choose sections I can reach on time.

https://github.com/efeatalay9/207-course-project/issues/13

The **Walking time between classes** panel sits under the weekly grid. For each
day, it lists every pair of back-to-back classes, the walk between their
buildings, its distance, and how much time the student has. Walks longer than
the time available are shown in red as **may be late**. The panel updates
whenever a section is added, removed, replaced, or a plan is opened, and when
the student switches session.

The time available assumes classes start 10 minutes after the listed time.
Classes in the same building need no walk. Classes on different campuses,
online or unknown locations, and buildings with no estimate are listed but not
checked. A walk between meetings that do not happen every week is marked
**not every week**.

### 9. Compare generated timetables (Efe) — Implemented

As a student, I want to generate complete timetables for the courses I choose,
see exactly which sections overlap, and pick an option with fewer short breaks.

https://github.com/efeatalay9/207-course-project/issues/10

## Use Cases

- **Story 1 — Find course sections**
  - [UC-01 — Find and filter courses](docs/project-plan.md#uc-01-find-and-filter-courses)
  - [UC-02 — Inspect an offering](docs/project-plan.md#uc-02-inspect-an-offering), for the full course details, including individual section notes, availability and enrolment controls.
- **Story 2 — Add a section and view its meeting times**
  - [UC-03 — Preview, add, or lock a section](docs/project-plan.md#uc-03-preview-add-or-lock-a-section), for the Add action.
- **Story 3 — View and edit my weekly timetable**
  - **View the weekly timetable** and **Remove a section** are both covered by [UC-04 — Review the timetable and remove a section](docs/project-plan.md#uc-04-review-the-timetable-and-remove-a-section).
- **Story 4 — Flag overlapping section times**
  - [UC-04 — Review the timetable and remove a section](docs/project-plan.md#uc-04-review-the-timetable-and-remove-a-section), for conflict display on the grid.
  - [PR #17 — Overlap warnings](https://github.com/efeatalay9/207-course-project/pull/17), for the implemented warning behavior.
- **Story 5 — Save and reopen my timetable**
  - **Save a plan** and **Open a plan** are both covered by [UC-12 — Save and open a plan](docs/project-plan.md#uc-12-save-and-open-a-plan).
  - **Replace a full section** is covered by [UC-13 — Replace a section that filled up](docs/project-plan.md#uc-13-replace-a-section-that-filled-up).
  - **Export to a calendar** is covered by [UC-15 — Export or Print a Timetable](docs/project-plan.md#uc-15-export-or-print-a-timetable) (calendar export only; print, PDF, and PNG are not built).
- **Story 6 — Find courses that fit my timetable**
  - [UC-05 — Find courses that fit my timetable](docs/project-plan.md#uc-05-find-courses-that-fit-my-timetable)
- **Story 7 — Check prerequisites against my completed courses**
  - [UC-07 — Check prerequisites against my completed courses](docs/project-plan.md#uc-07-check-prerequisites-against-my-completed-courses)
- **Story 8 — Check walking time between classes**
  - [UC-08 — Check walking time between classes](docs/project-plan.md#uc-08-check-walking-time-between-classes)
- **Story 9 — Compare generated timetables**
  - **Lead use case:** [UC-11 — Compare generated timetables](docs/project-plan.md#uc-11-compare-generated-timetables)
  - **Supporting use cases:** [UC-09 — Manage the course plan](docs/project-plan.md#uc-09-manage-the-course-plan) and [UC-10 — Generate a timetable](docs/project-plan.md#uc-10-generate-a-timetable).
  
## Minimum Viable Product (MVP)

| Team member | Implemented foundation | Current lead use case | Status |
| --- | --- | --- | --- |
| Matthew Chen | Course search and overlap warnings | Story 6 · Find courses that fit my timetable (UC-05) | Implemented on this branch; limited rule coverage |
| Jingyan Lin | Add a section and view its meeting times | Story 7 · Check prerequisites (UC-07) | In Progress |
| Vincent He | View the weekly grid and remove a section | Story 8 · Check walking time (UC-08) | Implemented |
| Efe Atalay | Live catalogue integration and full offering details | Story 9 · Generate and choose a timetable (UC-10 and UC-11) | Implemented |
| Leon Ren | Saved-plan entity and data-access interface | Story 5 · Save and reopen a timetable (UC-12) | In progress |

### Official planning workflows

The project plan assigns these workflows to leads and gives each one an acceptance check. All five lead cases above are part of the planned MVP.

| Area | Planned workflow | Status in this build |
| --- | --- | --- |
| Find Courses | Code suggestions, code/title/description search, faculty and session selection, official filters, reset, and result navigation | Scoped live exact-code search, term/division selection, and suggestions work. Title/description search and additional filters are planned. |
| Offering details | See academic requirements, section times, delivery, linkage, availability, enrolment controls, locations, and syllabus links. Preview, add, and lock sections. | Full details and manual addition are available. The app checks published section links on add. |
| My Timetable | Inspect and remove sections, view either or both terms, block personal time, and diagnose overlaps | Single-session grid, removal, overlap flags, and hover explanations work. Both-term view, time blocks, and required-component checks are planned. |
| Course Plan | Build a basket, generate combinations and compare weekly schedules | Add or remove offerings, choose components, preview alternatives and apply one to the weekly grid. |
| Save, share, and export | Reopen saved work, open a shared link on a second installation, print, and export PDF and PNG | Planned |

This build extends the live catalogue and timetable integration from [PR #9](https://github.com/efeatalay9/207-course-project/pull/9) with non-blocking overlap warnings. Earlier audit counts in the documentation refer to explicitly named historical commits.

This build combines the live catalogue with validated section addition. Students get visible feedback after adding a section, including when it is already selected, cancelled, missing, or the catalogue is unavailable. Sections with times to be announced can still be planned. [Add Section flow](docs/architecture.md#add-section)

## Entities

| Entity | Main fields | Behaviour |
| --- | --- | --- |
| `CourseOffering` | Offering ID, course code, title, campus, sessions, term, cancellation, sections, component requirements | `id()`, `sessions()`, and `sections()` identify the offering and give its section choices. |
| `ComponentRequirements` | Required/optional teaching methods, verification status, source evidence | Distinguishes reviewed component rules from unknown requirements. |
| `Section` | Section name, teaching method, cancellation and TBA status, meeting times, linked sections | `name()`, `meetings()`, and `linkedSections()` provide meeting and linkage data within the offering. |
| `MeetingTime` | Day, start/end, session, recurrence, location | `day()`, `start()`, `end()`, and `session()` describe the meeting's scheduled time. |
| `SelectedSection` | Offering ID and section name | `offeringId()` and `sectionName()` identify a section in a specific offering. |
| `Timetable` | Ordered set of selected sections | `addSection()`, `addSections()`, `removeSection()`, `contains()`, and `selections()` manage chosen sections. Locks and personal blocks are planned. |
| `BasketCourse` | Exact offering ID and selected component types | One basket entry supplies the lectures, tutorials or practicals to generate. The active timetable changes when the student applies an option. |
| `AcademicProfile` | Completed course codes and optional grades. | Planned storage for the local facts used in prerequisite checking. |

## API usage and persistence

The app uses the official U of T Timetable Builder adapter from PR #9. The app loads the current filter choices and fetches courses after the student chooses a term and division and searches. On November 24, the packaged Java code returned one Fall 2026 Arts & Science offering of CSC108H1 with ten sections. The prerequisite prototype uses a separate rules file and evaluates the student's profile locally. [Official Timetable Builder](https://ttb.utoronto.ca/) · [Merged API PR #9](https://github.com/efeatalay9/207-course-project/pull/9) · [Course API flow](docs/implementation-guide.md#catalogue-ingestion-and-search) · [Prerequisite reference](reference/prerequisites/README.md)

**Selections currently live only in memory and are lost when the app closes.** Save and reopen are planned using a versioned local plan file. The raw September 5, 2026 catalogue contains 8,172 offerings and 7,094 distinct codes. The walking reference covers all 2,281 within-campus building pairs in that archive. It combines 2,215 official campus map estimates with 66 OpenStreetMap pedestrian routes for 700 University Avenue. Every row has a source and collection date. [Walking file](reference/timetable-data/walking.json) · [Catalogue field mapping and walking provenance](reference/timetable-data/README.md)

## Design Diagrams

See the [architecture diagrams and runtime flow](docs/architecture.md) and [UI sketches](docs/ui-sketches.md).

## Run locally

Use **JDK 17 or newer**. The Maven wrapper downloads Maven and dependencies on the first uncached build.

```sh
./run.sh                 # Swing app using the live Timetable Builder
./run.sh --offline       # Swing app with the supplied catalogue ZIP
./run.sh --sample        # Swing app with small fictional fixtures
./run.sh --console       # Exact-code lookup in the terminal
./test.sh                # JUnit and dependency-direction tests
```

On macOS, open the checkout in Finder and double-click `Run Course Search.command` or `Run Tests.command`. In IntelliJ, open `pom.xml` as a Maven project and run [`app.Main`](src/main/java/app/Main.java) with the repository root as its working directory. The console accepts `:quit` and uses the offline snapshot for exact-code searches.
The double-click app launcher starts live mode, which needs internet. Select a
term and division first; live suggestions begin after three characters. Offline
mode retains the complete sorted code index and binary-search suggestions.

### View course details and build a timetable

For a repeatable two-course example, run `./run.sh --offline` and search for **ACT240H1**.
Select the Fall 2026 offering. **View full course details** shows the course notes, academic requirements
and published section information. Read the enrolment controls alongside the availability counts.

1. Click **Add to basket**. For an offering with unverified component requirements, read the course notes
   and confirm which types to include. For ACT240H1, choose Lecture and Tutorial.
2. Search for **CHM327H1** and add its Fall offering with Lecture and Practical.
3. Open **Course basket**, then **Generate timetables**. Select an option to see its sections, times,
   overlaps and short breaks. Sections already on the grid outside the basket stay fixed.
4. Click **Use this timetable** to apply the displayed option. The existing Save Plan action can save
   those applied sections. The basket and previews last for the current window.

The search keeps up to 30 complete options. It reports when it reaches its work limit. Among options
with known schedules, fewer overlapping section pairs come first, followed by fewer 20–75 minute
breaks on the same day. The preview names clashes even when every option has one. Published section
links constrain the combinations. Check enrolment restrictions and availability in ACORN.

### Check prerequisites

Search for a course and select a section from the offering you want to check.
Click **Check Prerequisites** and enter one completed course code and percentage
grade per line, such as `CSC148H1, 60`. Every course you enter needs a grade.

Tick **This is my complete course history** if you’ve listed all your completed
courses. The result shows the published prerequisite wording and any relevant
notes. Requirements that depend on credit totals, GPA, or other information
the dialog doesn’t collect may show **Needs review**.

### Check walking time

Run `./run.sh --offline` from the repository root. Add the Sep 2026 sections
`CSC108H1 LEC0101` and `ECO438H1 LEC0101`. The walking panel under the grid shows
Monday's walk from MP to OI in red: 11 min and 1,086 m, with only 10 min
available, so the student **may be late**. Remove `ECO438H1 LEC0101` and the
warning disappears. Walking estimates come from
[`reference/timetable-data/walking.json`](reference/timetable-data/walking.json);
if that file is missing, the app still runs and each walk says there is no estimate.

For a deterministic overlap demo, run from the repository root:

```sh
./run.sh --catalog examples/overlap-courses.json
```

Add `CSC108H1 LEC0101`, then search `CSC148H1`. Hover over `TUT0101` to see
its clash; `PRA0101` starts immediately after the lecture and is initially unflagged.
Add the tutorial anyway, inspect both highlighted grid blocks, then remove it to
clear the warnings. [Full manual walkthrough](docs/testing.md#non-blocking-overlap-warnings)

For the UC-05 combination picker and direct-add demo, double-click
`Run Course Fit Demo.command` or run:

```sh
./run.sh --catalog examples/fit-courses.json
```

Add `CSC108H1 LEC0101`, search `CSC148H1`, and enable **Fits My Timetable**.
Choose `LEC0101 + TUT0301` from the two alternatives, then click **Add this
combination**. Both sections appear in the timetable; a repeated click adds no
duplicates. [Full walkthrough and uncertain/no-fit examples](docs/uc05-course-fit.md#try-the-desktop-flow)

## Development and review

Keep application rules behind use-case boundaries. The [search wiring](src/main/java/app/SearchApplication.java) and [Add Section flow](docs/architecture.md#add-section) show how controllers, interactors, presenters, and catalogue adapters connect.

The integrated UC-05 build passes **184 tests**, including the compiled
architecture check, alternative enumeration, exact-combination addition, stale
choices, and Swing interaction regressions. Google Checkstyle reports **zero
violations on the changed Java files**. JaCoCo reports 100% line coverage for the
new `usecase/findfit` and `usecase/addcombination` packages; existing inner-layer
gaps elsewhere remain, so this is not a claim of full-project coverage. The
packaged desktop was checked with the fictional fit fixture. Validation used
JDK 25 targeting Java 17; a separate Java 17 runtime check has not been performed.
[UC-05 validation and limitations](docs/uc05-course-fit.md) ·
[Testing and style commands](docs/testing.md#style-and-coverage-work) ·
[Code-review guide](docs/code-review.md) ·
[Dated milestones](docs/project-plan.md#timeline-and-completion-evidence)


### SOLID and future view changes

Time comparison lives in the domain, orchestration in use cases, display text in
presenters, and colours/tooltips in Swing. Search and timetable projection share
a small `SectionOverlapCheck` interface; catalogue access and output presenters
are replaceable. [SOLID review](docs/architecture.md#solid-review-of-overlap-warnings)

Keep **missing required components** separate from **overlapping times**. A future
selection-completeness use case should report a missing or incompatible required
lecture/tutorial/practical, and its presenter should expose a separate badge such
as **Tutorial required — choose one linked to LEC0101**. The view renders the
status without determining requirements itself. Unknown source rules must show
**Needs review**, not a guessed requirement. This standalone badge check is planned. The implemented UC-05 checker already
requires complete verified combinations before recommending or adding them;
it does not add missing-component badges to manually edited selections.
