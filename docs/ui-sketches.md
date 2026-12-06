# Timetable screens and use-case walkthrough

These before-and-after examples show what a student sees in the Swing app on `main`, including full course details, the basket and timetable comparison. [Use cases and leads](project-specification.md) · [Lab 7 instructions](quercus-project-guide.md#lab-7-and-milestone-1)

| Before | Student action | After |
| --- | --- | --- |
| Course search is empty | Choose a live session and division, enter a course code, press Search or Enter. | Distinct offerings and their section rows appear. The **Offering** dropdown chooses the course for details or the basket. The **Sections** list chooses the section for manual Add or Check Prerequisites. |
| An offering is selected in the **Offering** dropdown | Click **View full course details**. | A read-only view shows the offering’s published academic and enrolment information and the sections associated with it. |
| A section is selected in search | Click **Add to Timetable**. | The exact selection appears in the timetable list and its timed meetings appear on the grid. The **Remove** control operates on a selected timetable entry. |
| Two meetings overlap in the same session | Inspect the highlighted blocks or the warning on the search row. | Both meetings remain visible. A tooltip distinguishes a definite or possible clash. The walking panel beneath the grid describes transfers for the displayed session. |
| A searched course has a verified set of required components | Enable **Fits My Timetable**, choose one combination, then **Show** or **Add this combination**. | Show selects the relevant search row. Add checks and adds the complete chosen combination. |
| A section row of the offering is highlighted | Click **Check Prerequisites**, enter one course and grade per line and choose whether the history is complete. | The dialog shows the published wording, result and explanation. The active timetable is unaffected. |
| Two offerings have been added to the basket | Open **Course basket**, edit component choices if needed, then choose **Generate timetables**. | The comparison shows the examined combinations, selected option’s sections, conflicts, short breaks and warnings. **Use this timetable** applies that option. |
| A timetable already exists | Open **Plan**. | The menu provides Save Plan, Open Plan, Find Replacement, Undo Replace and Export to Calendar. Replacement requires selecting an option before confirming. |

## Course fit

![Earlier PR 36 fit screen with two complete alternatives and the button to add the selected pair](images/uc05-combinations.png)

This image shows the fit panel from PR #36. The search view on `main` also has an **Offering** dropdown and labels the section list **Sections**. In the small fixture, choosing the second tutorial changes which meetings will be added. Compare the result before and after clicking **Add this combination**. [Fit demo](uc05-course-fit.md#try-the-desktop-flow)

## Timetable comparison

![Timetable comparison showing a Friday ACT240H1 and CHM327H1 overlap](images/timetable-comparison.png)

The Friday pairing lets a reviewer see which sections collide. Selecting a different row updates the explanation. The weekly grid changes when the student explicitly applies an option. [Planner demo](testing.md#repeatable-acceptance-checks)
