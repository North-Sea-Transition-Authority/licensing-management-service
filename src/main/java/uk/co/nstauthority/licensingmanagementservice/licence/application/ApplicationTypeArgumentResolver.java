package uk.co.nstauthority.licensingmanagementservice.licence.application;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.jspecify.annotations.NonNull;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerMapping;

@Component
public class ApplicationTypeArgumentResolver implements HandlerMethodArgumentResolver {

  public static final String APPLICATION_TYPE = "applicationType";

  @Override
  public boolean supportsParameter(MethodParameter parameter) {
    return parameter.getParameterType().equals(ApplicationType.class);
  }

  @Override
  public Object resolveArgument(
      @NonNull MethodParameter parameter,
      ModelAndViewContainer mavContainer,
      @NonNull NativeWebRequest webRequest,
      WebDataBinderFactory binderFactory
  ) {
    return getFromRequest(((ServletWebRequest) webRequest).getRequest());
  }

  /**
   * Static so access rules, which run before argument resolution, can use it.
   */
  @SuppressWarnings("unchecked")
  public static ApplicationType getFromRequest(HttpServletRequest request) {
    var pathVariables = (Map<String, String>) request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
    var slug = pathVariables != null ? pathVariables.get(APPLICATION_TYPE) : null;

    return ApplicationType.getByUrlSlug(slug)
        .orElseThrow(() -> new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "No application type for url slug %s".formatted(slug)
        ));
  }
}
