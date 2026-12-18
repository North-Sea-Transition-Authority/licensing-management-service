package uk.co.nstauthority.licensingmanagementservice.authorisation.rules.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerMapping;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.authentication.UserDetailService;
import uk.co.nstauthority.licensingmanagementservice.authorisation.SecurityRuleResult;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.AbstractInterceptorRuleTest;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationTypeArgumentResolver;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.LicenceContinuationApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.LicenceContinuationService;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationService;
import uk.co.nstauthority.licensingmanagementservice.teams.RegulatorRoleService;
import uk.co.nstauthority.licensingmanagementservice.teams.Role;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamQueryService;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamRoleTestUtil;

@ExtendWith(MockitoExtension.class)
class InvokingUserCanIssueApplicationDecisionInterceptorRuleTest extends AbstractInterceptorRuleTest {

  private static final ServiceUserDetail USER = ServiceUserDetailTestUtil.newBuilder().withWuaId(7L).build();
  private static final UUID APPLICATION_ID = UUID.randomUUID();

  @Mock
  private UserDetailService userDetailService;

  @Mock
  private TeamQueryService teamQueryService;

  @Mock
  private LicenceContinuationService licenceContinuationService;

  @Mock
  private ScheduleWorkProgrammeApplicationService scheduleWorkProgrammeApplicationService;

  private InvokingUserCanIssueApplicationDecisionInterceptorRule rule;

  private interface TestEndpoints {
    @InvokingUserCanIssueApplicationDecision
    void issueDecision();
  }

  @BeforeEach
  void setUp() {
    rule = new InvokingUserCanIssueApplicationDecisionInterceptorRule(
        userDetailService,
        teamQueryService,
        new RegulatorRoleService(teamQueryService),
        licenceContinuationService,
        scheduleWorkProgrammeApplicationService
    );
  }

  @Test
  void supports() {
    assertThat(rule.supports()).isEqualTo(InvokingUserCanIssueApplicationDecision.class);
  }

  @Test
  void check_whenContinuationIssuerAndIssuingDecision_thenPasses() throws NoSuchMethodException {
    givenRequest(ApplicationType.CONTINUATION_APPLICATION.getUrlSlug(), Role.CONTINUATION_ISSUER);
    givenContinuationWithStatus(ApplicationStatus.ISSUE_DECISION);

    var result = rule.check(getEndpointAnnotation(), request, response);

    assertThat(result.hasRulePassed()).isTrue();
  }

  @Test
  void check_whenContinuationAndUserIsNotContinuationIssuer_thenForbidden() throws NoSuchMethodException {
    givenRequest(ApplicationType.CONTINUATION_APPLICATION.getUrlSlug(), Role.DECISION_ISSUER_OFFSHORE);

    var result = rule.check(getEndpointAnnotation(), request, response);

    assertThat(result).extracting(
        SecurityRuleResult::hasRulePassed,
        SecurityRuleResult::failureStatus,
        SecurityRuleResult::failureMessage
    ).containsExactly(
        false,
        HttpStatus.FORBIDDEN,
        "wuaId 7 cannot issue the decision on %s %s"
            .formatted(ApplicationType.CONTINUATION_APPLICATION.getDisplayName(), APPLICATION_ID)
    );
  }

  @ParameterizedTest
  @EnumSource(value = ApplicationStatus.class, names = "ISSUE_DECISION", mode = EnumSource.Mode.EXCLUDE)
  void check_whenContinuationNotIssuingDecision_thenForbidden(ApplicationStatus status) throws NoSuchMethodException {
    givenRequest(ApplicationType.CONTINUATION_APPLICATION.getUrlSlug(), Role.CONTINUATION_ISSUER);
    givenContinuationWithStatus(status);

    var result = rule.check(getEndpointAnnotation(), request, response);

    assertThat(result.hasRulePassed()).isFalse();
  }

  @ParameterizedTest
  @CsvSource({
      "DECISION_ISSUER_OFFSHORE, SEAWARD_PRODUCTION",
      "DECISION_ISSUER_ONSHORE, LANDWARD_PRODUCTION",
      "DECISION_ISSUER_CARBON_STORAGE, CARBON_STORAGE"
  })
  void check_whenScheduleAmendmentDecisionIssuerForLicenceTypeAndIssuingDecision_thenPasses(
      Role role,
      LicenceType licenceType
  ) throws NoSuchMethodException {
    givenRequest(ApplicationType.SCHEDULE_AMENDMENT_APPLICATION.getUrlSlug(), role);
    givenScheduleAmendment(ApplicationStatus.ISSUE_DECISION, licenceType);

    var result = rule.check(getEndpointAnnotation(), request, response);

    assertThat(result.hasRulePassed()).isTrue();
  }

