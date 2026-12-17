package uk.co.nstauthority.licensingmanagementservice.licence.application.version;

import java.util.Map;
import java.util.Optional;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationDetail;

/**
 * The viewable versions of an application, resolved from a single lookup.
 *
 * @param options        dropdown options keyed by detail id, newest first
 * @param previousDetail the viewable version immediately before the current one, if any
 */
public record ApplicationVersions(Map<String, String> options, Optional<ApplicationDetail> previousDetail) {

  public boolean canDiffWithPrevious(ApplicationDetail currentDetail) {
    return options.containsKey(currentDetail.getId().toString()) && previousDetail.isPresent();
  }
}
