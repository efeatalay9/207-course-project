package usecase.openplan;

/**
 * Says which saved plan the student wants to open.
 *
 * @param location the plan's location, for example a file path
 */
public record OpenPlanRequest(String location) {}
