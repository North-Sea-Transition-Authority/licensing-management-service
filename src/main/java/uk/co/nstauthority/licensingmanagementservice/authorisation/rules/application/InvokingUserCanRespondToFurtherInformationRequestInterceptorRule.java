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
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationAccessService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationTypeArgumentResolver;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationTypeHandlerRegistry;
import uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation.FurtherInformationRequestService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation.FurtherInformationRequestStatus;

@Component
@Order(AccessInterceptorRuleOrder.ENTITY_STATE)
public class InvokingUserCanRespondToFurtherInformationRequestInterceptorRule implements AccessInterceptorRule {

  static final String FURTHER_INFORMATION_REQUEST_ID = "furtherInformationRequestId";

  private final UserDetailService userDetailService;
  private final ApplicationTypeHandlerRegistry applicationTypeHandlerRegistry;
  private final ApplicationAccessService applicationAccessService;
  private final FurtherInformationRequestService furtherInformationRequestService;

  public InvokingUserCanRespondToFurtherInformationRequestInterceptorRule(
      UserDetailService userDetailService,
      ApplicationTypeHandlerRegistry applicationTypeHandlerRegistry,
      ApplicationAccessService applicationAccessService,
      FurtherInformationRequestService furtherInformationRequestService
  ) {
    this.userDetailService = userDetailService;
    this.applicationTypeHandlerRegistry = applicationTypeHandlerRegistry;
    this.applicationAccessService = applicationAccessService;
    this.furtherInformationRequestService = furtherInformationRequestService;
  }

  @Override
  public Class<? extends Annotation> supports() {
    return InvokingUserCanRespondToFurtherInformationRequest.class;
  }

  @Override
  public SecurityRuleResult check(
      Object annotation,
      HttpServletRequest request,
      HttpServletResponse response
  ) {
    var wuaId = userDetailService.getUserDetail().wuaId();
    var applicationType = ApplicationTypeArgumentResolver.getFromRequest(request);
    var applicationDetail = applicationTypeHandlerRegistry.getHandler(applicationType)
        .getDetail(getPathVariableEntityIdFromRequest(request, ApplicationDetail.class));
    var furtherInformationRequestId = getPathVariableEntityIdFromRequest(request, FURTHER_INFORMATION_REQUEST_ID);

    var isOpenRequestOnApplication = furtherInformationRequestService
        .findRequestOnApplication(furtherInformationRequestId, applicationDetail.getApplication().getId())
        .filter(found -> found.getStatus() == FurtherInformationRequestStatus.OPEN)
        .isPresent();

    if (!isOpenRequestOnApplication) {
      return SecurityRuleResult.checkFailedWithStatusAndMessage(
          HttpStatus.NOT_FOUND,
          "No open further information request %s on application %s".formatted(
              furtherInformationRequestId,
              applicationDetail.getApplication().getId()
          )
      );
    }

    var hasIndustryEditAccess = applicationAccessService.userHasIndustryEditAccessToApplication(applicationDetail, wuaId);

    if (!hasIndustryEditAccess) {
      return SecurityRuleResult.checkFailedWithStatusAndMessage(
          HttpStatus.FORBIDDEN,
          "wuaId %s cannot respond to further information request %s".formatted(wuaId, furtherInformationRequestId)
      );
    }

    return SecurityRuleResult.continueAsNormal();
  }
}