  @Test
  void check_whenScheduleAmendmentDecisionIssuerForDifferentLicenceType_thenForbidden() throws NoSuchMethodException {
    givenRequest(ApplicationType.SCHEDULE_AMENDMENT_APPLICATION.getUrlSlug(), Role.DECISION_ISSUER_ONSHORE);
    givenScheduleAmendment(ApplicationStatus.ISSUE_DECISION, LicenceType.SEAWARD_PRODUCTION);

    var result = rule.check(getEndpointAnnotation(), request, response);

    assertThat(result).extracting(
        SecurityRuleResult::hasRulePassed,
        SecurityRuleResult::failureStatus,
        SecurityRuleResult::failureMessage
    ).containsExactly(
        false,
        HttpStatus.FORBIDDEN,
        "wuaId 7 cannot issue the decision on %s %s"
            .formatted(ApplicationType.SCHEDULE_AMENDMENT_APPLICATION.getDisplayName(), APPLICATION_ID)
    );
  }

  @Test
  void check_whenScheduleAmendmentAndUserIsContinuationIssuer_thenForbidden() throws NoSuchMethodException {
    givenRequest(ApplicationType.SCHEDULE_AMENDMENT_APPLICATION.getUrlSlug(), Role.CONTINUATION_ISSUER);
    givenScheduleAmendment(ApplicationStatus.ISSUE_DECISION, LicenceType.SEAWARD_PRODUCTION);

    var result = rule.check(getEndpointAnnotation(), request, response);

    assertThat(result.hasRulePassed()).isFalse();
  }

  @Test
  void check_whenScheduleAmendmentNotIssuingDecision_thenForbidden() throws NoSuchMethodException {
    givenRequest(ApplicationType.SCHEDULE_AMENDMENT_APPLICATION.getUrlSlug(), Role.DECISION_ISSUER_OFFSHORE);
    givenScheduleAmendment(ApplicationStatus.DRAFT_DECISION, LicenceType.SEAWARD_PRODUCTION);

    var result = rule.check(getEndpointAnnotation(), request, response);

    assertThat(result.hasRulePassed()).isFalse();
  }

  @Test
  void check_whenLicenceAssignment_thenForbidden() throws NoSuchMethodException {
    givenRequest(ApplicationType.LICENCE_ASSIGNMENT_APPLICATION.getUrlSlug(), Role.DECISION_ISSUER_OFFSHORE);

    var result = rule.check(getEndpointAnnotation(), request, response);

    assertThat(result.hasRulePassed()).isFalse();
  }

  @Test
  void check_whenUnknownApplicationType_thenNotFound() throws NoSuchMethodException {
    when(userDetailService.getUserDetail()).thenReturn(USER);
    when(request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE)).thenReturn(Map.of(
        ApplicationTypeArgumentResolver.APPLICATION_TYPE, "not-an-application-type",
        InvokingUserCanIssueApplicationDecisionInterceptorRule.APPLICATION_ID, APPLICATION_ID.toString()
    ));

    var annotation = getEndpointAnnotation();

    assertThatThrownBy(() -> rule.check(annotation, request, response))
        .isInstanceOf(ResponseStatusException.class)
        .extracting(exception -> ((ResponseStatusException) exception).getStatusCode())
        .isEqualTo(HttpStatus.NOT_FOUND);
  }

  private void givenRequest(String applicationTypeSlug, Role userRole) {
    when(userDetailService.getUserDetail()).thenReturn(USER);
    when(request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE)).thenReturn(Map.of(
        ApplicationTypeArgumentResolver.APPLICATION_TYPE, applicationTypeSlug,
        InvokingUserCanIssueApplicationDecisionInterceptorRule.APPLICATION_ID, APPLICATION_ID.toString()
    ));
    when(teamQueryService.getTeamRolesForUser(USER.wuaId())).thenReturn(Set.of(
        TeamRoleTestUtil.newBuilder().withRole(userRole).withWuaId(USER.wuaId()).build()
    ));
  }

  private void givenContinuationWithStatus(ApplicationStatus status) {
    var detail = new LicenceContinuationApplicationDetail(UUID.randomUUID());
    detail.setStatus(status);
    when(licenceContinuationService.getLatestLicenceContinuationApplicationDetailByApplicationIdOrThrow(APPLICATION_ID))
        .thenReturn(detail);
  }

  private void givenScheduleAmendment(ApplicationStatus status, LicenceType licenceType) {
    var detail = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withStatus(status)
        .withLicenceType(licenceType)
        .build();
    when(scheduleWorkProgrammeApplicationService.getLatestScheduleWorkProgrammeDetailByApplicationIdOrThrow(APPLICATION_ID))
        .thenReturn(detail);
  }

  private InvokingUserCanIssueApplicationDecision getEndpointAnnotation() throws NoSuchMethodException {
    return getAnnotation(
        TestEndpoints.class.getDeclaredMethod("issueDecision"),
        InvokingUserCanIssueApplicationDecision.class
    );
  }
}
