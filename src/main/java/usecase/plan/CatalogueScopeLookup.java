package usecase.plan;

import java.util.Optional;
import usecase.common.CatalogueScope;

/**
 * Tells the save use case which live catalogue search found an offering.
 *
 * <p>The live catalogue only returns an offering inside a term and division, so a saved plan keeps
 * that scope to fetch the offering again after a restart. An offline catalogue has no scope.
 */
@FunctionalInterface
public interface CatalogueScopeLookup {
  /**
   * Returns the term and division of the search that found the offering.
   *
   * @param offeringId the offering stored in the timetable
   * @return the scope, or empty when it is unknown or not needed
   */
  Optional<CatalogueScope> scopeOf(String offeringId);

  /**
   * Returns a lookup for catalogues that do not use scopes, such as an offline file.
   *
   * @return a lookup that always answers empty
   */
  static CatalogueScopeLookup none() {
    return offeringId -> Optional.empty();
  }
}
