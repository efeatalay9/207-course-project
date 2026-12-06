# Project specification

A student wants to know whether the courses they are considering fit into the same week. This student-built Timetable Builder lets them look up a course, try its lectures, tutorials and practicals together, and keep the timetable they choose. It also answers questions that a grid alone cannot answer. Can I take this tutorial with my lecture? Do I meet the published prerequisite? Can I walk to the next class in time?

**Build covered.** This specification describes the desktop app on `main` at merge commit `6aecece` on December 5, 2026. PR #50 added full course details (UC-02), timetable generation from the course basket (UC-10), and comparison and selection (UC-11). It also refined section-link checks when adding a section (UC-03), the display of asynchronous sections (UC-04), and matching component rules when checking course fit (UC-05). [Merged PR #50](https://github.com/efeatalay9/207-course-project/pull/50) · [Initial project vision](initial-project-vision.md)

## A student’s first session

1. Search for an offering. A **course code** such as ACT240H1 names a course. An **offering** is a particular instance of that course, with its own campus, term and choices. The same code can produce several results.
2. Pick a **section**, such as LEC0101. LEC means lecture, TUT means tutorial and PRA means practical. One section can have several **meetings**. A **linked section** restricts which lecture and practical or tutorial may be paired.
3. Hover over a flagged search result to see which selected class it would overlap. Try a section on the timetable and check the walk to the next class. For a course with verified component requirements, **Fits My Timetable** can find a complete combination around the classes already selected.
4. Put the courses you want to schedule together in the **basket**. Compare their generated options. Applying an option changes the active timetable. Saving the active timetable keeps those selections for another day.
5. Use the official catalogue and ACORN to check restrictions and enrol. This is an independent student planning tool. Course availability can change between a search and enrolment.

## Use-case leads

