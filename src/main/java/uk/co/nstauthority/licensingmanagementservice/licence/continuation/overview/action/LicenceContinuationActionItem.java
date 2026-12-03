package uk.co.nstauthority.licensingmanagementservice.licence.continuation.overview.action;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import jakarta.annotation.Nullable;
import java.util.Arrays;
import java.util.Optional;
import java.util.function.Function;
import uk.co.nstauthority.licensingmanagementservice.components.actions.ActionItemView;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.CommonApplicationAction;
import uk.co.nstauthority.licensingmanagementservice.licence.application.casenote.AddCaseNoteController;
import uk.co.nstauthority.licensingmanagementservice.licence.application.requestupdate.RequestUpdateController;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.LicenceContinuationApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.overview.LicenceContinuationApplicationReviewConfirmationController;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.overview.LicenceContinuationApplicationWithdrawConfirmationController;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.util.enumutil.Displayable;

public enum LicenceContinuationActionItem implements Displayable {
  CONFIRM_CONTINUATION(
      "Confirm continuation",
      1,
          detail -> ReverseRouter.route(on(LicenceContinuationApplicationReviewConfirmationController.class)
                                            .renderOverviewConfirmation(detail.getId(), null))
  ),
  WITHDRAW_CONTINUATION(
      "Withdraw",
      2,
          detail -> ReverseRouter.route(on(LicenceContinuationApplicationWithdrawConfirmationController.class)
                                            .renderWithdrawConfirmation(detail.getId(), null))
  ),
  REQUEST_UPDATE(
      "Updates and FIRs",
      3,
          detail -> ReverseRouter.route(on(RequestUpdateController.class)
                                            .render(ApplicationType.CONTINUATION_APPLICATION, detail.getId())),
      CommonApplicationAction.REQUEST_UPDATE
  ),
  ADD_CASE_NOTE(
      "Add a case note",
      4,
          detail -> ReverseRouter.route(on(AddCaseNoteController.class)
                                            .render(ApplicationType.CONTINUATION_APPLICATION, detail.getId())),
      CommonApplicationAction.ADD_CASE_NOTE
  );

  private final String displayName;
  private final int displayOrder;
  private final Function<LicenceContinuationApplicationDetail, String> redirectUrl;
  @Nullable
  private final CommonApplicationAction commonApplicationAction;

  LicenceContinuationActionItem(
      String displayName,
      int displayOrder,
      Function<LicenceContinuationApplicationDetail, String> redirectUrl
  ) {
    this(displayName, displayOrder, redirectUrl, null);
  }

  LicenceContinuationActionItem(
      String displayName,
      int displayOrder,
      Function<LicenceContinuationApplicationDetail, String> redirectUrl,
      @Nullable CommonApplicationAction commonApplicationAction
  ) {
    this.displayName = displayName;
    this.displayOrder = displayOrder;
    this.redirectUrl = redirectUrl;
    this.commonApplicationAction = commonApplicationAction;
  }

  public static Optional<LicenceContinuationActionItem> fromCommonApplicationAction(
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

  public String getActionRedirectUrl(LicenceContinuationApplicationDetail applicationDetail) {
    return redirectUrl.apply(applicationDetail);
  }

  public ActionItemView toActionItemView(LicenceContinuationApplicationDetail applicationDetail, boolean primaryAction) {
    return new ActionItemView(
        displayName,
        displayOrder,
        primaryAction,
        getActionRedirectUrl(applicationDetail),
        null
    );
  }

  public ActionItemView toActionItemView(LicenceContinuationApplicationDetail applicationDetail) {
    return toActionItemView(applicationDetail, false);
  }
}
