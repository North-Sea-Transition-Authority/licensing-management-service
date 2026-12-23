package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.transactionbackground;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.assertArg;
import static org.mockito.Mockito.verify;

import java.time.LocalDate;
import java.time.Month;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationService;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryDataView;

@ExtendWith(MockitoExtension.class)
class LicenceAssignmentApplicationTransactionBackgroundServiceTest {

  private static final LocalDate EFFECTIVE_DATE = LocalDate.of(2027, Month.JANUARY, 31);

  private final LicenceAssignmentApplicationDetail detail = new LicenceAssignmentApplicationDetail(UUID.randomUUID());

  @Mock
  private LicenceAssignmentApplicationService licenceAssignmentApplicationService;

  private LicenceAssignmentApplicationTransactionBackgroundService transactionBackgroundService;

  @BeforeEach
  void setUp() {
    transactionBackgroundService = new LicenceAssignmentApplicationTransactionBackgroundService(
        licenceAssignmentApplicationService,
        new LicenceAssignmentApplicationTransactionBackgroundFormValidator()
    );
  }

  @Test
  void getForm_whenAnswered_thenFormPrefilled() {
    detail.setContractualEffectiveDate(EFFECTIVE_DATE);
    detail.setAssignmentDescription("Sale of interest");
    detail.setRationale("Portfolio change");

    var form = transactionBackgroundService.getForm(detail);

    assertThat(form).usingRecursiveComparison().isEqualTo(answeredForm());
  }

  @Test
  void getForm_whenNotAnswered_thenFormBlank() {
    var form = transactionBackgroundService.getForm(detail);

    assertThat(form).usingRecursiveComparison().isEqualTo(new LicenceAssignmentApplicationTransactionBackgroundForm());
  }

  @Test
  void save() {
    detail.setHasSupportingDocuments(true);
    detail.setAdditionalInformation("Some information");

    transactionBackgroundService.save(detail, answeredForm());

    var expected = new LicenceAssignmentApplicationDetail(detail.getId());
    expected.setHasSupportingDocuments(true);
    expected.setAdditionalInformation("Some information");
    expected.setContractualEffectiveDate(EFFECTIVE_DATE);
    expected.setAssignmentDescription("Sale of interest");
    expected.setRationale("Portfolio change");
    verify(licenceAssignmentApplicationService).saveDetail(assertArg(saved ->
        assertThat(saved).usingRecursiveComparison().isEqualTo(expected)
    ));
  }

  @Test
  void isComplete_whenAllAnswered_thenTrue() {
    detail.setContractualEffectiveDate(EFFECTIVE_DATE);
    detail.setAssignmentDescription("Sale of interest");
    detail.setRationale("Portfolio change");

    assertThat(transactionBackgroundService.isComplete(detail)).isTrue();
  }

  @Test
  void isComplete_whenNotAnswered_thenFalse() {
    assertThat(transactionBackgroundService.isComplete(detail)).isFalse();
  }

  @Test
  void getSummaryData() {
    detail.setContractualEffectiveDate(EFFECTIVE_DATE);
    detail.setAssignmentDescription("Sale of interest");
    detail.setRationale("Portfolio change");

    var result = transactionBackgroundService.getSummaryData(detail);

    assertThat(result).usingRecursiveComparison().isEqualTo(SummaryDataView.newBuilder()
        .addStringValue("Contractual effective date", EFFECTIVE_DATE)
        .addStringValue("Description of assignment", "Sale of interest")
        .addStringValue("Rationale", "Portfolio change")
        .build());
  }

  private static LicenceAssignmentApplicationTransactionBackgroundForm answeredForm() {
    var form = new LicenceAssignmentApplicationTransactionBackgroundForm();
    form.getContractualEffectiveDate().setDate(EFFECTIVE_DATE);
    form.getAssignmentDescription().setInputValue("Sale of interest");
    form.getRationale().setInputValue("Portfolio change");
    return form;
  }
}
