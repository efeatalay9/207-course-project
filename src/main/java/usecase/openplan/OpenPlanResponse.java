package usecase.openplan;

import java.time.Instant;

/**
 * Describes a plan that was opened.
 *
 * @param location where the plan was read from
 * @param sectionCount how many sections are now in the timetable
 * @param savedAt when the plan was originally saved
 */
public record OpenPlanResponse(String location, int sectionCount, Instant savedAt) {}
