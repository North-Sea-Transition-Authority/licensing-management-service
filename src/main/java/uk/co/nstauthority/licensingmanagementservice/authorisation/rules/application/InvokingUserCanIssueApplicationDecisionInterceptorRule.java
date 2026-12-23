package uk.co.nstauthority.licensingmanagementservice.authorisation.rules.application;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.lang.annotation.Annotation;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerMapping;
import uk.co.nstauthority.licensingmanagementservice.authentication.UserDetailService;
import uk.co.nstauthority.licensingmanagementservice.authorisation.SecurityRuleResult;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.AccessInterceptorRule;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.AccessInterceptorRuleOrder;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationTypeArgumentResolver;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.LicenceContinuationService;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationService;
import uk.co.nstauthority.licensingmanagementservice.teams.RegulatorRoleService;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamQueryService;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamRole;

@Component
@Order(AccessInterceptorRuleOrder.ENTITY_ACCESS)
public class InvokingUserCanIssueApplicationDecisionInterceptorRule implements AccessInterceptorRule {

  static final String APPLICATION_ID = "applicationId";

  private final UserDetailService userDetailService;
  private final TeamQueryService teamQueryService;
  private final RegulatorRoleService regulatorRoleService;
  private final LicenceContinuationService licenceContinuationService;
  private final ScheduleWorkProgrammeApplicationService scheduleWorkProgrammeApplicationService;

  public InvokingUserCanIssueApplicationDecisionInterceptorRule(
      UserDetailService userDetailService,
      TeamQueryService teamQueryService,
      RegulatorRoleService regulatorRoleService,
      LicenceContinuationService licenceContinuationService,
      ScheduleWorkProgrammeApplicationService scheduleWorkProgrammeApplicationService
  ) {
    this.userDetailService = userDetailService;
    this.teamQueryService = teamQueryService;
    this.regulatorRoleService = regulatorRoleService;
    this.licenceContinuationService = licenceContinuationService;
    this.scheduleWorkProgrammeApplicationService = scheduleWorkProgrammeApplicationService;
  }

  @Override
  public Class<? extends Annotation> supports() {
    return InvokingUserCanIssueApplicationDecision.class;
  }

  @Override
  public SecurityRuleResult check(
      Object annotation,
      HttpServletRequest request,
      HttpServletResponse response
  ) {
    var wuaId = userDetailService.getUserDetail().wuaId();
    var applicationType = getApplicationTypeFromRequest(request);
    var applicationId = getPathVariableEntityIdFromRequest(request, APPLICATION_ID);
    var teamRoles = teamQueryService.getTeamRolesForUser(wuaId);

    var canIssueDecision = switch (applicationType) {
      case CONTINUATION_APPLICATION -> regulatorRoleService.isContinuationIssuer(teamRoles)
          && isIssuingDecision(licenceContinuationService
              .getLatestLicenceContinuationApplicationDetailByApplicationIdOrThrow(applicationId)
              .getStatus());
      case SCHEDULE_AMENDMENT_APPLICATION -> canIssueScheduleAmendmentDecision(teamRoles, applicationId);
      case LICENCE_ASSIGNMENT_APPLICATION -> false;
    };

    if (!canIssueDecision) {
      return SecurityRuleResult.checkFailedWithStatusAndMessage(
          HttpStatus.FORBIDDEN,
          "wuaId %s cannot issue the decision on %s %s".formatted(
              wuaId,
              applicationType.getDisplayName(),
              applicationId
          )
      );
    }

    return SecurityRuleResult.continueAsNormal();
  }

  private boolean canIssueScheduleAmendmentDecision(Set<TeamRole> teamRoles, UUID applicationId) {
    var detail = scheduleWorkProgrammeApplicationService
        .getLatestScheduleWorkProgrammeDetailByApplicationIdOrThrow(applicationId);

    return regulatorRoleService.isDecisionIssuerFor(teamRoles, detail.getLicence().getType())
        && isIssuingDecision(detail.getStatus());
  }

  private static boolean isIssuingDecision(ApplicationStatus status) {
    return status == ApplicationStatus.ISSUE_DECISION;
  }

  @SuppressWarnings("unchecked")
  private static ApplicationType getApplicationTypeFromRequest(HttpServletRequest request) {
    var pathVariables = (Map<String, String>) request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
    var urlSlug = pathVariables.get(ApplicationTypeArgumentResolver.APPLICATION_TYPE);
    return ApplicationType.getByUrlSlug(urlSlug)
        .orElseThrow(() -> new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "No application type for url slug %s".formatted(urlSlug)
        ));
  }
}
