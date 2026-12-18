package uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication;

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
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.ScheduleWorkProgrammeApplicationOverviewController;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.action.ScheduleWorkProgrammeApplicationActionItem;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.action.ScheduleWorkProgrammeApplicationActionService;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;

@Component
class ScheduleWorkProgrammeApplicationTypeHandler implements ApplicationTypeHandler {

  private final ScheduleWorkProgrammeApplicationService scheduleWorkProgrammeApplicationService;
  private final ScheduleWorkProgrammeApplicationActionService scheduleWorkProgrammeApplicationActionService;
  private final ScheduleWorkProgrammeApplicationDetailDuplicationService duplicationService;
  private final ScheduleWorkProgrammeApplicationDetailRepository detailRepository;

  ScheduleWorkProgrammeApplicationTypeHandler(
      ScheduleWorkProgrammeApplicationService scheduleWorkProgrammeApplicationService,
      ScheduleWorkProgrammeApplicationActionService scheduleWorkProgrammeApplicationActionService,
      ScheduleWorkProgrammeApplicationDetailDuplicationService duplicationService,
      ScheduleWorkProgrammeApplicationDetailRepository detailRepository
  ) {
    this.scheduleWorkProgrammeApplicationService = scheduleWorkProgrammeApplicationService;
    this.scheduleWorkProgrammeApplicationActionService = scheduleWorkProgrammeApplicationActionService;
    this.duplicationService = duplicationService;
    this.detailRepository = detailRepository;
  }

  @Override
  public ApplicationType supportedType() {
    return ApplicationType.SCHEDULE_AMENDMENT_APPLICATION;
  }

  @Override
  public ApplicationDetail getDetail(UUID applicationDetailId) {
    return scheduleWorkProgrammeApplicationService.getDetailByIdOrThrow(applicationDetailId);
  }

  @Override
  public boolean userCanUseAction(ApplicationDetail detail, ServiceUserDetail user, CommonApplicationAction action) {
    return ScheduleWorkProgrammeApplicationActionItem.fromCommonApplicationAction(action)
        .map(actionItem ->
            scheduleWorkProgrammeApplicationActionService.userCanUseAnyAction(
                asScheduleDetail(detail),
                user,
                List.of(actionItem)
            )
        )
        .orElse(false);
  }

  @Override
  public String getOverviewUrl(ApplicationDetail detail, @Nullable OverviewTab tab) {
    return ReverseRouter.route(on(ScheduleWorkProgrammeApplicationOverviewController.class)
        .renderOverview(detail.getId(), null, null, tab, null));
  }

  @Override
  public ApplicationDetail createUpdateVersion(
      ApplicationDetail detail,
      ServiceUserDetail user,
      @Nullable LocalDate updateDeadlineDate,
      String updateReason
  ) {
    var newDetail = duplicationService.createNewDraftScheduleWorkProgrammeApplicationDetailVersion(
        asScheduleDetail(detail),
        user
    );
    newDetail.setUpdateDeadlineDate(updateDeadlineDate);
    newDetail.setUpdateReason(updateReason);
    detailRepository.save(newDetail);
    return newDetail;
  }

  @Override
  public void withdraw(ApplicationDetail detail, String withdrawalReason) {
    scheduleWorkProgrammeApplicationService.withdraw(asScheduleDetail(detail), withdrawalReason);
  }

  private static ScheduleWorkProgrammeApplicationDetail asScheduleDetail(ApplicationDetail detail) {
    return (ScheduleWorkProgrammeApplicationDetail) detail;
  }
}
