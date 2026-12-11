package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.transferequity;

import org.springframework.stereotype.Service;
import org.springframework.validation.Errors;
import org.springframework.validation.ValidationUtils;

@Service
public class TransferEquityWithdrawFormValidator {

  public boolean hasErrors(
      TransferEquityWithdrawForm form,
      Errors errors
  ) {
    ValidationUtils.rejectIfEmptyOrWhitespace(errors, "retainBeneficialInterest", "retainBeneficialInterest.required",
        "Select whether the organisation should retain a beneficial interest in the licence");

    return errors.hasErrors();
  }
}