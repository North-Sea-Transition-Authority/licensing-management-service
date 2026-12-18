package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication;

import jakarta.annotation.Nullable;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationTypeHandler;
import uk.co.nstauthority.licensingmanagementservice.licence.application.CommonApplicationAction;
import uk.co.nstauthority.licensingmanagementservice.licence.application.caseprocessing.OverviewTab;

@Component
class LicenceAssignmentApplicationTypeHandler implements ApplicationTypeHandler {

  private final LicenceAssignmentApplicationService licenceAssignmentApplicationService;

  LicenceAssignmentApplicationTypeHandler(LicenceAssignmentApplicationService licenceAssignmentApplicationService) {
    this.licenceAssignmentApplicationService = licenceAssignmentApplicationService;
  }

  @Override
  public ApplicationType supportedType() {
    return ApplicationType.LICENCE_ASSIGNMENT_APPLICATION;
  }

  @Override
  public ApplicationDetail getDetail(UUID applicationDetailId) {
    return licenceAssignmentApplicationService.findDetailById(applicationDetailId)
        .orElseThrow(() -> new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "No licence assignment application detail with id %s".formatted(applicationDetailId)
        ));
  }

  @Override
  public boolean userCanUseAction(ApplicationDetail detail, ServiceUserDetail user, CommonApplicationAction action) {
    return false;
  }

  @Override
  public String getOverviewUrl(ApplicationDetail detail, @Nullable OverviewTab tab) {
    throw new IllegalStateException("Licence assignment applications do not have an overview yet");
  }

  @Override
  public ApplicationDetail createUpdateVersion(
      ApplicationDetail detail,
      ServiceUserDetail user,
      @Nullable LocalDate updateDeadlineDate,
      String updateReason
  ) {
    throw new IllegalStateException("Updates cannot be requested on licence assignment applications yet");
  }

  @Override
  public void withdraw(ApplicationDetail detail, String withdrawalReason) {
    throw new IllegalStateException("Licence assignment applications cannot be withdrawn yet");
  }
}
