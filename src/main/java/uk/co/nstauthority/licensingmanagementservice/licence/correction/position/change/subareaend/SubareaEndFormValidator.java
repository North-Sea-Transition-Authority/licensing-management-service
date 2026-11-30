package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.subareaend;

import java.util.Set;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.validation.Errors;

@Service
class SubareaEndFormValidator {

  private static final String SUBAREA_FIELD = "subarea";
  private static final String SUBAREA_ERROR = "Select the subarea to end";

  boolean hasErrors(
      SubareaEndForm form,
      Errors errors,
      Set<String> subareaKeys
  ) {
    if (StringUtils.isBlank(form.getSubarea())) {
      errors.rejectValue(SUBAREA_FIELD, "subarea.required", SUBAREA_ERROR);
    } else if (!subareaKeys.contains(form.getSubarea())) {
      errors.rejectValue(SUBAREA_FIELD, "subarea.invalid", SUBAREA_ERROR);
    }

    return errors.hasErrors();
  }
}
