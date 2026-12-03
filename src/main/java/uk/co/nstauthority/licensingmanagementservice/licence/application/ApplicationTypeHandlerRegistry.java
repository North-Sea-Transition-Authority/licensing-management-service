package uk.co.nstauthority.licensingmanagementservice.licence.application;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class ApplicationTypeHandlerRegistry {

  private final Map<ApplicationType, ApplicationTypeHandler> handlersByType = new EnumMap<>(ApplicationType.class);

  public ApplicationTypeHandlerRegistry(List<ApplicationTypeHandler> handlers) {
    for (var handler : handlers) {
      var existing = handlersByType.put(handler.supportedType(), handler);
      if (existing != null) {
        throw new IllegalStateException("More than one ApplicationTypeHandler for %s: %s and %s".formatted(
            handler.supportedType(),
            existing.getClass().getSimpleName(),
            handler.getClass().getSimpleName()
        ));
      }
    }

    var missingTypes = Arrays.stream(ApplicationType.values())
        .filter(type -> !handlersByType.containsKey(type))
        .toList();
    if (!missingTypes.isEmpty()) {
      throw new IllegalStateException("No ApplicationTypeHandler for %s".formatted(missingTypes));
    }
  }

  public ApplicationTypeHandler getHandler(ApplicationType applicationType) {
    return handlersByType.get(applicationType);
  }
}
