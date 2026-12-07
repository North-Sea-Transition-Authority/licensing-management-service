package uk.co.nstauthority.licensingmanagementservice.migration.carbonstorage.interim;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;

/**
 * Builds CSV exports shaped like the interim CS spreadsheet's, headings with their stray spaces and colons included.
 */
final class CsInterimCsvTestUtil {

  private CsInterimCsvTestUtil() {
  }

  static ChangesCsvBuilder changesCsv() {
    return new ChangesCsvBuilder();
  }

  static CaseTrackerCsvBuilder caseTrackerCsv() {
    return new CaseTrackerCsvBuilder();
  }

  static ChangeRowBuilder changeRow() {
    return new ChangeRowBuilder();
  }

  static PartyCells party(String name, String registeredNumber, String startDate, String endDate) {
    return new PartyCells(name, registeredNumber, "", startDate, endDate);
  }

  static PartyCells licensee(String name, String registeredNumber, String interest, String startDate, String endDate) {
    return new PartyCells(name, registeredNumber, interest, startDate, endDate);
  }

  record PartyCells(String name, String registeredNumber, String interest, String startDate, String endDate) {

    private static final PartyCells BLANK = new PartyCells("", "", "", "", "");
  }

  static final class ChangesCsvBuilder {

    private final List<List<String>> rows = new ArrayList<>();
    private boolean byteOrderMark = true;

    ChangesCsvBuilder withRow(ChangeRowBuilder row) {
      rows.add(row.cells());
      return this;
    }

    ChangesCsvBuilder withoutByteOrderMark() {
      byteOrderMark = false;
      return this;
    }

    byte[] build() {
      var records = new ArrayList<List<String>>();
      records.add(headings());
      records.addAll(rows);
      return csv(records, byteOrderMark);
    }

    private static List<String> headings() {
      var headings = new ArrayList<>(List.of(
          "Change ID", "Licence Number", "Date requested", "Date finalised", "Transaction Status", "Transaction type"
      ));
      for (var group = 1; group <= CsInterimCsvReader.LICENSEE_COLUMN_GROUPS; group++) {
        headings.addAll(List.of(
            "Licensee %d:".formatted(group),
            "Address licensee %d:".formatted(group),
            "Comp reg. licensee %d:".formatted(group),
            "Licensee %d Beneficial interest:".formatted(group),
            "Licensee %d start date:".formatted(group),
            "Licensee %d end  date:".formatted(group)
        ));
      }
      for (var group = 1; group <= CsInterimCsvReader.OPERATOR_COLUMN_GROUPS; group++) {
        headings.addAll(List.of(
            "Exploration Operator %d:".formatted(group),
            "Comp reg. Exploration Operator  %d:".formatted(group),
            "Exploration Operator %d start date:".formatted(group),
            "Exploration Operator %d end date:".formatted(group)
        ));
      }
      for (var group = 1; group <= CsInterimCsvReader.OPERATOR_COLUMN_GROUPS; group++) {
        headings.addAll(List.of(
            " Storage Operator %d:".formatted(group),
            "Comp reg. Storage Operator  %d:".formatted(group),
            " Storage Operator %d start date:".formatted(group),
            group == 1 ? " Storage Operator end date 1:" : " Storage Operator %d end date :".formatted(group)
        ));
      }
      headings.add("Licence Status");
      return headings;
    }
  }

  static final class ChangeRowBuilder {

    private String changeId = "CS/2024/1/1";
    private String licenceNumber = "CS901";
    private String dateFinalised = "01/02/2024";
    private String transactionStatus = "Concluded";
    private String transactionType = "Licence Award";
    private String licenceStatus = "Extant";
    private List<PartyCells> licensees = List.of();
    private List<PartyCells> explorationOperators = List.of();
    private List<PartyCells> storageOperators = List.of();

    ChangeRowBuilder withChangeId(String changeId) {
      this.changeId = changeId;
      return this;
    }

    ChangeRowBuilder withLicenceNumber(String licenceNumber) {
      this.licenceNumber = licenceNumber;
      return this;
    }

    ChangeRowBuilder withDateFinalised(String dateFinalised) {
      this.dateFinalised = dateFinalised;
      return this;
    }

    ChangeRowBuilder withTransactionStatus(String transactionStatus) {
      this.transactionStatus = transactionStatus;
      return this;
    }

    ChangeRowBuilder withTransactionType(String transactionType) {
      this.transactionType = transactionType;
      return this;
    }

    ChangeRowBuilder withLicenceStatus(String licenceStatus) {
      this.licenceStatus = licenceStatus;
      return this;
    }

    ChangeRowBuilder withLicensees(PartyCells... licensees) {
      this.licensees = List.of(licensees);
      return this;
    }

    ChangeRowBuilder withExplorationOperators(PartyCells... explorationOperators) {
      this.explorationOperators = List.of(explorationOperators);
      return this;
    }

    ChangeRowBuilder withStorageOperators(PartyCells... storageOperators) {
      this.storageOperators = List.of(storageOperators);
      return this;
    }

    private List<String> cells() {
      var cells = new ArrayList<>(List.of(
          changeId, licenceNumber, "", dateFinalised, transactionStatus, transactionType
      ));
      for (var group = 0; group < CsInterimCsvReader.LICENSEE_COLUMN_GROUPS; group++) {
        var licensee = group < licensees.size() ? licensees.get(group) : PartyCells.BLANK;
        cells.addAll(List.of(
            licensee.name(), "", licensee.registeredNumber(), licensee.interest(), licensee.startDate(),
            licensee.endDate()
        ));
      }
      for (var operators : List.of(explorationOperators, storageOperators)) {
        for (var group = 0; group < CsInterimCsvReader.OPERATOR_COLUMN_GROUPS; group++) {
          var operator = group < operators.size() ? operators.get(group) : PartyCells.BLANK;
          cells.addAll(List.of(operator.name(), operator.registeredNumber(), operator.startDate(), operator.endDate()));
        }
      }
      cells.add(licenceStatus);
      return cells;
    }
  }

  static final class CaseTrackerCsvBuilder {

    private final List<List<String>> rows = new ArrayList<>();

    CaseTrackerCsvBuilder withCase(String changeId, String licence, String status, String executionDate) {
      rows.add(List.of(changeId, "01/01/2024", "", licence, "Assignment", "Requestor", status, executionDate, "", "",
          "Assignment", "CS/2020/1/1"));
      return this;
    }

    byte[] build() {
      var records = new ArrayList<List<String>>();
      records.add(List.of("", "", "", ""));
      records.add(List.of("CCS License Management - Case Tracker\nLicensing Team", "", "", ""));
      records.add(List.of("", "", "", ""));
      records.add(List.of("Change ID", "Date initiated", "Case lead", "Licence", "Transaction type",
          "Requestor (industry)", "Status", "Execution date", "", "", "Transaction type guide", ""));
      records.addAll(rows);
      return csv(records, true);
    }
  }

  private static byte[] csv(List<List<String>> records, boolean byteOrderMark) {
    var text = new StringBuilder(byteOrderMark ? "\uFEFF" : "");
    try (var printer = new CSVPrinter(text, CSVFormat.DEFAULT)) {
      for (var record : records) {
        printer.printRecord(record);
      }
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    return text.toString().getBytes(StandardCharsets.UTF_8);
  }
}
