package uk.co.nstauthority.licensingmanagementservice.authorisation.rules.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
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
import uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation.FurtherInformationRequest;
import uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation.FurtherInformationRequestService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation.FurtherInformationRequestStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.LicenceScheduleTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailTestUtil;

@ExtendWith(MockitoExtension.class)
class InvokingUserCanRespondToFurtherInformationRequestInterceptorRuleTest extends AbstractInterceptorRuleTest {

  private static final ServiceUserDetail USER = ServiceUserDetailTestUtil.newBuilder().withWuaId(5L).build();
  private static final UUID APPLICATION_ID = UUID.randomUUID();
  private static final UUID REQUEST_ID = UUID.randomUUID();

  @Mock
  private UserDetailService userDetailService;

  @Mock
  private ApplicationTypeHandlerRegistry applicationTypeHandlerRegistry;

  @Mock
  private ApplicationAccessService applicationAccessService;

  @Mock
  private FurtherInformationRequestService furtherInformationRequestService;

  @Mock
  private ApplicationTypeHandler handler;

  @InjectMocks
  private InvokingUserCanRespondToFurtherInformationRequestInterceptorRule rule;

  private interface TestEndpoints {
    @InvokingUserCanRespondToFurtherInformationRequest
    void respond();
  }

  @Test
  void supports() {
    assertThat(rule.supports()).isEqualTo(InvokingUserCanRespondToFurtherInformationRequest.class);
  }

  @Test
  void check_whenOpenRequestOnApplicationAndIndustryEditAccess_thenPasses() throws NoSuchMethodException {
    var applicationDetail = givenRequestForApplication();
    when(furtherInformationRequestService.findRequestOnApplication(REQUEST_ID, APPLICATION_ID))
        .thenReturn(Optional.of(request(APPLICATION_ID, FurtherInformationRequestStatus.OPEN)));
    givenIndustryEditAccess(applicationDetail, true);

    var result = rule.check(getEndpointAnnotation(), request, response);

    assertThat(result.hasRulePassed()).isTrue();
  }

  @ParameterizedTest
  @MethodSource("notOpenRequestOnApplication")
  void check_whenNoOpenRequestOnApplication_thenNotFound(Optional<FurtherInformationRequest> foundRequest)
      throws NoSuchMethodException {
    givenRequestForApplication();
    when(furtherInformationRequestService.findRequestOnApplication(REQUEST_ID, APPLICATION_ID)).thenReturn(foundRequest);

    var result = rule.check(getEndpointAnnotation(), request, response);

    assertThat(result).extracting(SecurityRuleResult::hasRulePassed, SecurityRuleResult::failureStatus)
        .containsExactly(false, HttpStatus.NOT_FOUND);
  }

  @Test
  void check_whenNoIndustryEditAccess_thenForbidden() throws NoSuchMethodException {
    var applicationDetail = givenRequestForApplication();
    when(furtherInformationRequestService.findRequestOnApplication(REQUEST_ID, APPLICATION_ID))
        .thenReturn(Optional.of(request(APPLICATION_ID, FurtherInformationRequestStatus.OPEN)));
    givenIndustryEditAccess(applicationDetail, false);

    var result = rule.check(getEndpointAnnotation(), request, response);

    assertThat(result).extracting(
        SecurityRuleResult::hasRulePassed,
        SecurityRuleResult::failureStatus,
        SecurityRuleResult::failureMessage
    ).containsExactly(
        false,
        HttpStatus.FORBIDDEN,
        "wuaId %s cannot respond to further information request %s".formatted(USER.wuaId(), REQUEST_ID)
    );
  }

  private static Stream<Arguments> notOpenRequestOnApplication() {
    return Stream.of(
        Arguments.of(Optional.empty()),
        Arguments.of(Optional.of(request(APPLICATION_ID, FurtherInformationRequestStatus.RESPONDED)))
    );
  }

  private static FurtherInformationRequest request(UUID applicationId, FurtherInformationRequestStatus status) {
    var furtherInformationRequest = new FurtherInformationRequest();
    furtherInformationRequest.setId(REQUEST_ID);
    furtherInformationRequest.setApplicationId(applicationId);
    furtherInformationRequest.setStatus(status);
    return furtherInformationRequest;
  }

  private void givenIndustryEditAccess(ScheduleWorkProgrammeApplicationDetail applicationDetail, boolean hasAccess) {
    when(applicationAccessService.userHasIndustryEditAccessToApplication(applicationDetail, USER.wuaId()))
        .thenReturn(hasAccess);
  }

  private ScheduleWorkProgrammeApplicationDetail givenRequestForApplication() {
    var licence = LicenceTestUtil.builder().build();
    var applicationDetail = ScheduleWorkProgrammeApplicationDetailTestUtil.createScheduleWorkProgrammeApplicationDetail(
        LicenceScheduleTestUtil.createLicenceScheduleDetail(LicenceScheduleTestUtil.createLicenceSchedule(licence)));
    applicationDetail.getApplication().setId(APPLICATION_ID);

    when(userDetailService.getUserDetail()).thenReturn(USER);
    when(request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE)).thenReturn(Map.of(
        ApplicationTypeArgumentResolver.APPLICATION_TYPE, ApplicationType.SCHEDULE_AMENDMENT_APPLICATION.getUrlSlug(),
        ApplicationDetail.APPLICATION_DETAIL_ID, applicationDetail.getId().toString(),
        InvokingUserCanRespondToFurtherInformationRequestInterceptorRule.FURTHER_INFORMATION_REQUEST_ID,
        REQUEST_ID.toString()
    ));
    when(applicationTypeHandlerRegistry.getHandler(ApplicationType.SCHEDULE_AMENDMENT_APPLICATION)).thenReturn(handler);
    when(handler.getDetail(applicationDetail.getId())).thenReturn(applicationDetail);
    return applicationDetail;
  }

  private InvokingUserCanRespondToFurtherInformationRequest getEndpointAnnotation() throws NoSuchMethodException {
    return getAnnotation(
        TestEndpoints.class.getDeclaredMethod("respond"),
        InvokingUserCanRespondToFurtherInformationRequest.class
    );
  }
}
