# U of T Timetable Builder

**Domain** — Education and course planning. This CSC207 Java desktop app helps a University of Toronto student answer a practical question before enrolment. *Which sections can I put in my week?* Search the official timetable, check a prerequisite, see clashes and walks between classes, and save the plan you choose. This is an independent student project. Enrolment and permission decisions belong to U of T.

From a search result, open the offering’s full details or add it to your course basket. Generate timetables for the courses in your basket, compare their overlaps and short breaks, and apply the one you want to your weekly grid. [Planner walkthrough](docs/testing.md#repeatable-acceptance-checks)

## Team and minimum viable product

| Team member | Implemented foundation | Representative student workflow |
| --- | --- | --- |
| Matthew Chen | Course search, code suggestions and overlap warnings | [Find Courses That Fit My Timetable](docs/project-specification.md#uc-05) |
| Jingyan Lin | Adding a selected section and viewing its meeting times | [Check Prerequisites Against My Completed Courses](docs/project-specification.md#uc-07) |
| Vincent He | Weekly grid, session selection and section removal | [Check Walking Time Between Classes](docs/project-specification.md#uc-08) |
| Leon Ren | Saved plans, section replacement and calendar export | [Save and Reopen My Timetable](docs/project-specification.md#uc-12), [Replace a Section That Filled Up](docs/project-specification.md#uc-13) and [Export a Timetable to a Calendar](docs/project-specification.md#uc-15) |
| Efe Atalay | Live catalogue integration and full offering details | [Generate a Timetable](docs/project-specification.md#uc-10) and [Compare Generated Timetables](docs/project-specification.md#uc-11) |

## User stories and use cases

The first nine entries keep the story names, order and leads from the team’s earlier README. Full course details, generation, section replacement and calendar export also have their own entries. Each link opens the detailed use case and an example to try. [How the stories map to earlier PRs](docs/project-specification.md#how-to-read-use-case-numbers-in-older-prs)

| Use case | Lead | As a student, I want to… |
| --- | --- | --- |
| [UC-01 · Find Course Sections](docs/project-specification.md#uc-01) | Matthew | find the offerings, sections and meeting times for a course code so I can choose a section in the right term. |
| [UC-03 · Add a Section and View Its Meeting Times](docs/project-specification.md#uc-03) | Jingyan | add a lecture, tutorial or practical and see when it meets so I can keep track of the sections I have chosen. |
| [UC-04 · View and Edit My Weekly Timetable](docs/project-specification.md#uc-04) | Vincent | see my selected sections on a weekly grid and remove a section so I can adjust my timetable without rebuilding it. |
| [UC-16 · Flag Overlapping Section Times](docs/project-specification.md#uc-16) | Matthew | see which section conflicts with a class I have already selected and when they overlap so I can decide which section to keep. |
| [UC-12 · Save and Reopen My Timetable](docs/project-specification.md#uc-12) | Leon | save my timetable and reopen it after restarting the app so I can continue planning with the sections I chose. |
| [UC-05 · Find Courses That Fit My Timetable](docs/project-specification.md#uc-05) | Matthew | find a complete combination of sections that fits around my existing classes so I can add those sections together if I choose. |
| [UC-07 · Check Prerequisites Against My Completed Courses](docs/project-specification.md#uc-07) | Jingyan | check a published prerequisite against courses and grades I enter so I can tell which requirements I meet and which I need to verify. |
| [UC-08 · Check Walking Time Between Classes](docs/project-specification.md#uc-08) | Vincent | compare the walk between consecutive classes with my available time so I can spot a transfer that may make me late. |
| [UC-11 · Compare Generated Timetables](docs/project-specification.md#uc-11) | Efe | compare the clashes and short breaks in the generated options so I can understand the order and choose the schedule I prefer. |
| [UC-02 · View Full Course Details](docs/project-specification.md#uc-02) | Efe | read the information published for one offering and its sections so I can see which classes and enrolment conditions apply to me. |
| [UC-10 · Generate a Timetable](docs/project-specification.md#uc-10) | Efe | generate complete timetables for the courses and component types I choose in my basket so I can see workable schedules without trying every section by hand. |
| [UC-13 · Replace a Section That Filled Up](docs/project-specification.md#uc-13) | Leon | find and apply a replacement for a section that filled up so I can keep the rest of my timetable and undo the swap if I change my mind. |
| [UC-15 · Export a Timetable to a Calendar](docs/project-specification.md#uc-15) | Leon | export my scheduled classes to a calendar file so I can see class meetings alongside my other appointments. |

## Entities

| Entity | Instance data | Relevant operations |
| --- | --- | --- |
| `CourseOffering` | Offering ID, code, title, campus, sessions, sections, component requirements and published details | `findSection(name)` resolves a choice within the exact offering. |
| `Section` | Name, teaching method, cancellation and TBA flags, meetings, links | `meetings()` lists its times. `linkedSections()` identifies published pairings. |
| `Timetable` | Ordered offering IDs, each with its set of selected section names | `addSection`, `removeSection` and `selections` edit or inspect the active choices. |
| `SavedPlan` | Format version, save time and ordered saved sections | `isSupported()` checks compatibility. `restoreInto(timetable)` restores the selections. |

[Entity classes](src/main/java/domain) · [Class and sequence diagrams](docs/architecture.md)

## API usage and persistence

**U of T Timetable Builder.** The desktop retrieves the session and division choices, suggests course codes after three characters, then fetches the selected code in that scope. On **December 5, 2026**, the packaged Java adapter received **three session choices and eight divisions**, then returned **one Fall 2026 Arts & Science CSC108H1 offering with ten sections**. The team documents the observed HTTP endpoints, inputs and errors. The offline ZIP is a dated copy that can run the demo without contacting U of T. [Team API reference](docs/implementation-guide.md#catalogue-ingestion-and-search) · [Official timetable](https://ttb.utoronto.ca/) · [Official reference-data endpoint](https://api.easi.utoronto.ca/ttb/reference-data) · [Java HTTP client API documentation](https://docs.oracle.com/en/java/javase/17/docs/api/java.net.http/java/net/http/HttpClient.html)

**Local persistence.** Use **Plan → Save Plan** and **Plan → Open Plan** for the selected timetable, including after a restart. Use **Plan → Export to Calendar** to create an `.ics` file. The basket, previews and prerequisite form entries are session-only. See the [file behaviour and limits](docs/implementation-guide.md#local-files-and-calendar-export).

## How to run

From the repository root, use a **full JDK 17**. The Maven wrapper downloads dependencies on the first uncached build. The live desktop also needs network access to U of T.

```sh
./run.sh                              # Desktop, live course search
./run.sh --offline                    # Desktop, September 5 catalogue
./run.sh --catalog examples/fit-courses.json
./run.sh --sample                     # Small catalogue
./run.sh --console                    # Offline course-code lookup
./test.sh                             # JUnit and compiled dependency checks
```

Leon Ren made Checkstyle run automatically during Maven builds and added Spotless for on-demand Java formatting. Run `./mvnw validate` to check production and test code, or `./mvnw spotless:check` to check formatting. [Automatic checks and Spotless, PR #33](https://github.com/efeatalay9/207-course-project/pull/33)

In IntelliJ, open `pom.xml` as a Maven project and run `app.Main` with the repository root as the working directory. On macOS, the root-level **Run Course Search**, **Run Course Fit Demo** and **Run Tests** launchers provide double-click alternatives.

The desktop also has Matthew’s `show cat` shortcut. Enter it in the search box for a cat image and sound, then click the image to dismiss it. [Desktop update, PR #37](https://github.com/efeatalay9/207-course-project/pull/37)

**Try a timetable.** Launch the app with `./run.sh --offline`. Search for Fall **ACT240H1**, inspect its details, and add Lecture and Tutorial to the basket. Add Fall **CHM327H1** with Lecture and Practical. Generate, compare the Thursday and Friday practical choices, and apply one. Save it, restart, and open it again. [Reproducible demos](docs/testing.md) · [Planner screenshot](docs/images/timetable-comparison.png)

## Repository guide

| Where | What to read there |
| --- | --- |
| [Project specification](docs/project-specification.md) · [Initial project vision](docs/initial-project-vision.md) | The specification describes the implemented app and its use-case leads. The vision preserves the original plan, including proposals the team later changed. |
| [Course expectations and full rubric](docs/project-expectations.md) | Course deliverables, presentation criteria, grading bands and individual submission instructions. |
| [Architecture and diagrams](docs/architecture.md) · [Screen walkthrough](docs/ui-sketches.md) | Clean Architecture layers, a UML class diagram, a run-time sequence and examples of the views. |
| [Implementation guide](docs/implementation-guide.md) · [Testing](docs/testing.md) · [Code review guide](docs/code-review.md) | How to trace the code, repeat the checks and review changes. |
| [Production Java](src/main/java) · [Tests](src/test/java) · [Demo data](examples) | Start at `app.Main` for assembly, or use the [use-case code map](docs/implementation-guide.md#use-case-code-map) to trace a student action. |
| [Prerequisite data](reference/prerequisites/README.md) · [Walking and catalogue data](reference/timetable-data/README.md) | Source dates, coverage and cases where the evidence is incomplete. |
| [Course source index](docs/course-resources/README.md) · [Course terminology](docs/course-notes-summary.md) | Searchable course guidance and links to the original materials. |
