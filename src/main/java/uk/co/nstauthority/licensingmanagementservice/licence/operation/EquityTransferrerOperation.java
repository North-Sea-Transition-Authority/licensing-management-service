package uk.co.nstauthority.licensingmanagementservice.licence.operation;

public interface EquityTransferrerOperation extends EquityOperation {

  Integer transferFrom();

  Integer transferTo();

  Boolean retainBeneficialInterest();

}
