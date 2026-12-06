# Architecture and design diagrams

Follow one student action first. A student selects a section and asks **Check Prerequisites**. The Swing form knows how to collect course codes and grades. The use case knows which evaluation to request. A presenter turns the answer into a status the student can read. The same prerequisite rules can be tested with no window open.

## Dependency direction

| CSC207 layer | Project package | Responsibility and example |
| --- | --- | --- |
| Entities | `domain` | Course and timetable concepts. `Timetable` owns section selection and `MeetingOverlap` compares a pair of meetings. |
| Use Cases | `usecase` | Interactors coordinate a student goal. They declare the Input Boundary, Output Boundary and the data access interfaces they need. `CheckPrerequisitesInteractor` depends on `PrerequisiteEvaluator`. |
| Interface Adapters | `interfaceadapter` | A Controller builds input data and calls the Input Boundary. A Presenter implements the Output Boundary and prepares a View Model or presentation state. |
| Frameworks and Drivers | `view`, concrete `dataaccess`, and the Swing, HTTP and file mechanisms | Swing views handle events and render state. Concrete Data Access classes implement the inner Data Access Interfaces and translate HTTP, JSON or files. The two classes in `app` assemble the concrete objects. The outer code chooses the live or offline catalogue. |

Under the **Dependency Rule**, a presenter can receive a call from an interactor because the *interface* for that call belongs to the use-case layer. The direction of a run-time call and the direction of a source-code dependency can differ. The compiled dependency test checks allowed package references for each layer. It does not determine whether the team chose the right responsibilities within a package. [Dependency test](../src/test/java/architecture/ArchitectureTest.java) · [Application wiring](../src/main/java/app/Main.java) · [Course Chapter 11](https://github.com/CSC207-UofT/207-course-notes/blob/main/11-clean-architecture.md)

### Package dependency diagram

Arrows show which packages may refer to which other packages. The dashed arrows represent the wiring in the outer application. Use the sequence diagram below to trace the calls made after the user presses a button.

```mermaid
flowchart LR
    Main["app · assembly"] -.-> View["view · Frameworks and Drivers"]
    Main -.-> Data["dataaccess · Frameworks and Drivers"]
    Main -.-> Adapter["interfaceadapter · Interface Adapters"]
    Main -.-> Use["usecase · Use Cases"]
    View --> Adapter
    Adapter --> Use
    Adapter --> Domain["domain · Entities"]
    Data --> Use
    Data --> Domain
    Use --> Domain
```

## UML class diagram

This slice shows the actual types involved in UC-07. The dotted arrow with a hollow triangle means *implements*. The normal arrow denotes an association to an object used by its source.

```mermaid
classDiagram
    class CheckPrerequisitesInputBoundary {
        <<interface>>
        +execute(request)
    }
    class CheckPrerequisitesOutputBoundary {
        <<interface>>
        +present(evaluation)
    }
    class PrerequisiteEvaluator {
        <<interface>>
        +evaluate(request)
    }
    SearchView --> CheckPrerequisitesController
    SearchView --> CheckPrerequisitesViewModel
    CheckPrerequisitesController --> CheckPrerequisitesInputBoundary
    CheckPrerequisitesInteractor ..|> CheckPrerequisitesInputBoundary
    CheckPrerequisitesInteractor --> PrerequisiteEvaluator
    ArchivedPrerequisiteEvaluator ..|> PrerequisiteEvaluator
    CheckPrerequisitesInteractor --> CheckPrerequisitesOutputBoundary
    CheckPrerequisitesPresenter ..|> CheckPrerequisitesOutputBoundary
    CheckPrerequisitesPresenter --> CheckPrerequisitesViewModel
```

For the weekly timetable, one `CourseOffering` contains many `Section` objects. A section contains zero or more `MeetingTime` objects and published links to other sections. `Timetable` holds an ordered set of `SelectedSection` keys. Each key consists of an offering ID and section name. Using the two parts distinguishes LEC0101 in two different offerings. [Entities](../src/main/java/domain)

## Sequence diagram

This is the main success scenario after the student confirms the history form. The outer evaluator loads the bundled rules at startup. Each click then uses those rules locally.

```mermaid
sequenceDiagram
    actor Student
    participant V as SearchView
    participant C as CheckPrerequisitesController
    participant I as CheckPrerequisitesInteractor
    participant E as ArchivedPrerequisiteEvaluator
    participant P as CheckPrerequisitesPresenter
    participant M as CheckPrerequisitesViewModel
    Student->>V: Submit completed courses and grades
    V->>C: check(offering, history, catalogue evidence)
    C->>I: execute(request) through Input Boundary
    I->>E: evaluate(request) through PrerequisiteEvaluator
    E-->>I: PrerequisiteEvaluation
    I->>P: present(evaluation) through Output Boundary
    P->>M: update(status, wording, explanation)
    V->>M: Read the three display fields
    V-->>Student: Show the result
```

A live offering whose prerequisite wording changed takes the same path. The evaluation returns **Needs review** with the current evidence. A test can supply a fake evaluator and capture the response with a test presenter. [Interactor](../src/main/java/usecase/checkprerequisites/CheckPrerequisitesInteractor.java) · [Presenter](../src/main/java/interfaceadapter/checkprerequisites/CheckPrerequisitesPresenter.java) · [Interactor test](../src/test/java/usecase/checkprerequisites/CheckPrerequisitesInteractorTest.java)

## SOLID and an extension point

- **Dependency Inversion Principle.** The walking interactor depends on `WalkingRouteGateway` and `TransitionAllowance`. The file adapter implements the route interface. `Main` supplies the data source and the ten-minute allowance. A test can change either without creating a file or a window. [Walking use case](../src/main/java/usecase/walkingtime/CheckWalkingTimeInteractor.java) · [Gateway](../src/main/java/dataaccess/walking/JsonWalkingRouteGateway.java)
- **Interface Segregation Principle.** Code completion depends on `CourseCodeIndex`. Code search depends on `CourseCatalog`. The weekly grid needs `OfferingLookup` to resolve an exact ID. An offline catalogue or a test double can provide the operations needed by its caller. [Autocomplete boundary](../src/main/java/usecase/suggestcoursecodes/CourseCodeIndex.java) · [Search boundary](../src/main/java/usecase/searchcourses/CourseCatalog.java) · [Offering lookup](../src/main/java/usecase/viewtimetable/OfferingLookup.java)
- **Liskov Substitution Principle.** Both catalogue implementations return an empty result when an offering ID is absent from the data they have loaded. The same live offering can produce an empty result before a course search and a match afterwards. The weekly timetable keeps the student’s selection in both cases. [Live lookup test](../src/test/java/dataaccess/catalog/TtbCourseCatalogTest.java)
- **Strategy and extensibility.** `ExactGapAllowance` and `TenMinuteStartAllowance` already implement two ways of calculating time available for a walk. Swapping the injected strategy changes the rule without rewriting the walking interactor. The desktop uses the ten-minute strategy. The alternatives make a concrete extension example for the presentation. [Strategies and their tests](../src/test/java/usecase/walkingtime/TransitionAllowanceTest.java)

## Pattern for the presentation

A prerequisite can itself contain prerequisites. The team uses a **Composite structure** to represent nested requirements. A single course threshold is a leaf. `All`, `Any` and `Conditional` contain children through the same `PrerequisiteRule` type. For CSC207H1, an `Any` group succeeds when just one of its four course alternatives meets the grade cutoff. The evaluator recursively visits children. The operation lives in `RuleEvaluator` rather than in each node, a design tradeoff worth explaining. Adding a new kind of rule also requires updating that evaluator. [Rule types](../src/main/java/usecase/checkprerequisites/PrerequisiteRule.java) · [Evaluation](../src/main/java/usecase/checkprerequisites/RuleEvaluator.java) · [Team tests](../src/test/java/usecase/checkprerequisites/RuleEvaluatorTest.java)

The six main examples in the course notes include Strategy. Use the prerequisite structure to explain a team-specific design beyond those six, and check the TA’s interpretation before claiming the highest design band. A working example and its drawback give the audience something concrete to assess. [Pattern criterion](project-expectations.md#design-pattern-expectation)

## Tracing the other actions

Start at the corresponding package under `usecase` and find where `app.Main` or `app.SearchApplication` wires its Controller and Presenter. `view.SearchView` hosts course discovery, `WeeklyTimetablePanel` hosts the active grid, `TimetablePlannerPanel` hosts generation and choice, and `PlanMenuBar` connects local files and replacement. [Source map and algorithms](implementation-guide.md) · [Read-only fit checker and direct add](uc05-course-fit.md)

The generation Presenter also serves as the View Model for one search. The Swing panel reads its summary, option labels and details directly. Each background search gets its own Presenter, so a cancelled search and its replacement keep separate results. The Controller holds the course basket while the window is open. [Generation controller](../src/main/java/interfaceadapter/generatetimetable/GenerateTimetablesController.java) · [Planner panel](../src/main/java/view/TimetablePlannerPanel.java)
