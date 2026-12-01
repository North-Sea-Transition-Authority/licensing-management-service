package uk.co.nstauthority.licensingmanagementservice.authorisation.rules.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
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
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationTypeArgumentResolver;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.LicenceContinuationApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.LicenceContinuationService;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.overview.action.LicenceContinuationActionItem;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.overview.action.LicenceContinuationActionService;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationService;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.action.ScheduleWorkProgrammeApplicationActionItem;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overview.action.ScheduleWorkProgrammeApplicationActionService;

@ExtendWith(MockitoExtension.class)
class ApplicationActionEndPointInterceptorRuleTest extends AbstractInterceptorRuleTest {

  private static final ServiceUserDetail USER = ServiceUserDetailTestUtil.newBuilder().build();

  @Mock
  private UserDetailService userDetailService;

  @Mock
  private LicenceContinuationService licenceContinuationService;

  @Mock
  private LicenceContinuationActionService licenceContinuationActionService;

  @Mock
  private ScheduleWorkProgrammeApplicationService scheduleWorkProgrammeApplicationService;

  @Mock
  private ScheduleWorkProgrammeApplicationActionService scheduleWorkProgrammeApplicationActionService;

  @InjectMocks
  private ApplicationActionEndPointInterceptorRule rule;

  private interface TestEndpoints {
    @ApplicationActionEndPointInterceptorRule.ActionEndPoint(
        continuation = LicenceContinuationActionItem.ADD_CASE_NOTE,
        scheduleAmendment = ScheduleWorkProgrammeApplicationActionItem.ADD_CASE_NOTE
    )
    void bothApplicationTypes();

    @ApplicationActionEndPointInterceptorRule.ActionEndPoint(continuation = LicenceContinuationActionItem.ADD_CASE_NOTE)
    void continuationOnly();
  }

  @Test
  void supports() {
    assertThat(rule.supports()).isEqualTo(ApplicationActionEndPointInterceptorRule.ActionEndPoint.class);
  }

  @Test
  void check_whenContinuationAndUserHasAction_thenPasses() throws NoSuchMethodException {
    var applicationDetail = new LicenceContinuationApplicationDetail(UUID.randomUUID());
    givenRequest(ApplicationType.CONTINUATION_APPLICATION, applicationDetail.getId());
    when(licenceContinuationService.getDetailByIdOrThrow(applicationDetail.getId())).thenReturn(applicationDetail);
    when(licenceContinuationActionService.getAvailableUserActionItems(applicationDetail, USER))
        .thenReturn(List.of(LicenceContinuationActionItem.ADD_CASE_NOTE.toActionItemView(applicationDetail)));

    var result = rule.check(getEndpointAnnotation("bothApplicationTypes"), request, response);

    assertThat(result.hasRulePassed()).isTrue();
    verifyNoInteractions(response);
  }

  @Test
  void check_whenScheduleAmendmentAndUserHasAction_thenPasses() throws NoSuchMethodException {
    var applicationDetail = new ScheduleWorkProgrammeApplicationDetail(UUID.randomUUID());
    givenRequest(ApplicationType.SCHEDULE_AMENDMENT_APPLICATION, applicationDetail.getId());
    when(scheduleWorkProgrammeApplicationService.getDetailByIdOrThrow(applicationDetail.getId()))
        .thenReturn(applicationDetail);
    when(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, USER))
        .thenReturn(List.of(ScheduleWorkProgrammeApplicationActionItem.ADD_CASE_NOTE.toActionItemView(applicationDetail)));

    var result = rule.check(getEndpointAnnotation("bothApplicationTypes"), request, response);

    assertThat(result.hasRulePassed()).isTrue();
    verifyNoInteractions(response);
  }

  @Test
  void check_whenUserDoesNotHaveAction_thenForbidden() throws NoSuchMethodException {
    var applicationDetail = new LicenceContinuationApplicationDetail(UUID.randomUUID());
    givenRequest(ApplicationType.CONTINUATION_APPLICATION, applicationDetail.getId());
    when(licenceContinuationService.getDetailByIdOrThrow(applicationDetail.getId())).thenReturn(applicationDetail);
    when(licenceContinuationActionService.getAvailableUserActionItems(applicationDetail, USER))
        .thenReturn(List.of(LicenceContinuationActionItem.REQUEST_UPDATE.toActionItemView(applicationDetail)));

    var result = rule.check(getEndpointAnnotation("bothApplicationTypes"), request, response);

    assertThat(result).extracting(
        SecurityRuleResult::hasRulePassed,
        SecurityRuleResult::failureStatus,
        SecurityRuleResult::failureMessage
    ).containsExactly(
        false,
        HttpStatus.FORBIDDEN,
        "Attempted to use an action the user does not have on %s detail %s"
            .formatted(ApplicationType.CONTINUATION_APPLICATION.getDisplayName(), applicationDetail.getId())
    );
  }

  @Test
  void check_whenEndpointHasNoActionForApplicationType_thenForbidden() throws NoSuchMethodException {
    var applicationDetail = new ScheduleWorkProgrammeApplicationDetail(UUID.randomUUID());
    givenRequest(ApplicationType.SCHEDULE_AMENDMENT_APPLICATION, applicationDetail.getId());
    when(scheduleWorkProgrammeApplicationService.getDetailByIdOrThrow(applicationDetail.getId()))
        .thenReturn(applicationDetail);
    when(scheduleWorkProgrammeApplicationActionService.getAvailableUserActionItems(applicationDetail, USER))
        .thenReturn(List.of(ScheduleWorkProgrammeApplicationActionItem.ADD_CASE_NOTE.toActionItemView(applicationDetail)));

    var result = rule.check(getEndpointAnnotation("continuationOnly"), request, response);

    assertThat(result.hasRulePassed()).isFalse();
    assertThat(result.failureStatus()).isEqualTo(HttpStatus.FORBIDDEN);
  }

  @Test
  void check_whenApplicationTypeUnknown_thenNotFound() throws NoSuchMethodException {
    when(userDetailService.getUserDetail()).thenReturn(USER);
    when(request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE)).thenReturn(Map.of(
        ApplicationTypeArgumentResolver.APPLICATION_TYPE, "not-an-application-type",
        ApplicationDetail.APPLICATION_DETAIL_ID, UUID.randomUUID().toString()
    ));
    var annotation = getEndpointAnnotation("bothApplicationTypes");

    assertThatThrownBy(() -> rule.check(annotation, request, response))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessage("404 NOT_FOUND \"No application type for url slug not-an-application-type\"");
  }

  private void givenRequest(ApplicationType applicationType, UUID applicationDetailId) {
    when(userDetailService.getUserDetail()).thenReturn(USER);
    when(request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE)).thenReturn(Map.of(
        ApplicationTypeArgumentResolver.APPLICATION_TYPE, applicationType.getUrlSlug(),
        ApplicationDetail.APPLICATION_DETAIL_ID, applicationDetailId.toString()
    ));
  }

  private ApplicationActionEndPointInterceptorRule.ActionEndPoint getEndpointAnnotation(String methodName)
      throws NoSuchMethodException {
    return getAnnotation(
        TestEndpoints.class.getDeclaredMethod(methodName),
        ApplicationActionEndPointInterceptorRule.ActionEndPoint.class
    );
  }
}
