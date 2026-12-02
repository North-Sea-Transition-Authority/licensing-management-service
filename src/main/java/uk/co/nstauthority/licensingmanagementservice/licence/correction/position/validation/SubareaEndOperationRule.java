package uk.co.nstauthority.licensingmanagementservice.licence.correction.position.validation;

public enum SubareaEndOperationRule implements PositionValidationRule {

  NOT_RELINQUISHED(
      "Select a subarea that has been relinquished"
  );

  private final String message;

  SubareaEndOperationRule(String message) {
    this.message = message;
  }

  @Override
  public String getMessage() {
    return message;
  }
}
