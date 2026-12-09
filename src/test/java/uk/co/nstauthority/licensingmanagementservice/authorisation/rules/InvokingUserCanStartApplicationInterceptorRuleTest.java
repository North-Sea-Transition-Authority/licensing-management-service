package uk.co.nstauthority.licensingmanagementservice.authorisation.rules;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.springframework.http.HttpStatus;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.authentication.UserDetailService;
import uk.co.nstauthority.licensingmanagementservice.authorisation.SecurityRuleResult;
import uk.co.nstauthority.licensingmanagementservice.teams.IndustryRoleService;

class InvokingUserCanStartApplicationInterceptorRuleTest extends AbstractInterceptorRuleTest {

  @Mock
  private IndustryRoleService industryRoleService;

  @Mock
  private UserDetailService userDetailService;

  @InjectMocks
  private InvokingUserCanStartApplicationInterceptorRule rule;

  private final ServiceUserDetail user = ServiceUserDetailTestUtil.newBuilder().build();

  @Test
  void supports() {
    assertThat(rule.supports()).isEqualTo(InvokingUserCanStartApplication.class);
  }

  @Test
  void check_whenUserHasEditorOrSubmitterRole_thenContinueAsNormal() throws NoSuchMethodException {
    when(userDetailService.getUserDetail()).thenReturn(user);
    when(industryRoleService.userHasEditorOrSubmitterRole(user.wuaId())).thenReturn(true);

    var interceptorResult = rule.check(getAnnotation(), request, response);

    assertThat(interceptorResult).isEqualTo(SecurityRuleResult.continueAsNormal());
    verifyNoInteractions(response);
  }

  @Test
  void check_whenUserHasNoEditorOrSubmitterRole_thenForbidden() throws NoSuchMethodException {
    when(userDetailService.getUserDetail()).thenReturn(user);
    when(industryRoleService.userHasEditorOrSubmitterRole(user.wuaId())).thenReturn(false);

    var interceptorResult = rule.check(getAnnotation(), request, response);

    assertThat(interceptorResult).isEqualTo(SecurityRuleResult.checkFailedWithStatusAndMessage(
        HttpStatus.FORBIDDEN,
        "wuaId %s does not have permission to create application".formatted(user.wuaId())
    ));
  }

  private InvokingUserCanStartApplication getAnnotation() throws NoSuchMethodException {
    return getAnnotation(
        InterceptorRuleTestEndpoints.class.getDeclaredMethod("invokingUserCanStartApplication"),
        InvokingUserCanStartApplication.class
    );
  }
}
