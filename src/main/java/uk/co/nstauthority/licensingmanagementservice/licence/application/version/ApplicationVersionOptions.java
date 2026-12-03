package uk.co.nstauthority.licensingmanagementservice.licence.application.version;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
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
    return allDetails.stream()
        .filter(detail -> detail.hasBeenSubmitted() && viewableStatuses.contains(detail.getStatus()))
        .sorted(Comparator.comparing(ApplicationDetail::getVersionNumber).reversed())
        .collect(StreamUtil.toLinkedHashMap(
            detail -> detail.getId().toString(),
            detail -> "(%d) %s".formatted(
                detail.getVersionNumber(),
                DateFormatUtil.convertToDisplayTextWithTime(detail.getSubmittedDatetime()))
        ));
  }

  public static ApplicationVersionForm getForm(ApplicationDetail currentDetail) {
    var form = new ApplicationVersionForm();
    form.setApplicationDetailId(currentDetail.getId().toString());
    return form;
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
