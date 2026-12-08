package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import uk.co.fivium.gisframework.feature.Feature;
import uk.co.nstauthority.licensingmanagementservice.endpointvalidation.PathVariableSource;
import uk.co.nstauthority.licensingmanagementservice.exception.LmsEntityNotFoundException;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.SubareaDetails;

public record SubareaOption(
    Feature feature,
    SubareaDetails subarea
) implements PathVariableSource {

  @Override
  public Map<String, Object> getPathVariables() {
    return Map.of(SubareaOptionArgumentResolver.SUBAREA_KEY, key());
  }

  public String key() {
    return subarea.keyForBlockFeatureId(feature.getId());
  }

  public String label() {
    return subarea.labelForBlockName(feature.getFeatureName());
  }

  public static Map<String, String> toOptionMap(List<SubareaOption> options) {
    return options.stream()
        .sorted(Comparator.comparing(SubareaOption::label))
        .collect(Collectors.toMap(
            SubareaOption::key,
            SubareaOption::label,
            (firstLabel, duplicateLabel) -> firstLabel,
            LinkedHashMap::new
        ));
  }

  public static SubareaOption findOrThrow(
      List<SubareaOption> options,
      String subareaKey
  ) {
    return options.stream()
        .filter(option -> option.key().equals(subareaKey))
        .findFirst()
        .orElseThrow(() -> new LmsEntityNotFoundException("subarea", subareaKey));
  }
}
