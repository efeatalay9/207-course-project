package usecase.replacesection;

/**
 * Identifies the selected section that filled up.
 *
 * @param offeringId the offering that owns the section
 * @param sectionName the section name within that offering
 */
public record FindReplacementsRequest(String offeringId, String sectionName) {}
