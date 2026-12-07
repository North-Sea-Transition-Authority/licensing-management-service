package uk.co.nstauthority.licensingmanagementservice.migration.carbonstorage.interim;

import jakarta.annotation.Nullable;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVRecord;
import org.apache.commons.io.input.BOMInputStream;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import org.springframework.stereotype.Component;

/**
 * Reads the two CSV exports of the interim CS spreadsheet. Columns are found by their heading rather than their
 * position, since the spreadsheet is maintained by hand and its headings carry stray spaces and colons that are
 * ignored here. Every problem in the files is collected before giving up, so they can all be fixed in one go.
 */
@Component
class CsInterimCsvReader {

  static final int LICENSEE_COLUMN_GROUPS = 4;
  static final int OPERATOR_COLUMN_GROUPS = 3;

  private static final int COMPANIES_HOUSE_NUMBER_LENGTH = 8;

  private static final List<DateTimeFormatter> DATE_FORMATS = List.of(
      DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT),
      DateTimeFormatter.ofPattern("d MMMM uuuu", Locale.UK).withResolverStyle(ResolverStyle.STRICT)
  );

  private static final String CHANGE_ID = "change id";
  private static final String CHANGES_FILE = "Changes";
  private static final String CASE_TRACKER_FILE = "Case Tracker";

  /**
   * Reads both files.
   *
   * @throws CsInterimImportException listing every problem found in either file
   */
  CsInterimUpload read(byte[] changesCsv, byte[] caseTrackerCsv) {
    var errors = new ArrayList<String>();

    var changes = readChanges(parse(changesCsv), errors);
    var cases = readCases(parse(caseTrackerCsv), errors);

    if (!errors.isEmpty()) {
      throw new CsInterimImportException(errors);
    }

    return new CsInterimUpload(changes, cases);
  }

  private List<CsChangeRow> readChanges(List<CSVRecord> records, List<String> errors) {
    if (records.isEmpty()) {
      errors.add("The Changes file is empty");
      return List.of();
    }

    var columns = new Columns(CHANGES_FILE, records.getFirst(), errors);
    var changeId = columns.find(CHANGE_ID);
    var licenceNumber = columns.find("licence number");
    var dateFinalised = columns.find("date finalised");
    var transactionStatus = columns.find("transaction status");
    var transactionType = columns.find("transaction type");
    var licenceStatus = columns.find("licence status");
    var licenseeColumns = new ArrayList<PartyColumns>();
    for (var group = 1; group <= LICENSEE_COLUMN_GROUPS; group++) {
      licenseeColumns.add(PartyColumns.licensee(columns, group));
    }
    var explorationOperatorColumns = new ArrayList<PartyColumns>();
    var storageOperatorColumns = new ArrayList<PartyColumns>();
    for (var group = 1; group <= OPERATOR_COLUMN_GROUPS; group++) {
      explorationOperatorColumns.add(PartyColumns.explorationOperator(columns, group));
      storageOperatorColumns.add(PartyColumns.storageOperator(columns, group));
    }

    if (columns.hasMissing()) {
      return List.of();
    }

    var changes = new ArrayList<CsChangeRow>();
    for (var record : records.subList(1, records.size())) {
      var row = new Row(CHANGES_FILE, record, errors);
      if (row.text(changeId).isEmpty()) {
        continue;
      }

      changes.add(new CsChangeRow(
          row.number(),
          row.text(changeId),
          row.text(licenceNumber).toUpperCase(Locale.UK),
          row.text(transactionType),
          row.text(transactionStatus),
          row.text(licenceStatus),
          row.date(dateFinalised),
          row.parties(licenseeColumns),
          row.parties(explorationOperatorColumns),
          row.parties(storageOperatorColumns)
      ));
    }
    return changes;
  }

  /**
   * The Case Tracker carries a title block above its heading row and a lookup table to the right of its cases, so the
   * heading row is found by its first cell and only the case columns are read.
   */
  private List<CsCase> readCases(List<CSVRecord> records, List<String> errors) {
    var headingIndex = -1;
    for (var index = 0; index < records.size() && headingIndex < 0; index++) {
      if (CHANGE_ID.equals(Columns.normalise(cell(records.get(index), 0)))) {
        headingIndex = index;
      }
    }

    if (headingIndex < 0) {
      errors.add("The Case Tracker file has no heading row starting with 'Change ID'");
      return List.of();
    }

    var columns = new Columns(CASE_TRACKER_FILE, records.get(headingIndex), errors);
    var changeId = columns.find(CHANGE_ID);
    var licence = columns.find("licence");
    var status = columns.find("status");
    var executionDate = columns.find("execution date");

    if (columns.hasMissing()) {
      return List.of();
    }

    var cases = new ArrayList<CsCase>();
    for (var record : records.subList(headingIndex + 1, records.size())) {
      var row = new Row(CASE_TRACKER_FILE, record, errors);
      if (row.text(changeId).isEmpty()) {
        continue;
      }

      cases.add(new CsCase(
          row.number(),
          row.text(changeId),
          row.text(licence).toUpperCase(Locale.UK),
          row.text(status),
          row.date(executionDate)
      ));
    }
    return cases;
  }

  private static List<CSVRecord> parse(byte[] csv) {
    try (
        var input = BOMInputStream.builder().setInputStream(new ByteArrayInputStream(csv)).get();
        var parser = CSVFormat.DEFAULT.parse(new InputStreamReader(input, StandardCharsets.UTF_8))
    ) {
      return parser.getRecords();
    } catch (IOException e) {
      throw new UncheckedIOException("Could not read the uploaded CSV", e);
    }
  }

  private static String cell(CSVRecord record, int index) {
    if (index >= record.size()) {
      return "";
    }
    return StringUtils.normalizeSpace(record.get(index));
  }

  /**
   * Companies House numbers are eight characters, but a spreadsheet treating one as a number drops its leading zeros.
   */
  static String normaliseRegisteredNumber(String registeredNumber) {
    var normalised = StringUtils.deleteWhitespace(registeredNumber).toUpperCase(Locale.UK);
    if (StringUtils.isNumeric(normalised)) {
      return StringUtils.leftPad(normalised, COMPANIES_HOUSE_NUMBER_LENGTH, '0');
    }
    return normalised;
  }

  /**
   * The columns of one file, keyed by their normalised heading.
   */
  private static final class Columns {

    private final String file;
    private final Map<String, Integer> indexByHeading = new HashMap<>();
    private final List<String> errors;
    private boolean missing;

    private Columns(String file, CSVRecord headings, List<String> errors) {
      this.file = file;
      this.errors = errors;
      for (var index = 0; index < headings.size(); index++) {
        indexByHeading.putIfAbsent(normalise(headings.get(index)), index);
      }
    }

    /**
     * Headings are compared ignoring case, runs of whitespace and a trailing colon.
     */
    private static String normalise(String heading) {
      return Strings.CS.removeEnd(StringUtils.normalizeSpace(heading), ":").strip().toLowerCase(Locale.UK);
    }

    /**
     * The index of the first of the given headings the file has.
     */
    private int find(String... headings) {
      for (var heading : headings) {
        var index = indexByHeading.get(heading);
        if (index != null) {
          return index;
        }
      }
      errors.add("The %s file has no '%s' column".formatted(file, headings[0]));
      missing = true;
      return -1;
    }

    private boolean hasMissing() {
      return missing;
    }
  }

  /**
   * The columns describing one licensee or operator. Operators carry no beneficial interest column.
   */
  private record PartyColumns(String role, int name, int registeredNumber, int beneficialInterest, int startDate,
                              int endDate) {

    private static final int NO_COLUMN = -1;

    private static PartyColumns licensee(Columns columns, int group) {
      return new PartyColumns(
          "Licensee " + group,
          columns.find("licensee " + group),
          columns.find("comp reg. licensee " + group),
          columns.find("licensee %d beneficial interest".formatted(group)),
          columns.find("licensee %d start date".formatted(group)),
          columns.find("licensee %d end date".formatted(group))
      );
    }

    private static PartyColumns explorationOperator(Columns columns, int group) {
      return operator(columns, "exploration operator", "Exploration Operator " + group, group);
    }

    private static PartyColumns storageOperator(Columns columns, int group) {
      return operator(columns, "storage operator", "Storage Operator " + group, group);
    }

    // The spreadsheet heads its first storage operator end date column "Storage Operator end date 1"
    private static PartyColumns operator(Columns columns, String role, String description, int group) {
      return new PartyColumns(
          description,
          columns.find("%s %d".formatted(role, group)),
          columns.find("comp reg. %s %d".formatted(role, group)),
          NO_COLUMN,
          columns.find("%s %d start date".formatted(role, group)),
          columns.find("%s %d end date".formatted(role, group), "%s end date %d".formatted(role, group))
      );
    }
  }

  /**
   * One record of a file, reporting problems with its cells against its row number.
   */
  private record Row(String file, CSVRecord record, List<String> errors) {

    private int number() {
      return Math.toIntExact(record.getRecordNumber());
    }

    private String text(int column) {
      return cell(record, column);
    }

    @Nullable
    private LocalDate date(int column) {
      var value = text(column);
      if (value.isEmpty()) {
        return null;
      }

      for (var format : DATE_FORMATS) {
        try {
          return LocalDate.parse(value, format);
        } catch (DateTimeParseException e) {
          // Try the next format
        }
      }

      error(column, "'%s' is not a date".formatted(value));
      return null;
    }

    @Nullable
    private BigDecimal percentage(int column) {
      var value = StringUtils.removeEnd(text(column), "%").strip();
      if (value.isEmpty()) {
        return null;
      }

      try {
        return new BigDecimal(value);
      } catch (NumberFormatException e) {
        error(column, "'%s' is not a percentage".formatted(text(column)));
        return null;
      }
    }

    private List<CsParty> parties(List<PartyColumns> partyColumns) {
      var parties = new ArrayList<CsParty>();
      for (var columns : partyColumns) {
        party(columns).ifPresent(parties::add);
      }
      return List.copyOf(parties);
    }

    private Optional<CsParty> party(PartyColumns columns) {
      var name = text(columns.name());
      var registeredNumber = text(columns.registeredNumber());
      if (name.isEmpty() && registeredNumber.isEmpty()) {
        return Optional.empty();
      }

      if (registeredNumber.isEmpty()) {
        error(columns.registeredNumber(), "%s '%s' has no company registration number".formatted(columns.role(), name));
        return Optional.empty();
      }

      var beneficialInterest = columns.beneficialInterest() == PartyColumns.NO_COLUMN
          ? null
          : percentage(columns.beneficialInterest());

      return Optional.of(new CsParty(
          name.isEmpty() ? registeredNumber : name,
          normaliseRegisteredNumber(registeredNumber),
          beneficialInterest,
          date(columns.startDate()),
          date(columns.endDate())
      ));
    }

    private void error(int column, String problem) {
      errors.add("%s row %d, column %d: %s".formatted(file, number(), column + 1, problem));
    }
  }
}
