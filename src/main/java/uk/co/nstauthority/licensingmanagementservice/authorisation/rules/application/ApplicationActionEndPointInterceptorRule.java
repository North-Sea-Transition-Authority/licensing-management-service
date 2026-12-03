package uk.co.nstauthority.licensingmanagementservice.authorisation.rules.application;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.lang.annotation.Annotation;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import uk.co.nstauthority.licensingmanagementservice.authentication.UserDetailService;
import uk.co.nstauthority.licensingmanagementservice.authorisation.SecurityRuleResult;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.AccessInterceptorRule;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.AccessInterceptorRuleOrder;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationTypeArgumentResolver;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationTypeHandlerRegistry;

@Component
@Order(AccessInterceptorRuleOrder.ENTITY_STATE)
public class ApplicationActionEndPointInterceptorRule implements AccessInterceptorRule {

  private final UserDetailService userDetailService;
  private final ApplicationTypeHandlerRegistry applicationTypeHandlerRegistry;

  public ApplicationActionEndPointInterceptorRule(
      UserDetailService userDetailService,
      ApplicationTypeHandlerRegistry applicationTypeHandlerRegistry
  ) {
    this.userDetailService = userDetailService;
    this.applicationTypeHandlerRegistry = applicationTypeHandlerRegistry;
  }

  @Override
  public Class<? extends Annotation> supports() {
    return ApplicationActionEndPoint.class;
  }

  @Override
  public SecurityRuleResult check(
      Object annotation,
      HttpServletRequest request,
      HttpServletResponse response
  ) {
    var action = ((ApplicationActionEndPoint) annotation).value();
    var user = userDetailService.getUserDetail();
    var applicationType = ApplicationTypeArgumentResolver.getFromRequest(request);
    var handler = applicationTypeHandlerRegistry.getHandler(applicationType);
    var applicationDetail = handler.getDetail(getPathVariableEntityIdFromRequest(request, ApplicationDetail.class));

    if (!handler.userCanUseAction(applicationDetail, user, action)) {
      return SecurityRuleResult.checkFailedWithStatusAndMessage(
          HttpStatus.FORBIDDEN,
          "Attempted to use action %s on %s detail %s".formatted(
              action,
              applicationType.getDisplayName(),
              applicationDetail.getId()
          )
      );
    }

    return SecurityRuleResult.continueAsNormal();
  }
}
