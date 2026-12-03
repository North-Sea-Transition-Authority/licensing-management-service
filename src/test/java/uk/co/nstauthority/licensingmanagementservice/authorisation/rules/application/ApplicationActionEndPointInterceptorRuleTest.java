package uk.co.nstauthority.licensingmanagementservice.authorisation.rules.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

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
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationTypeHandler;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationTypeHandlerRegistry;
import uk.co.nstauthority.licensingmanagementservice.licence.application.CommonApplicationAction;
import uk.co.nstauthority.licensingmanagementservice.licence.continuation.LicenceContinuationApplicationDetail;

@ExtendWith(MockitoExtension.class)
class ApplicationActionEndPointInterceptorRuleTest extends AbstractInterceptorRuleTest {

  private static final ServiceUserDetail USER = ServiceUserDetailTestUtil.newBuilder().build();

  @Mock
  private UserDetailService userDetailService;

  @Mock
  private ApplicationTypeHandlerRegistry applicationTypeHandlerRegistry;

  @Mock
  private ApplicationTypeHandler handler;

  @InjectMocks
  private ApplicationActionEndPointInterceptorRule rule;

  private interface TestEndpoints {
    @ApplicationActionEndPoint(CommonApplicationAction.ADD_CASE_NOTE)
    void addCaseNote();
  }

  @Test
  void supports() {
    assertThat(rule.supports()).isEqualTo(ApplicationActionEndPoint.class);
  }

  @Test
  void check_whenUserCanUseAction_thenPasses() throws NoSuchMethodException {
    var applicationDetail = new LicenceContinuationApplicationDetail(UUID.randomUUID());
    givenRequest(ApplicationType.CONTINUATION_APPLICATION.getUrlSlug(), applicationDetail.getId());
    when(applicationTypeHandlerRegistry.getHandler(ApplicationType.CONTINUATION_APPLICATION)).thenReturn(handler);
    when(handler.getDetail(applicationDetail.getId())).thenReturn(applicationDetail);
    when(handler.userCanUseAction(applicationDetail, USER, CommonApplicationAction.ADD_CASE_NOTE)).thenReturn(true);

    var result = rule.check(getEndpointAnnotation(), request, response);

    assertThat(result.hasRulePassed()).isTrue();
    verifyNoInteractions(response);
  }

  @Test
  void check_whenUserCannotUseAction_thenForbidden() throws NoSuchMethodException {
    var applicationDetail = new LicenceContinuationApplicationDetail(UUID.randomUUID());
    givenRequest(ApplicationType.CONTINUATION_APPLICATION.getUrlSlug(), applicationDetail.getId());
    when(applicationTypeHandlerRegistry.getHandler(ApplicationType.CONTINUATION_APPLICATION)).thenReturn(handler);
    when(handler.getDetail(applicationDetail.getId())).thenReturn(applicationDetail);
    when(handler.userCanUseAction(applicationDetail, USER, CommonApplicationAction.ADD_CASE_NOTE)).thenReturn(false);

    var result = rule.check(getEndpointAnnotation(), request, response);

    assertThat(result).extracting(
        SecurityRuleResult::hasRulePassed,
        SecurityRuleResult::failureStatus,
        SecurityRuleResult::failureMessage
    ).containsExactly(
        false,
        HttpStatus.FORBIDDEN,
        "Attempted to use action ADD_CASE_NOTE on %s detail %s".formatted(
            ApplicationType.CONTINUATION_APPLICATION.getDisplayName(),
            applicationDetail.getId()
        )
    );
  }

  @Test
  void check_whenUnknownApplicationType_thenNotFound() throws NoSuchMethodException {
    givenRequest("not-an-application-type", UUID.randomUUID());

    var annotation = getEndpointAnnotation();

    assertThatThrownBy(() -> rule.check(annotation, request, response))
        .isInstanceOf(ResponseStatusException.class)
        .extracting(exception -> ((ResponseStatusException) exception).getStatusCode())
        .isEqualTo(HttpStatus.NOT_FOUND);
  }

  private void givenRequest(String applicationTypeSlug, UUID applicationDetailId) {
    when(userDetailService.getUserDetail()).thenReturn(USER);
    when(request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE)).thenReturn(Map.of(
        ApplicationTypeArgumentResolver.APPLICATION_TYPE, applicationTypeSlug,
        ApplicationDetail.APPLICATION_DETAIL_ID, applicationDetailId.toString()
    ));
  }

  private ApplicationActionEndPoint getEndpointAnnotation() throws NoSuchMethodException {
    return getAnnotation(TestEndpoints.class.getDeclaredMethod("addCaseNote"), ApplicationActionEndPoint.class);
  }
}
