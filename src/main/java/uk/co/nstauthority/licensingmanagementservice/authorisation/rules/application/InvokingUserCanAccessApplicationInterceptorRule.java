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
import uk.co.nstauthority.licensingmanagementservice.licence.licenceresponsibleorganisation.LicenceResponsibleOrganisationService;

@Component
@Order(AccessInterceptorRuleOrder.ENTITY_ACCESS)
public class InvokingUserCanAccessApplicationInterceptorRule implements AccessInterceptorRule {

  private final UserDetailService userDetailService;
  private final ApplicationTypeHandlerRegistry applicationTypeHandlerRegistry;
  private final ApplicationAccessService applicationAccessService;
  private final LicenceResponsibleOrganisationService licenceResponsibleOrganisationService;

  public InvokingUserCanAccessApplicationInterceptorRule(
      UserDetailService userDetailService,
      ApplicationTypeHandlerRegistry applicationTypeHandlerRegistry,
      ApplicationAccessService applicationAccessService,
      LicenceResponsibleOrganisationService licenceResponsibleOrganisationService
  ) {
    this.userDetailService = userDetailService;
    this.applicationTypeHandlerRegistry = applicationTypeHandlerRegistry;
    this.applicationAccessService = applicationAccessService;
    this.licenceResponsibleOrganisationService = licenceResponsibleOrganisationService;
  }

  @Override
  public Class<? extends Annotation> supports() {
    return InvokingUserCanAccessApplication.class;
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
    var orgUnitToGroupMap = licenceResponsibleOrganisationService.getOrgUnitToGroupIdMap(applicationDetail.getLicence());

    var hasAccess = ((InvokingUserCanAccessApplication) annotation).viewOnly()
        ? applicationAccessService.userHasViewAccessToApplication(applicationDetail, orgUnitToGroupMap, wuaId)
        : applicationAccessService.userHasAccessToApplication(applicationDetail, orgUnitToGroupMap, wuaId);

    if (hasAccess) {
      return SecurityRuleResult.continueAsNormal();
    }

    return SecurityRuleResult.checkFailedWithStatusAndMessage(
        HttpStatus.FORBIDDEN,
        "wuaId %s does not have permission to access application %s"
            .formatted(wuaId, applicationDetail.getApplication().getId())
    );
  }
}
