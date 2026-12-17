package uk.co.nstauthority.licensingmanagementservice.licence.application.version;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import org.springframework.http.HttpStatus;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;
import uk.co.nstauthority.licensingmanagementservice.formatting.DateFormatUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.util.StreamUtil;

/**
 * Builds and resolves the "Application version" dropdown shown on application overview pages, for any application type.
 */
public final class ApplicationVersionOptions {

  private ApplicationVersionOptions() {
  }

  /**
   * Versions that can be viewed, newest first: submitted versions in one of the viewable statuses. Drafts are never
   * offered.
   */
  public static Map<String, String> getOptions(
      List<ApplicationDetail> allDetails,
      Set<ApplicationStatus> viewableStatuses
  ) {
    return viewableDetails(allDetails, viewableStatuses)
        .sorted(Comparator.comparing(ApplicationDetail::getVersionNumber).reversed())
        .collect(StreamUtil.toLinkedHashMap(
            detail -> detail.getId().toString(),
            detail -> "(%d) %s".formatted(
                detail.getVersionNumber(),
                DateFormatUtil.convertToDisplayTextWithTime(detail.getSubmittedDatetime()))
        ));
  }

  /**
   * The viewable version immediately before the current one, using the same filter as the dropdown.
   */
  public static Optional<ApplicationDetail> getPreviousDetail(
      List<ApplicationDetail> allDetails,
      ApplicationDetail currentDetail,
      Set<ApplicationStatus> viewableStatuses
  ) {
    return viewableDetails(allDetails, viewableStatuses)
        .filter(detail -> detail.getVersionNumber() < currentDetail.getVersionNumber())
        .max(Comparator.comparing(ApplicationDetail::getVersionNumber));
  }

  public static ApplicationVersionForm getForm(ApplicationDetail currentDetail, boolean compareWithPrevious) {
    var form = new ApplicationVersionForm();
    form.setApplicationDetailId(currentDetail.getId().toString());
    form.setCompareWithPrevious(compareWithPrevious);
    return form;
  }

  private static Stream<ApplicationDetail> viewableDetails(
      List<ApplicationDetail> allDetails,
      Set<ApplicationStatus> viewableStatuses
  ) {
    return allDetails.stream()
        .filter(detail -> detail.hasBeenSubmitted() && viewableStatuses.contains(detail.getStatus()));
  }

  /**
   * The detail to redirect to. Only versions offered in the dropdown may be chosen, so the form cannot be used to
   * reach another application.
   */
  public static UUID resolveSelectedDetailId(
      ApplicationVersionForm form,
      UUID currentDetailId,
      Map<String, String> availableOptions
  ) {
    var selectedId = StringUtils.hasText(form.getApplicationDetailId())
        ? form.getApplicationDetailId()
        : currentDetailId.toString();

    if (!availableOptions.containsKey(selectedId)) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
          "Version %s is not available for application detail %s".formatted(selectedId, currentDetailId));
    }

    return UUID.fromString(selectedId);
  }
}
