package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change;

import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.server.ResponseStatusException;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionPosition;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.CorrectionPositionArgumentResolver;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareaequity.SubareaEquityOptionsService;
import uk.co.nstauthority.licensingmanagementservice.util.RequestUtil;

/**
 * Resolves a {@link SubareaOption} from the {@value SUBAREA_KEY} path variable. The subarea is only found when it is
 * going into a change on the position resolved by {@link CorrectionPositionArgumentResolver}.
 */
@Component
public class SubareaOptionArgumentResolver implements HandlerMethodArgumentResolver {

  public static final String SUBAREA_KEY = "subareaKey";

  private final CorrectionPositionArgumentResolver correctionPositionArgumentResolver;
  private final SubareaEquityOptionsService subareaEquityOptionsService;

  SubareaOptionArgumentResolver(
      CorrectionPositionArgumentResolver correctionPositionArgumentResolver,
      SubareaEquityOptionsService subareaEquityOptionsService
  ) {
    this.correctionPositionArgumentResolver = correctionPositionArgumentResolver;
    this.subareaEquityOptionsService = subareaEquityOptionsService;
  }

  @Override
  public boolean supportsParameter(MethodParameter parameter) {
    return parameter.getParameterType().equals(SubareaOption.class);
  }

  @Override
  public Object resolveArgument(
      MethodParameter parameter,
      ModelAndViewContainer mavContainer,
      NativeWebRequest webRequest,
      WebDataBinderFactory binderFactory
  ) {
    var correctionPosition = (CorrectionPosition) correctionPositionArgumentResolver
        .resolveArgument(parameter, mavContainer, webRequest, binderFactory);
    var subareaKey = RequestUtil.getPathVariable(((ServletWebRequest) webRequest).getRequest(), SUBAREA_KEY)
        .orElseThrow(() -> new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Missing required %s param".formatted(SUBAREA_KEY)
        ));

    return subareaEquityOptionsService.getSubareaOptionOrThrow(correctionPosition, subareaKey);
  }
}
