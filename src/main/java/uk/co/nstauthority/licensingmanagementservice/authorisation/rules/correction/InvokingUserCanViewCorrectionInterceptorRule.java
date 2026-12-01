package uk.co.nstauthority.licensingmanagementservice.authorisation.rules.correction;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.lang.annotation.Annotation;
import java.util.UUID;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import uk.co.nstauthority.licensingmanagementservice.authentication.UserDetailService;
import uk.co.nstauthority.licensingmanagementservice.authorisation.SecurityRuleResult;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.AccessInterceptorRule;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.AccessInterceptorRuleOrder;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrectionService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.LicenceCorrectionStatus;

@Component
@Order(AccessInterceptorRuleOrder.ENTITY_ACCESS)
public class InvokingUserCanViewCorrectionInterceptorRule implements AccessInterceptorRule {

  private final LicenceCorrectionService licenceCorrectionService;
  private final UserDetailService userDetailService;

  public InvokingUserCanViewCorrectionInterceptorRule(
      LicenceCorrectionService licenceCorrectionService,
      UserDetailService userDetailService
  ) {
    this.licenceCorrectionService = licenceCorrectionService;
    this.userDetailService = userDetailService;
  }

  @Override
  public Class<? extends Annotation> supports() {
    return InvokingUserCanViewCorrection.class;
  }

  @Override
  public SecurityRuleResult check(
      Object annotation,
      HttpServletRequest request,
      HttpServletResponse response
  ) {
    var correctionId = getPathVariableEntityIdFromRequest(request, "correctionId");

    var user = userDetailService.getUserDetail();

    var correctionOptional = licenceCorrectionService.findByIdAndAllocatedToWuaId(correctionId, user);
    if (correctionOptional.isEmpty()) {
      return SecurityRuleResult.checkFailedWithStatusAndMessage(
          HttpStatus.FORBIDDEN,
          notAssignedMessage(correctionId, user.wuaId())
      );
    }
    var correction = correctionOptional.get();
    if (LicenceCorrectionStatus.CANCELLED.equals(correction.getStatus())) {
      return SecurityRuleResult.checkFailedWithStatusAndMessage(
          HttpStatus.FORBIDDEN,
          "Licence correction %s is cancelled".formatted(correctionId)
      );
    }

    return SecurityRuleResult.continueAsNormal();
  }

  public static String notAssignedMessage(UUID correctionId, Object wuaId) {
    return "Licence correction %s is not assigned to wuaId %s".formatted(correctionId, wuaId);
  }
}
