package usecase.exportplan;

/**
 * Says where the student wants to write their calendar file.
 *
 * @param location the chosen location, for example a file path ending in .ics
 */
public record ExportPlanRequest(String location) {}
