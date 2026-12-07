package uk.co.nstauthority.licensingmanagementservice.migration.carbonstorage.interim;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static uk.co.nstauthority.licensingmanagementservice.migration.carbonstorage.interim.CsInterimCsvTestUtil.caseTrackerCsv;
import static uk.co.nstauthority.licensingmanagementservice.migration.carbonstorage.interim.CsInterimCsvTestUtil.changeRow;
import static uk.co.nstauthority.licensingmanagementservice.migration.carbonstorage.interim.CsInterimCsvTestUtil.changesCsv;
import static uk.co.nstauthority.licensingmanagementservice.migration.carbonstorage.interim.CsInterimCsvTestUtil.licensee;
import static uk.co.nstauthority.licensingmanagementservice.migration.carbonstorage.interim.CsInterimCsvTestUtil.party;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.Month;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CsInterimCsvReaderTest {

  private final CsInterimCsvReader csInterimCsvReader = new CsInterimCsvReader();

  @Test
  void read_whenFilesAreValid_thenReadsEveryChangeAndCase() {
    var changes = changesCsv()
        .withRow(changeRow()
            .withChangeId("CS/2024/1/1")
            .withLicenceNumber("cs001")
            .withDateFinalised("07/06/2024")
            .withTransactionType("Change in control")
            .withLicensees(
                licensee("Old Licensee Limited", "305943", "50.00%", "", "07/06/2024"),
                licensee("New Licensee Limited", " SC612627 ", "100%", "7 June 2024", "")
            )
            .withExplorationOperators(party("Old Licensee Limited", "00305943", "01/01/2020", "07/06/2024"))
            .withStorageOperators(party("New Licensee Limited", "SC612627", "07/06/2024", "")))
        .withRow(changeRow().withChangeId(""))
        .withRow(changeRow()
            .withChangeId("CS/2026/9/1")
            .withLicenceNumber("CS011")
            .withDateFinalised("")
            .withTransactionStatus("Pending")
            .withTransactionType("WP Amendment"))
        .build();
    var caseTracker = caseTrackerCsv()
        .withCase("CS/2024/1/1", "CS001", "Completed", "07/06/2024")
        .withCase("CS/2026/9/1", "cs011", "Pending", "")
        .build();

    var result = csInterimCsvReader.read(changes, caseTracker);

    var expected = CsInterimUploadTestUtil.newBuilder()
        .changes(
            CsChangeRowTestUtil.newBuilder()
                .rowNumber(2)
                .changeId("CS/2024/1/1")
                .licenceReference("CS001")
                .transactionType("Change in control")
                .transactionStatus("Concluded")
                .licenceStatus("Extant")
                .dateFinalised(LocalDate.of(2024, Month.JUNE, 7))
                .licensees(
                    CsPartyTestUtil.newBuilder()
                        .name("Old Licensee Limited")
                        .registeredNumber("00305943")
                        .beneficialInterest(new BigDecimal("50.00"))
                        .startDate(null)
                        .endDate(LocalDate.of(2024, Month.JUNE, 7))
                        .build(),
                    CsPartyTestUtil.newBuilder()
                        .name("New Licensee Limited")
                        .registeredNumber("SC612627")
                        .beneficialInterest(new BigDecimal("100"))
                        .startDate(LocalDate.of(2024, Month.JUNE, 7))
                        .endDate(null)
                        .build()
                )
                .explorationOperators(CsPartyTestUtil.newBuilder()
                    .name("Old Licensee Limited")
                    .registeredNumber("00305943")
                    .beneficialInterest(null)
                    .startDate(LocalDate.of(2020, Month.JANUARY, 1))
                    .endDate(LocalDate.of(2024, Month.JUNE, 7))
                    .build())
                .storageOperators(CsPartyTestUtil.newBuilder()
                    .name("New Licensee Limited")
                    .registeredNumber("SC612627")
                    .beneficialInterest(null)
                    .startDate(LocalDate.of(2024, Month.JUNE, 7))
                    .endDate(null)
                    .build())
                .build(),
            CsChangeRowTestUtil.newBuilder()
                .rowNumber(4)
                .changeId("CS/2026/9/1")
                .licenceReference("CS011")
                .transactionType("WP Amendment")
                .transactionStatus("Pending")
                .licenceStatus("Extant")
                .dateFinalised(null)
                .licensees()
                .explorationOperators()
                .storageOperators()
                .build()
        )
        .cases(
            CsCaseTestUtil.newBuilder()
                .rowNumber(5)
                .changeId("CS/2024/1/1")
                .licenceReference("CS001")
                .status("Completed")
                .executionDate(LocalDate.of(2024, Month.JUNE, 7))
                .build(),
            CsCaseTestUtil.newBuilder()
                .rowNumber(6)
                .changeId("CS/2026/9/1")
                .licenceReference("CS011")
                .status("Pending")
                .executionDate(null)
                .build()
        )
        .build();
    assertThat(result).usingRecursiveComparison().isEqualTo(expected);
  }

  @Test
  void read_whenCellsCannotBeRead_thenReportsEveryProblem() {
    var changes = changesCsv()
        .withRow(changeRow()
            .withDateFinalised("31/02/2024")
            .withLicensees(
                licensee("Licensee Limited", "00305943", "half", "1st Jan 2020", ""),
                licensee("Unregistered Limited", "", "50%", "", "")
            ))
        .build();
    var caseTracker = caseTrackerCsv()
        .withCase("CS/2024/1/1", "CS901", "Completed", "2024-02-01")
        .build();

    var exception = catchThrowableOfType(
        CsInterimImportException.class,
        () -> csInterimCsvReader.read(changes, caseTracker)
    );

    assertThat(exception.getErrors()).containsExactly(
        "Changes row 2, column 4: '31/02/2024' is not a date",
        "Changes row 2, column 10: 'half' is not a percentage",
        "Changes row 2, column 11: '1st Jan 2020' is not a date",
        "Changes row 2, column 15: Licensee 2 'Unregistered Limited' has no company registration number",
        "Case Tracker row 5, column 8: '2024-02-01' is not a date"
    );
  }

  @Test
  void read_whenColumnsAreMissing_thenReportsThem() {
    var changes = "Change ID,Licence Number\nCS/2024/1/1,CS901\n".getBytes(StandardCharsets.UTF_8);
    var caseTracker = "Case,Licence\nCS/2024/1/1,CS901\n".getBytes(StandardCharsets.UTF_8);

    var exception = catchThrowableOfType(
        CsInterimImportException.class,
        () -> csInterimCsvReader.read(changes, caseTracker)
    );

    assertThat(exception.getErrors())
        .startsWith(
            "The Changes file has no 'date finalised' column",
            "The Changes file has no 'transaction status' column"
        )
        .endsWith("The Case Tracker file has no heading row starting with 'Change ID'");
  }

  @Test
  void read_whenChangesFileHasNoByteOrderMark_thenReadsTheFirstHeading() {
    var changes = changesCsv()
        .withoutByteOrderMark()
        .withRow(changeRow().withChangeId("CS/2024/1/1"))
        .build();

    var result = csInterimCsvReader.read(changes, caseTrackerCsv().build());

    assertThat(result.changes()).extracting(CsChangeRow::changeId).containsExactly("CS/2024/1/1");
  }

  @ParameterizedTest
  @CsvSource({
      "305943, 00305943",
      "00305943, 00305943",
      "' sc612627 ', SC612627",
      "BR024852, BR024852"
  })
  void normaliseRegisteredNumber(String registeredNumber, String expected) {
    assertThat(CsInterimCsvReader.normaliseRegisteredNumber(registeredNumber)).isEqualTo(expected);
  }
}
