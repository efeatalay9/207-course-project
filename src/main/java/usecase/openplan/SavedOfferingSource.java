package usecase.openplan;

import domain.CourseOffering;
import domain.SavedSection;
import java.util.Optional;
import usecase.common.CatalogAccessException;

/**
 * Finds the catalogue offering for a section in an opened plan.
 *
 * <p>After a restart the live catalogue has not fetched anything yet. An implementation uses the
 * saved course code, session, and division to fetch the offering again, so the timetable can show
 * its meeting times without a manual search.
 */
public interface SavedOfferingSource {
  /**
   * Finds the offering that owns a saved section, fetching it again if needed.
   *
   * @param saved the saved section and its details
   * @return the offering, or empty when the catalogue was checked and no longer has it
   * @throws CatalogAccessException if the catalogue could not be checked, for example offline
   */
  Optional<CourseOffering> find(SavedSection saved) throws CatalogAccessException;
}
