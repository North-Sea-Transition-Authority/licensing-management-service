package uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.action;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import jakarta.annotation.Nullable;
import java.util.Arrays;
import java.util.Optional;
import java.util.function.Function;
import uk.co.nstauthority.licensingmanagementservice.components.actions.ActionItemView;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.CommonApplicationAction;
import uk.co.nstauthority.licensingmanagementservice.licence.application.casenote.AddCaseNoteController;
import uk.co.nstauthority.licensingmanagementservice.licence.application.letter.ApplicationLetterController;
import uk.co.nstauthority.licensingmanagementservice.licence.application.requestupdate.RequestUpdateController;
import uk.co.nstauthority.licensingmanagementservice.licence.application.withdraw.ApplicationWithdrawController;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.sendback.SendBackDecisionController;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.steward.AllocateStewardController;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.uploaddsp.UploadDspController;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.recordofdecision.CorrectRecordOfDecisionController;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.recordofdecision.RecordOfDecisionTaskListController;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.recordofdecision.StartRecordOfDecisionController;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.util.enumutil.Displayable;

public enum ScheduleWorkProgrammeApplicationActionItem implements Displayable {
  PREPARE_DECISION_LETTER(
      "Prepare decision letter",
      10,
          detail -> ReverseRouter.route(on(ApplicationLetterController.class).renderEditLetterOverview(
              ApplicationType.SCHEDULE_AMENDMENT_APPLICATION,
              detail.getScheduleWorkProgrammeApplication().getId()))
  ),
  SEND_BACK_TO_RECORD_DECISION(
      "Send back to record decision",
      20,
          detail -> ReverseRouter.route(on(SendBackDecisionController.class)
              .renderSendBackToRecordDecision(detail.getId(), null))
  ),
  ALLOCATE_STEWARD(
      "Allocate steward",
      10,
          detail -> ReverseRouter.route(on(AllocateStewardController.class).render(detail.getId(), null))
  ),
  UPLOAD_DSP(
      "Upload DSP",
      20,
          detail -> ReverseRouter.route(on(UploadDspController.class).render(detail.getId(), null))
  ),
  RECORD_DECISION(
      "Record a decision",
      30,
          detail -> ReverseRouter.route(on(StartRecordOfDecisionController.class)
              .render(detail.getId(), null))
  ),
  CORRECT_DECISION_RECORD(
      "Correct decision record",
      30,
          detail -> ReverseRouter.route(on(CorrectRecordOfDecisionController.class)
              .correct(detail.getId(), null, null))
  ),
  RESUME_DRAFT_DECISION(
      "Resume draft decision",
      35,
          detail -> ReverseRouter.route(on(RecordOfDecisionTaskListController.class)
              .getTaskList(detail.getId(), null, null))
  ),
  REQUEST_UPDATE(
      "Updates and FIRs",
      40,
          detail -> ReverseRouter.route(on(RequestUpdateController.class)
              .render(ApplicationType.SCHEDULE_AMENDMENT_APPLICATION, detail.getId())),
      CommonApplicationAction.REQUEST_UPDATE
  ),
  ADD_CASE_NOTE(
      "Add a case note",
      50,
          detail -> ReverseRouter.route(on(AddCaseNoteController.class)
              .render(ApplicationType.SCHEDULE_AMENDMENT_APPLICATION, detail.getId())),
      CommonApplicationAction.ADD_CASE_NOTE
  ),
  SEND_BACK_TO_ISSUE_DECISION(
      "Send back to issue decision",
      45,
          detail -> ReverseRouter.route(on(SendBackDecisionController.class)
              .renderSendBackToIssueDecision(detail.getId(), null))
  ),
  WITHDRAW(
      "Withdraw",
      60,
          detail -> ReverseRouter.route(on(ApplicationWithdrawController.class)
              .render(ApplicationType.SCHEDULE_AMENDMENT_APPLICATION, detail.getId())),
      CommonApplicationAction.WITHDRAW
  );

  private final String displayName;
  private final int displayOrder;
  private final Function<ScheduleWorkProgrammeApplicationDetail, String> redirectUrl;
  @Nullable
  private final CommonApplicationAction commonApplicationAction;

  ScheduleWorkProgrammeApplicationActionItem(
      String displayName,
      int displayOrder,
      Function<ScheduleWorkProgrammeApplicationDetail, String> redirectUrl
  ) {
    this(displayName, displayOrder, redirectUrl, null);
  }

  ScheduleWorkProgrammeApplicationActionItem(
      String displayName,
      int displayOrder,
      Function<ScheduleWorkProgrammeApplicationDetail, String> redirectUrl,
      @Nullable CommonApplicationAction commonApplicationAction
  ) {
    this.displayName = displayName;
    this.displayOrder = displayOrder;
    this.redirectUrl = redirectUrl;
    this.commonApplicationAction = commonApplicationAction;
  }

  public static Optional<ScheduleWorkProgrammeApplicationActionItem> fromCommonApplicationAction(
      CommonApplicationAction commonApplicationAction
  ) {
    return Arrays.stream(values())
        .filter(actionItem -> actionItem.commonApplicationAction == commonApplicationAction)
        .findFirst();
  }

  @Override
  public String getDisplayName() {
    return displayName;
  }

  @Override
  public int getDisplayOrder() {
    return displayOrder;
  }

  public String getActionRedirectUrl(ScheduleWorkProgrammeApplicationDetail applicationDetail) {
    return redirectUrl.apply(applicationDetail);
  }

  public ActionItemView toActionItemView(ScheduleWorkProgrammeApplicationDetail applicationDetail, boolean primaryAction) {
    return new ActionItemView(
        displayName,
        displayOrder,
        primaryAction,
        getActionRedirectUrl(applicationDetail),
        null
    );
  }

  public ActionItemView toActionItemView(ScheduleWorkProgrammeApplicationDetail applicationDetail) {
    return toActionItemView(applicationDetail, false);
  }
}
