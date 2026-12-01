package uk.co.nstauthority.licensingmanagementservice.authorisation.rules.application;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.lang.annotation.Annotation;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerMapping;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authentication.UserDetailService;
import uk.co.nstauthority.licensingmanagementservice.authorisation.SecurityRuleResult;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.AccessInterceptorRule;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.AccessInterceptorRuleOrder;
import uk.co.nstauthority.licensingmanagementservice.components.actions.ActionItemView;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationTypeArgumentResolver;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.LicenceContinuationService;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.overview.action.LicenceContinuationActionItem;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.overview.action.LicenceContinuationActionService;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationService;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.action.ScheduleWorkProgrammeApplicationActionItem;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.action.ScheduleWorkProgrammeApplicationActionService;

/**
 * Action check for endpoints shared by every application type, at /application/{applicationType}/{applicationDetailId}.
 * The action service for the application type decides whether the user can use the action, which covers the roles
 * and statuses the action is registered with.
 */
@Component
@Order(AccessInterceptorRuleOrder.ENTITY_STATE)
public class ApplicationActionEndPointInterceptorRule implements AccessInterceptorRule {

  private final UserDetailService userDetailService;
  private final LicenceContinuationService licenceContinuationService;
  private final LicenceContinuationActionService licenceContinuationActionService;
  private final ScheduleWorkProgrammeApplicationService scheduleWorkProgrammeApplicationService;
  private final ScheduleWorkProgrammeApplicationActionService scheduleWorkProgrammeApplicationActionService;

  public ApplicationActionEndPointInterceptorRule(
      UserDetailService userDetailService,
      LicenceContinuationService licenceContinuationService,
      LicenceContinuationActionService licenceContinuationActionService,
      ScheduleWorkProgrammeApplicationService scheduleWorkProgrammeApplicationService,
      ScheduleWorkProgrammeApplicationActionService scheduleWorkProgrammeApplicationActionService
  ) {
    this.userDetailService = userDetailService;
    this.licenceContinuationService = licenceContinuationService;
    this.licenceContinuationActionService = licenceContinuationActionService;
    this.scheduleWorkProgrammeApplicationService = scheduleWorkProgrammeApplicationService;
    this.scheduleWorkProgrammeApplicationActionService = scheduleWorkProgrammeApplicationActionService;
  }

  @Override
  public Class<? extends Annotation> supports() {
    return ActionEndPoint.class;
  }

  @Override
  public SecurityRuleResult check(
      Object annotation,
      HttpServletRequest request,
      HttpServletResponse response
  ) {
    var actionEndPoint = (ActionEndPoint) annotation;
    var serviceUserDetail = userDetailService.getUserDetail();
    var applicationType = getApplicationTypeFromRequest(request);
    var applicationDetailId = getPathVariableEntityIdFromRequest(request, ApplicationDetail.class);

    var userCanUseAction = switch (applicationType) {
      case CONTINUATION_APPLICATION -> userCanUseContinuationAction(
          actionEndPoint.continuation(), applicationDetailId, serviceUserDetail);
      case SCHEDULE_AMENDMENT_APPLICATION -> userCanUseScheduleAmendmentAction(
          actionEndPoint.scheduleAmendment(), applicationDetailId, serviceUserDetail);
      case LICENCE_ASSIGNMENT_APPLICATION -> false;
    };

    if (!userCanUseAction) {
      var errorMessage = "Attempted to use an action the user does not have on %s detail %s".formatted(
          applicationType.getDisplayName(),
          applicationDetailId
      );
      return SecurityRuleResult.checkFailedWithStatusAndMessage(HttpStatus.FORBIDDEN, errorMessage);
    }

    return SecurityRuleResult.continueAsNormal();
  }

  private boolean userCanUseContinuationAction(
      LicenceContinuationActionItem[] actionItems,
      UUID applicationDetailId,
      ServiceUserDetail serviceUserDetail
  ) {
    var applicationDetail = licenceContinuationService.getDetailByIdOrThrow(applicationDetailId);
    var expectedActionItems = Arrays.stream(actionItems)
        .map(actionItem -> actionItem.toActionItemView(applicationDetail))
        .toList();
    var userActionItems = licenceContinuationActionService.getAvailableUserActionItems(
        applicationDetail, serviceUserDetail);
    return userHasAnyExpectedActionItem(expectedActionItems, userActionItems);
  }

  private boolean userCanUseScheduleAmendmentAction(
      ScheduleWorkProgrammeApplicationActionItem[] actionItems,
      UUID applicationDetailId,
      ServiceUserDetail serviceUserDetail
  ) {
    var applicationDetail = scheduleWorkProgrammeApplicationService.getDetailByIdOrThrow(applicationDetailId);
    var expectedActionItems = Arrays.stream(actionItems)
        .map(actionItem -> actionItem.toActionItemView(applicationDetail))
        .toList();
    var userActionItems = scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(
        applicationDetail, serviceUserDetail);
    return userHasAnyExpectedActionItem(expectedActionItems, userActionItems);
  }

  private boolean userHasAnyExpectedActionItem(
      List<ActionItemView> expectedActionItems,
      List<ActionItemView> userActionItems
  ) {
    return expectedActionItems.stream()
        .anyMatch(expectedActionItem -> containsMatchingActionItem(userActionItems, expectedActionItem));
  }

  private boolean containsMatchingActionItem(List<ActionItemView> actionItems, ActionItemView expected) {
    return actionItems.stream()
        .anyMatch(actual -> actionItemsMatch(actual, expected));
  }

  private boolean actionItemsMatch(ActionItemView actual, ActionItemView expected) {
    return Objects.equals(actual.displayName(), expected.displayName())
        && Objects.equals(actual.displayOrder(), expected.displayOrder())
        && Objects.equals(actual.url(), expected.url());
  }

  @SuppressWarnings("unchecked")
  private ApplicationType getApplicationTypeFromRequest(HttpServletRequest request) {
    var pathVariables = (Map<String, String>) request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
    var urlSlug = pathVariables.get(ApplicationTypeArgumentResolver.APPLICATION_TYPE);
    return ApplicationType.getByUrlSlug(urlSlug)
        .orElseThrow(() -> new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "No application type for url slug %s".formatted(urlSlug)
        ));
  }

  /**
   * The action items this endpoint belongs to, per application type. An application type with no action items
   * cannot use the endpoint.
   */
  @Retention(RetentionPolicy.RUNTIME)
  @Target({ElementType.TYPE, ElementType.METHOD})
  public @interface ActionEndPoint {

    LicenceContinuationActionItem[] continuation() default {};

    ScheduleWorkProgrammeApplicationActionItem[] scheduleAmendment() default {};
  }
}
