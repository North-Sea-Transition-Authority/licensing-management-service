package uk.co.nstauthority.licensingmanagementservice.licence.continuation;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import jakarta.annotation.Nullable;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationTypeHandler;
import uk.co.nstauthority.licensingmanagementservice.licence.application.CommonApplicationAction;
import uk.co.nstauthority.licensingmanagementservice.licence.application.caseprocessing.OverviewTab;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.overview.LicenceContinuationApplicationOverviewController;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.overview.action.LicenceContinuationActionItem;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.overview.action.LicenceContinuationActionService;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

@Component
class LicenceContinuationApplicationTypeHandler implements ApplicationTypeHandler {

  private final LicenceContinuationService licenceContinuationService;
  private final LicenceContinuationActionService licenceContinuationActionService;
  private final LicenceContinuationApplicationDetailDuplicationService duplicationService;
  private final LicenceContinuationApplicationDetailRepository detailRepository;

  LicenceContinuationApplicationTypeHandler(
      LicenceContinuationService licenceContinuationService,
      LicenceContinuationActionService licenceContinuationActionService,
      LicenceContinuationApplicationDetailDuplicationService duplicationService,
      LicenceContinuationApplicationDetailRepository detailRepository
  ) {
    this.licenceContinuationService = licenceContinuationService;
    this.licenceContinuationActionService = licenceContinuationActionService;
    this.duplicationService = duplicationService;
    this.detailRepository = detailRepository;
  }

  @Override
  public ApplicationType supportedType() {
    return ApplicationType.CONTINUATION_APPLICATION;
  }

  @Override
  public ApplicationDetail getDetail(UUID applicationDetailId) {
    return licenceContinuationService.getDetailByIdOrThrow(applicationDetailId);
  }

  @Override
  public boolean userCanUseAction(ApplicationDetail detail, ServiceUserDetail user, CommonApplicationAction action) {
    return LicenceContinuationActionItem.fromCommonApplicationAction(action)
        .map(actionItem ->
            licenceContinuationActionService.userCanUseAnyAction(
                asContinuationDetail(detail),
                user,
                List.of(actionItem)
            )
        )
        .orElse(false);
  }

  @Override
  public String getOverviewUrl(ApplicationDetail detail, @Nullable OverviewTab tab) {
    return ReverseRouter.route(on(LicenceContinuationApplicationOverviewController.class)
        .renderOverview(detail.getId(), null, null, tab, null));
  }

  @Override
  public ApplicationDetail createUpdateVersion(
      ApplicationDetail detail,
      ServiceUserDetail user,
      @Nullable LocalDate updateDeadlineDate,
      String updateReason
  ) {
    var newDetail = duplicationService.createNewDraftLicenceContinuationApplicationDetailVersion(
        asContinuationDetail(detail),
        user
    );
    newDetail.setUpdateDeadlineDate(updateDeadlineDate);
    newDetail.setUpdateReason(updateReason);
    detailRepository.save(newDetail);
    return newDetail;
  }

  @Override
  public void withdraw(ApplicationDetail detail, String withdrawalReason) {
    throw new IllegalStateException("Continuation applications are withdrawn through their own withdraw page");
  }

  private static LicenceContinuationApplicationDetail asContinuationDetail(ApplicationDetail detail) {
    return (LicenceContinuationApplicationDetail) detail;
  }
}
