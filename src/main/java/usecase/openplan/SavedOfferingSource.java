package usecase.openplan;

import domain.CourseOffering;
import domain.SavedSection;
import java.util.Optional;
import usecase.common.CatalogAccessException;

/**
 * Finds the catalogue offering for a section in an opened plan.
 *
 * <p>After a restart the live catalogue can fetch the offering again using the saved course code,
 * session, and division. Older plans without those details rely on the loaded catalogue data.
 */
public interface SavedOfferingSource {
  /**
   * Finds the offering that owns a saved section, fetching it again if needed.
   *
   * @param saved the saved section and its details
   * @return the offering, or empty if it could not be found using the saved details
   * @throws CatalogAccessException if the catalogue could not be checked, for example offline
   */
  Optional<CourseOffering> find(SavedSection saved) throws CatalogAccessException;
}
