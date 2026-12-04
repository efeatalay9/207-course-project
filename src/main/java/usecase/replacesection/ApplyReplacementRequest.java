package usecase.replacesection;

/**
 * Says which section to drop and which section of the same offering to add instead.
 *
 * @param offeringId the offering that owns both sections
 * @param oldSection the section that filled up
 * @param newSection the replacement section
 */
public record ApplyReplacementRequest(String offeringId, String oldSection, String newSection) {}