| Team member | Lead student workflows |
| --- | --- |
| Matthew Chen | [Find Course Sections](#uc-01) · [Flag Overlapping Section Times](#uc-16) · [Find Courses That Fit My Timetable](#uc-05) |
| Jingyan Lin | [Add a Section and View Its Meeting Times](#uc-03) · [Check Prerequisites Against My Completed Courses](#uc-07) |
| Vincent He | [View and Edit My Weekly Timetable](#uc-04) · [Check Walking Time Between Classes](#uc-08) |
| Leon Ren | [Save and Reopen My Timetable](#uc-12) · [Replace a Section That Filled Up](#uc-13) · [Export a Timetable to a Calendar](#uc-15) |
| Efe Atalay | [View Full Course Details](#uc-02) · [Generate a Timetable](#uc-10) · [Compare Generated Timetables](#uc-11) |

## Stories and use cases

Each entry gives the student’s goal, the action that starts it, the expected result and an example the team can try. Save and reopen form one workflow. Matthew’s overlap check can be used from search before a section is added. Vincent’s weekly timetable lets the student inspect and edit the sections already chosen. The [guide to older PR references](#how-to-read-use-case-numbers-in-older-prs) relates these use cases to the team’s original nine stories.

<a id="uc-01"></a>

### UC-01 · Find Course Sections

**User story.** As a student, I want to find the offerings, sections and meeting times for a course code so I can choose a section in the right term.

**Lead** — Matthew Chen built the course search and its section and meeting-time results. Efe Atalay connected the scoped live catalogue. [Course search, PR #1](https://github.com/efeatalay9/207-course-project/pull/1) · [Live catalogue, PR #9](https://github.com/efeatalay9/207-course-project/pull/9)

**Primary actor** — Student planning a timetable.

**Preconditions** — A catalogue is available. In live mode I have chosen a session and division.

**Trigger** — I search for a course code within the selected scope.

**Success outcome** — I see the matching offerings, their sections and published meeting times.

**Main success scenario**

1. I enter a course code. In live mode the app suggests matching codes in my selected session and division after three characters.
2. I submit the code and read the matching offerings, their section names and the meeting times that the catalogue supplies.
3. I choose the offering for details or the basket, or highlight a section row for an individual section action.

**Extensions**

- **2a.** A successful search with no matches tells me so. A failed catalogue request gives a service error and I can try again.

**Acceptance example** — Search for CSC108H1 in Fall 2026 Arts & Science. Distinguish an empty result from a failed request.

<a id="uc-02"></a>

### UC-02 · View Full Course Details

**User story.** As a student, I want to read the information published for one offering and its sections so I can see which classes and enrolment conditions apply to me.

**Lead** — Efe Atalay implemented the full detail view for an offering selected in Matthew Chen’s [course search](#uc-01). [PR #50](https://github.com/efeatalay9/207-course-project/pull/50)

**Primary actor** — Student planning a timetable.

**Preconditions** — My search returned an offering. I choose the one I want in the **Offering** dropdown.

**Trigger** — I choose **View full course details**.

**Success outcome** — I can read the published course and section information together.

**Main success scenario**

1. The app identifies the selected offering by course, term and campus.
2. I read its description, academic requirements, credits, breadth or distribution and course notes where supplied.
3. I inspect the sections for instructors, delivery, meeting times and locations, published links, availability, waitlist and enrolment controls.

**Extensions**

- **1a.** If the exact offering cannot be retrieved, the app asks me to search again.
- **2a.** Omitted catalogue fields supply no evidence of a requirement.
- **3a.** If no section information was published, the detail view says so. A closed section can still have unused capacity.
- **3b.** Asynchronous delivery and an unpublished meeting time are distinguished when the source identifies them.

**Acceptance example** — Open Fall ACT240H1. Its tutorial details and enrolment notes belong to that offering even if another term has the same code.

<a id="uc-03"></a>

### UC-03 · Add a Section and View Its Meeting Times

**User story.** As a student, I want to add a lecture, tutorial or practical and see when it meets so I can keep track of the sections I have chosen.

**Lead** — Jingyan Lin. [PR #3](https://github.com/efeatalay9/207-course-project/pull/3) · [Validation and feedback](https://github.com/efeatalay9/207-course-project/pull/9) · [Link checks](https://github.com/efeatalay9/207-course-project/pull/50)

**Primary actor** — Student planning a timetable.

**Preconditions** — I have selected a section in a search result.

**Trigger** — I choose **Add to Timetable**.

**Success outcome** — The exact section appears once in my selected list, with its published meetings visible for the session I am viewing.

**Main success scenario**

1. The app checks the selection and whether I already have it.
2. It adds the section and refreshes the timetable. I choose its session to see its meetings on the weekly grid.
3. I read the add confirmation and any time warnings.

**Extensions**

- **1a.** If the app cannot find my section, it asks me to search for the course again. It reports a cancelled section separately. Adding a duplicate keeps a single selection.
- **1b.** If the offering’s published links rule out a pairing, the app names the section on my timetable that is incompatible with my choice.
- **2a.** I can deliberately add overlapping or TBA sections.

**Acceptance example** — Using the offline catalogue, add Fall CHM327H1 LEC0101 and try to add PRA0201. The published pairing rejects that practical. A merely overlapping class can still be added.

<a id="uc-04"></a>

### UC-04 · View and Edit My Weekly Timetable

**User story.** As a student, I want to see my selected sections on a weekly grid and remove a section so I can adjust my timetable without rebuilding it.

**Lead** — Vincent He implemented the weekly grid, session selector and section removal. The grid also displays warnings from Matthew Chen’s [overlap check](#uc-16). [PR #7](https://github.com/efeatalay9/207-course-project/pull/7)

**Primary actor** — Student reviewing an active timetable.

**Preconditions** — I have opened the weekly timetable. I can review an empty timetable or one with sections in several sessions.

**Trigger** — I open the timetable or choose a session to review.

**Success outcome** — I can read the week for the session I selected and remove the exact section I choose.

**Main success scenario**

1. I choose a session. The selected-section list identifies my choices, and the grid places their timed meetings by day.
2. I inspect my selected sections and their meeting blocks. Simultaneous meetings are visible side by side.
3. To change my schedule, I select the unwanted section and choose **Remove**. The list, grid and warnings update together.

**Extensions**

- **1a.** An empty timetable invites a first selection. A section with an unpublished time remains in the list. The list labels a confirmed asynchronous section with no scheduled meetings **Online asynchronous**.
- **1b.** If the app cannot find a selected section in the loaded course data, its name stays in the list. A note identifies the section and asks me to search for the course again.
- **3a.** I can finish after reviewing the timetable. If I request removal after the selection disappears, the other sections stay in place.

**Acceptance example** — Put CSC108H1 LEC0101 and the conflicting CSC148H1 TUT0101 from the overlap fixture on the grid. Both meetings are visible. Remove the tutorial. The lecture remains and its warning about that tutorial clears.

<a id="uc-17"></a>
<a id="uc-05"></a>

### UC-05 · Find Courses That Fit My Timetable

**User story.** As a student, I want to find a complete combination of sections that fits around my existing classes so I can add those sections together if I choose.

**Lead** — Matthew Chen. [PR #36](https://github.com/efeatalay9/207-course-project/pull/36)

**Primary actor** — Student considering another course.

**Preconditions** — I have searched for a course. My timetable may be empty.

**Trigger** — I enable **Fits My Timetable** for the search results.

**Success outcome** — I can see which complete combinations fit and inspect their meetings before deciding whether to add the course.

**Main success scenario**

1. The app identifies required component types and published section links for each searched offering.
2. It checks the sections of each combination against each other and my selected classes. I can browse up to ten verified options and inspect their meetings.
3. I compare the options and can use **Show** to locate a section in my search results. If I choose **Add this combination**, the app rechecks that exact option and adds its missing sections together.

**Extensions**

- **1a.** Unverified component requirements or uncertain times can produce **Needs review**, even with an empty timetable.
- **2a.** **No fitting combination** requires a conclusive check. The app identifies a limited list and lets me retry a failed lookup.
- **3a.** I can finish after comparing the options. Browsing leaves my timetable as it was.
- **3b.** If the chosen combination no longer fits, the app explains why and keeps my timetable intact.

**Acceptance example** — In the fit demo, keep CSC108H1 LEC0101 and search CSC148H1. Compare the two fitting options and inspect their different tutorials. After browsing, my timetable still contains only the original lecture.

<a id="uc-07"></a>

### UC-07 · Check Prerequisites Against My Completed Courses

**User story.** As a student, I want to check a published prerequisite against courses and grades I enter so I can tell which requirements I meet and which I need to verify.

**Lead** — Jingyan Lin. [PR #35](https://github.com/efeatalay9/207-course-project/pull/35)

**Primary actor** — Student planning a timetable.

**Preconditions** — I have selected a section of the offering I want to check.

**Trigger** — I choose **Check Prerequisites**.

**Success outcome** — I see the published wording, a result and an explanation.

**Main success scenario**

1. I enter one completed course and percentage grade per line. I mark whether this is my complete history.
2. The app checks the selected offering against supported prerequisite rules and the information I supplied.
3. I read **Prerequisites met**, **Requirement missing**, **No prerequisite listed** or **Needs review**.

**Extensions**

- **1a.** A missing, non-numeric or out-of-range grade prompts a correction.
- **2a.** Incomplete history, changed wording, qualifying notes or a requirement the form cannot settle can leave the answer uncertain.

**Acceptance example** — In the bundled CSC207H1 example, CSC148H1 at 60 meets a listed alternative. Test 59 with complete history, then incomplete history. Grades stay on the computer.

<a id="uc-08"></a>

### UC-08 · Check Walking Time Between Classes

**User story.** As a student, I want to compare the walk between consecutive classes with my available time so I can spot a transfer that may make me late.

**Lead** — Vincent He. [PR #43](https://github.com/efeatalay9/207-course-project/pull/43)

**Primary actor** — Student planning a timetable.

**Preconditions** — I have selected timed meetings in a session.

**Trigger** — I inspect the walking panel beneath the grid.

**Success outcome** — For supported building pairs I see the distance, estimated minutes and available minutes.

**Main success scenario**

1. The app orders meetings within a day and finds consecutive transitions.
2. It compares the building-to-building estimate with the scheduled gap plus ten minutes.
3. It labels walks longer than that allowance **may be late** and updates the panel when the timetable changes.

**Extensions**

- **1a.** Overlapping classes are handled by time warnings.
- **2a.** Same building is zero. Unknown locations, unsupported routes and cross-campus trips have explanatory states. Estimates for irregular meetings need checking.

**Acceptance example** — In the archive, add September CSC108H1 LEC0101 and ECO438H1 LEC0101. Monday’s MP–OI walk is 11 minutes for a 10-minute transition.

<a id="uc-09"></a>
<a id="uc-10"></a>

### UC-10 · Generate a Timetable

**User story.** As a student, I want to generate complete timetables for the courses and component types I choose in my basket so I can see workable schedules without trying every section by hand.

**Lead** — Efe Atalay. [PR #50](https://github.com/efeatalay9/207-course-project/pull/50)

**Primary actor** — Student planning a timetable.

**Preconditions** — I have used **Add to basket** to choose at least one offering and the component types to include, such as Lecture and Tutorial.

**Trigger** — I choose **Generate timetables** in the course basket.

**Success outcome** — I receive the complete options found, with the extent of the search explained.

**Main success scenario**

1. In **Course basket**, I can edit component types or remove a course before generating. When I start the search, the app uses these choices and the sections already on my grid.
2. The app tries one usable section of each chosen type, respects published links, and keeps grid sections outside the basket fixed.
3. I see options with all basket courses represented. If clashes are unavoidable within the choices examined, the results can still include those clashes.

**Extensions**

- **1a.** Duplicate course codes, incompatible sessions or unusable components explain why generation cannot proceed.
- **2a.** Cancelled choices in the basket are excluded. A cancelled or missing fixed section already on the grid must be resolved before I can generate. A published link to a missing section, or uncertain meeting times, can produce warnings.
- **3a.** A search that stops early may have missed options. If I stop the search myself, the timetable stays as it was.

**Acceptance example** — In the archive, combine Fall ACT240H1 Lecture + Tutorial with Fall CHM327H1 Lecture + Practical. Both the Thursday and Friday practical pairings are represented.

<a id="uc-11"></a>

### UC-11 · Compare Generated Timetables

**User story.** As a student, I want to compare the clashes and short breaks in the generated options so I can understand the order and choose the schedule I prefer.

**Lead** — Efe Atalay. [PR #50](https://github.com/efeatalay9/207-course-project/pull/50)

**Primary actor** — Student planning a timetable.

**Preconditions** — A generation returned at least one option.

**Trigger** — I select an option and, if I want it, choose **Use this timetable**.

**Success outcome** — The chosen sections become my active timetable only after I apply them.

**Main success scenario**

1. I browse the ranked list and inspect each option’s sections, times, conflicting pairs and warnings.
2. The comparison first favours options without warnings, then fewer confirmed overlapping pairs, fewer warnings and fewer breaks of 20–75 minutes between regular weekly meetings on the same day in the same session. Ties keep their search order. I see what distinguishes adjacent choices.
3. I apply my choice and the grid shows those sections.

**Extensions**

- **2a.** A plan with a longer useful break can rank ahead of one with an hour between classes. An incomplete search only ranks the options found.
- **3a.** If the basket or active selections changed after generation, I am asked to generate again so the edit is preserved.

**Acceptance example** — Preview a Friday practical that clashes with ACT240H1. Choose an option with the Thursday practical instead. Browsing options leaves the active grid alone.

<a id="uc-12"></a>

### UC-12 · Save and Reopen My Timetable

**User story.** As a student, I want to save my timetable and reopen it after restarting the app so I can continue planning with the sections I chose.

**Lead** — Leon Ren implemented the full save and reopen workflow, from the `SavedPlan` entity and `PlanDataAccess` interface to restoring sections after a restart. [SavedPlan entity, PR #18](https://github.com/efeatalay9/207-course-project/pull/18) · [PlanDataAccess interface, PR #19](https://github.com/efeatalay9/207-course-project/pull/19) · [Save and reopen workflow, PR #32](https://github.com/efeatalay9/207-course-project/pull/32)

**Primary actor** — Student keeping a timetable between sessions.

**Preconditions** — I have selected at least one section to save. To resume an earlier plan, I have access to its file.

**Trigger** — I choose **Plan → Save Plan** to keep my work, or **Plan → Open Plan** to resume a previously saved timetable.

**Success outcome** — I can close the app and restore my saved selections, including the identity of any section the current catalogue can no longer resolve.

**Main success scenario**

1. I choose **Save Plan** and a file location. The app writes my active selections, their available course and section labels and the available catalogue context.
2. After restarting, I choose **Open Plan** and select the saved file.
3. The app validates the file, looks up the saved identifiers and restores the selections. I can continue editing the timetable.

**Extensions**

- **1a.** An empty timetable gives me a message. Cancelling the chooser or a failed write leaves my working timetable intact.
- **2a.** If the file is malformed or its version is unsupported, opening it leaves my current timetable intact.
- **3a.** If the app cannot find a saved section, it keeps the saved label or identifier on my timetable. If the catalogue cannot be reached, it tells me the check failed. I can inspect or remove either selection. Basket drafts, generated alternatives and grades last only for the running session.

**Acceptance example** — Save a four-section timetable, close the app, restart in the same catalogue mode and reopen the file. The same four choices return. Then try opening an invalid file and confirm the four selections remain.

<a id="uc-13"></a>

### UC-13 · Replace a Section That Filled Up

**User story.** As a student, I want to find and apply a replacement for a section that filled up so I can keep the rest of my timetable and undo the swap if I change my mind.

**Lead** — Leon Ren. [PR #34](https://github.com/efeatalay9/207-course-project/pull/34)

**Primary actor** — Student changing a selected section.

**Preconditions** — The original section is on my timetable. I can request a replacement whenever I need one.

**Trigger** — I choose **Plan → Find Replacement**, select the original section and request options.

**Success outcome** — I can compare alternatives for the same offering and teaching method, swap the one I choose into my timetable and reverse the last swap if needed.

**Main success scenario**

1. The app keeps my other sections in place, checks published links and lists candidates, with timing fits ahead of clashing or uncertain options.
2. I inspect meetings and warnings, select a candidate and choose **Replace**. The grid shows the replacement in place of the original.
3. If I change my mind, I choose **Plan → Undo Replace**. The app reverses the last swap when it can preserve unrelated edits.

**Extensions**

- **1a.** Cancelled and already-selected sections are omitted. If no candidate qualifies, I keep my original timetable.
- **1b.** A section can fit my week and still be full, waitlisted or restricted. I check availability before enrolling.
- **2a.** I can leave the preview without changing anything or deliberately choose a clashing section. Applying requires the original still to be selected and the replacement to be absent from the timetable.
- **3a.** If later edits make reversal unsafe, undo explains why it cannot proceed.

**Acceptance example** — In the September archive, Winter MAT223H1 LEC0301 can be a time fit for LEC0601 while full. Preview it, apply a swap, add an unrelated course, then undo the swap. The unrelated course stays.

<a id="uc-15"></a>

### UC-15 · Export a Timetable to a Calendar

**User story.** As a student, I want to export my scheduled classes to a calendar file so I can see class meetings alongside my other appointments.

**Lead** — Leon Ren. [PR #44](https://github.com/efeatalay9/207-course-project/pull/44)

**Primary actor** — Student planning a timetable.

**Preconditions** — I have a timetable containing a meeting with supported term dates.

**Trigger** — I choose **Plan → Export to Calendar** and a destination.

**Success outcome** — I can import a local .ics file containing the exported class meetings.

**Main success scenario**

1. The app finds the meetings and supported term dates.
2. It writes recurring events in Toronto local time, with the configured class-free dates excluded.
3. It reports what was exported and sections it could not export.

**Extensions**

- **1a.** Unresolved sections and sections without exportable times can be skipped. Summer term dates are unsupported. Alternating weeks, make-up classes and some custom schedules need manual verification.

**Acceptance example** — Export a fall or winter timetable and inspect the recurrence, first/last date and time zone in a calendar. Check the registrar’s dates for unusual meetings.

<a id="uc-16"></a>

### UC-16 · Flag Overlapping Section Times

**User story.** As a student, I want to see which section conflicts with a class I have already selected and when they overlap so I can decide which section to keep.

**Lead** — Matthew Chen. This is Story 4 in the team’s earlier README. [Overlap warnings, PR #17](https://github.com/efeatalay9/207-course-project/pull/17)

**Primary actor** — Student checking a candidate section or reviewing a clash on the timetable.

**Preconditions** — I have a selected class to compare with a search result, or I have selected two classes whose meetings I want to check.

**Trigger** — I search for a course or change my selected sections. The app refreshes warnings automatically.

**Success outcome** — I can identify the two sections, see when they clash and decide whether to keep either or both.

**Main success scenario**

1. I search for a course. The results flag sections that overlap a meeting already on my timetable.
2. I hover over a flagged row to see the other course and section, the session, day and conflicting time.
3. If I add the section, the grid highlights both meetings. If I remove one, the warning about that pair clears from the grid and search results.

**Extensions**

- **1a.** Meetings that only touch at their start and end times have no overlap.
- **1b.** An uncertain recurrence can produce **Possible overlap**. Missing timing information can produce **Check times**.
- **2a.** I can leave the search after reading the warning. Checking a candidate leaves the decision to add it to me.

**Acceptance example** — In the overlap fixture, add CSC108H1 LEC0101 and search CSC148H1. Hover over TUT0101 to identify the clash with the lecture before adding anything. PRA0101 starts as the lecture ends and has no clash. Add TUT0101 to see both flagged meetings, then remove it and check that the warning clears.

## How to read use-case numbers in older PRs

The team numbered README stories and project-plan use cases independently. For example, Story 5 means save and reopen, while UC-05 means find courses that fit. Matthew’s overlap check from Story 4 appears here as UC-16. [Earlier README](https://github.com/efeatalay9/207-course-project/blob/2671a134bdf54bef9ddd35c12b8bcd3e0c114041/README.md?plain=1#L156-L180) · [Initial project vision](initial-project-vision.md)

| Earlier README story and owner | Where to find its implemented work |
| --- | --- |
| 1 · Find course sections — Matthew | [UC-01](#uc-01) covers finding offerings and reading their sections and meeting times. Efe expanded this path with [UC-02](#uc-02) for the full published details. |
| 2 · Add a section and view its meeting times — Jingyan | [UC-03](#uc-03) covers adding the selected section and seeing its scheduled meetings. |
| 3 · View and edit my weekly timetable — Vincent | [UC-04](#uc-04) covers the weekly grid, session selection and removal. [PR #7](https://github.com/efeatalay9/207-course-project/pull/7) |
| 4 · Flag overlapping section times — Matthew | [UC-16](#uc-16) covers the warnings before and after addition. The old README pointed to UC-04 for the grid display. [PR #17](https://github.com/efeatalay9/207-course-project/pull/17) |
| 5 · Save and reopen my timetable — Leon | [UC-12](#uc-12) covers the save/reopen cycle. The team also documented [UC-13](#uc-13) replacement and undo, and [UC-15](#uc-15) calendar export, under Story 5. [PR #32](https://github.com/efeatalay9/207-course-project/pull/32) · [PR #34](https://github.com/efeatalay9/207-course-project/pull/34) · [PR #44](https://github.com/efeatalay9/207-course-project/pull/44) |
| 6 · Find courses that fit my timetable — Matthew | [UC-05](#uc-05) finds complete combinations and lets the student add the one they choose. [PR #36](https://github.com/efeatalay9/207-course-project/pull/36) |
| 7 · Check prerequisites against my completed courses — Jingyan | [UC-07](#uc-07) checks the published prerequisite against the student’s local course and grade entries. [PR #35](https://github.com/efeatalay9/207-course-project/pull/35) |
| 8 · Check walking time between classes — Vincent | [UC-08](#uc-08) compares the walk with the time available between classes. [PR #43](https://github.com/efeatalay9/207-course-project/pull/43) |
| 9 · Compare generated timetables — Efe | [UC-10](#uc-10) generates complete options from the student’s course basket. [UC-11](#uc-11) compares and applies the student’s choice. [PR #50](https://github.com/efeatalay9/207-course-project/pull/50) |

UC-06 and UC-14 refer to proposals in the initial vision. Their numbers remain reserved for historical references.

## Choosing a schedule check

| Student’s question | What stays fixed | What the answer means |
| --- | --- | --- |
| Would this particular section clash? | The classes already selected. | Hovering over a flagged search row identifies the meeting that overlaps. I can decide whether to add the section. |
| Can I add this one course? | All my selected sections, including sections of the candidate course. | Fits My Timetable checks the searched offerings. A verified fit includes required teaching methods and section links. The reviewed data covers four fictional fixture rules and **one** real archived CHM327H1 offering. An empty grid does not establish which components a course requires. |
| How could I arrange these courses together? | Sections on the grid outside my basket. | Generation can rearrange basket sections. Where published requirements are unverified, the student chooses the component types and the result identifies that assumption. A search keeps up to 30 options. An early stop distinguishes “none found yet” from an exhausted search. |
| What can replace this one section? | The other sections on my timetable. | A replacement is for the same offering and teaching method. A timing fit can still be full, waitlisted or restricted. Availability in offering details and the fit label answer different questions. |

## What is saved

A local plan file holds active section selections and available labels that help identify them after restarting. The basket, unselected generation results, last replacement undo and prerequisite form entries last only in the running app. Calendar export creates a separate file of meetings. Academic history and grades are entered locally for a prerequisite check.

## Evidence and handoff

The [README](../README.md) lists the five lead demonstrations, entities, API and run instructions. The [technical guide and use-case code map](implementation-guide.md#use-case-code-map) explains the data and limits behind these behaviours. The [verification guide](testing.md) gives repeatable examples and the measured build results.
