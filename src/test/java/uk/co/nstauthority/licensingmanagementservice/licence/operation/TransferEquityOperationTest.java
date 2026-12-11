package uk.co.nstauthority.licensingmanagementservice.licence.operation;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import uk.co.nstauthority.licensingmanagementservice.licence.transaction.TransactionValidationScope;

class TransferEquityOperationTest {

  @Test
  void transactionValidationScope() {
    var operation = LicenceOperation.newTransferEquityOperation()
        .withTransferFrom(1)
        .withTransferTo(2)
        .withEquity(BigDecimal.ONE)
        .build();

    var result = operation.transactionValidationScope();

    assertThat(result).isEqualTo(TransactionValidationScope.GENERIC);
  }
}