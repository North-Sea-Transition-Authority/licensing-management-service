package uk.co.nstauthority.licensingmanagementservice.authorisation.rules.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.servlet.HandlerMapping;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.authentication.UserDetailService;
import uk.co.nstauthority.licensingmanagementservice.authorisation.SecurityRuleResult;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.AbstractInterceptorRuleTest;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationAccessService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationTypeArgumentResolver;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationTypeHandler;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationTypeHandlerRegistry;
import uk.co.nstauthority.licensingmanagementservice.licence.licenceresponsibleorganisation.LicenceResponsibleOrganisationService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.LicenceScheduleTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailTestUtil;

@ExtendWith(MockitoExtension.class)
class InvokingUserCanAccessApplicationInterceptorRuleTest extends AbstractInterceptorRuleTest {

  private static final ServiceUserDetail USER = ServiceUserDetailTestUtil.newBuilder().withWuaId(5L).build();
  private static final Map<Integer, Integer> ORG_UNIT_TO_GROUP = Map.of(1, 2);

  @Mock
  private UserDetailService userDetailService;

  @Mock
  private ApplicationTypeHandlerRegistry applicationTypeHandlerRegistry;

  @Mock
  private ApplicationAccessService applicationAccessService;

  @Mock
  private LicenceResponsibleOrganisationService licenceResponsibleOrganisationService;

  @Mock
  private ApplicationTypeHandler handler;

  @InjectMocks
  private InvokingUserCanAccessApplicationInterceptorRule rule;

  private interface TestEndpoints {
    @InvokingUserCanAccessApplication
    void edit();

    @InvokingUserCanAccessApplication(viewOnly = true)
    void view();
  }

  @Test
  void supports() {
    assertThat(rule.supports()).isEqualTo(InvokingUserCanAccessApplication.class);
  }

  @Test
  void check_whenUserHasAccess_thenPasses() throws NoSuchMethodException {
    var applicationDetail = givenRequestForApplication();
    when(applicationAccessService.userHasAccessToApplication(applicationDetail, ORG_UNIT_TO_GROUP, USER.wuaId()))
        .thenReturn(true);

    var result = rule.check(getEndpointAnnotation("edit"), request, response);

    assertThat(result.hasRulePassed()).isTrue();
  }

  @Test
  void check_whenUserHasNoAccess_thenForbidden() throws NoSuchMethodException {
    var applicationDetail = givenRequestForApplication();
    when(applicationAccessService.userHasAccessToApplication(applicationDetail, ORG_UNIT_TO_GROUP, USER.wuaId()))
        .thenReturn(false);

    var result = rule.check(getEndpointAnnotation("edit"), request, response);

    assertThat(result).extracting(
        SecurityRuleResult::hasRulePassed,
        SecurityRuleResult::failureStatus,
        SecurityRuleResult::failureMessage
    ).containsExactly(
        false,
        HttpStatus.FORBIDDEN,
        "wuaId %s does not have permission to access application %s"
            .formatted(USER.wuaId(), applicationDetail.getApplication().getId())
    );
  }

  @Test
  void check_whenViewOnly_thenUsesViewAccess() throws NoSuchMethodException {
    var applicationDetail = givenRequestForApplication();
    when(applicationAccessService.userHasViewAccessToApplication(applicationDetail, ORG_UNIT_TO_GROUP, USER.wuaId()))
        .thenReturn(true);

    var result = rule.check(getEndpointAnnotation("view"), request, response);

    assertThat(result.hasRulePassed()).isTrue();
  }

  private ScheduleWorkProgrammeApplicationDetail givenRequestForApplication() {
    var licence = LicenceTestUtil.builder().build();
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.createScheduleWorkProgrammeApplicationDetail(
        LicenceScheduleTestUtil.createLicenceScheduleDetail(LicenceScheduleTestUtil.createLicenceSchedule(licence)));
    applicationDetail.getApplication().setId(UUID.randomUUID());

    when(userDetailService.getUserDetail()).thenReturn(USER);
    when(request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE)).thenReturn(Map.of(
        ApplicationTypeArgumentResolver.APPLICATION_TYPE, ApplicationType.SCHEDULE_AMENDMENT_APPLICATION.getUrlSlug(),
        ApplicationDetail.APPLICATION_DETAIL_ID, applicationDetail.getId().toString()
    ));
    when(applicationTypeHandlerRegistry.getHandler(ApplicationType.SCHEDULE_AMENDMENT_APPLICATION)).thenReturn(handler);
    when(handler.getDetail(applicationDetail.getId())).thenReturn(applicationDetail);
    when(licenceResponsibleOrganisationService.getOrgUnitToGroupIdMap(applicationDetail.getLicence()))
        .thenReturn(ORG_UNIT_TO_GROUP);
    return applicationDetail;
  }

  private InvokingUserCanAccessApplication getEndpointAnnotation(String methodName) throws NoSuchMethodException {
    return getAnnotation(TestEndpoints.class.getDeclaredMethod(methodName), InvokingUserCanAccessApplication.class);
  }
}
