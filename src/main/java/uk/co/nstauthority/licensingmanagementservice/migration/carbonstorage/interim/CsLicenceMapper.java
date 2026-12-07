package uk.co.nstauthority.licensingmanagementservice.migration.carbonstorage.interim;

import jakarta.annotation.Nullable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceStatusType;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.operation.LicenceOperation;

/**
 * Works out the positions, status and licensees of each licence from the interim CS spreadsheet.
 *
 * <p>Each row of the Changes file is a whole copy of a licence once one change was finalised, naming past holders of
 * each role alongside current ones. A row's holders are therefore the ones whose start and end dates span the date the
 * change was finalised, and each position carries the operations that take the licence from the previous row's
 * holders to this row's.
 */
@Component
class CsLicenceMapper {

  static final String CARBON_STORAGE_PREFIX = LicenceType.CARBON_STORAGE.getPrefix();

  private static final BigDecimal WHOLE_INTEREST = new BigDecimal("100");

  private static final Comparator<CsChangeRow> CHANGE_ORDER = Comparator
      .comparing(CsChangeRow::dateFinalised)
      .thenComparingInt(CsChangeRow::rowNumber);

  /**
   * The plan for every licence the upload holds a finalised change for.
   *
   * @param organisationUnitIdByRegisteredNumber an organisation unit for every registered number the upload's
   *                                             non-pending changes name
   * @throws CsInterimImportException listing every change that cannot be carried across
   */
  CsImportPlan map(CsInterimUpload upload, Map<String, Integer> organisationUnitIdByRegisteredNumber) {
    var skipped = new ArrayList<String>();
    var warnings = new ArrayList<String>();
    var errors = new ArrayList<String>();

    var importableChanges = importableChanges(upload, skipped, warnings, errors);

    var changesByLicence = importableChanges.stream()
        .collect(Collectors.groupingBy(CsChangeRow::licenceReference, TreeMap::new, Collectors.toList()));

    var licences = new ArrayList<CsMappedLicence>();
    for (var licenceChanges : changesByLicence.values()) {
      var sortedChanges = licenceChanges.stream().sorted(CHANGE_ORDER).toList();
      var licenceMapping = new LicenceMapping(organisationUnitIdByRegisteredNumber, warnings, errors);
      licences.add(licenceMapping.map(sortedChanges));
    }

    if (!errors.isEmpty()) {
      throw new CsInterimImportException(errors);
    }

    return new CsImportPlan(licences, skipped, warnings);
  }

  /**
   * The finalised changes, checked against the Case Tracker. A change either file holds as pending is left out.
   */
  private List<CsChangeRow> importableChanges(
      CsInterimUpload upload,
      List<String> skipped,
      List<String> warnings,
      List<String> errors
  ) {
    var caseByChangeKey = upload.caseByChangeKey();

    var importableChanges = new ArrayList<CsChangeRow>();
    var seenKeys = new HashSet<String>();

    for (var change : upload.changes()) {
      var key = change.changeKey();
      var csCase = caseByChangeKey.get(key);
      var pendingIn = change.pendingIn(csCase);

      if (!isCarbonStorageReference(change.licenceReference())) {
        errors.add("%s: '%s' is not a carbon storage licence number".formatted(
            change.describe(),
            change.licenceReference()
        ));
      } else if (pendingIn.isPresent()) {
        skipped.add("%s: pending in %s".formatted(change.describe(), pendingIn.get()));
      } else if (change.dateFinalised() == null) {
        errors.add("%s: has no Date finalised".formatted(change.describe()));
      } else if (!seenKeys.add(key)) {
        errors.add("%s: the licence has more than one row for this change".formatted(change.describe()));
      } else {
        if (csCase != null && csCase.executionDate() != null
            && !csCase.executionDate().equals(change.dateFinalised())) {
          warnings.add("%s: finalised on %s, but the Case Tracker executed it on %s".formatted(
              change.describe(),
              change.dateFinalised(),
              csCase.executionDate()
          ));
        }
        importableChanges.add(change);
      }
    }

    var changeKeys = upload.changes().stream()
        .map(CsChangeRow::changeKey)
        .collect(Collectors.toSet());

    upload.cases().stream()
        .filter(csCase -> !csCase.isPending())
        .filter(csCase -> !changeKeys.contains(csCase.changeKey()))
        .forEach(csCase -> warnings.add(
            "%s: completed in the Case Tracker, but has no row in the Changes file".formatted(csCase.describe())
        ));

    return importableChanges;
  }

  private static boolean isCarbonStorageReference(String licenceReference) {
    return licenceReference.startsWith(CARBON_STORAGE_PREFIX)
        && licenceReference.length() > CARBON_STORAGE_PREFIX.length();
  }

  /**
   * Replays one licence's changes, keeping what the licence holds after each.
   */
  private static final class LicenceMapping {

    private final Map<String, Integer> organisationUnitIdByRegisteredNumber;
    private final List<String> warnings;
    private final List<String> errors;

    private final Set<Integer> licenseeIds = new TreeSet<>();
    private final Map<Integer, BigDecimal> equityByOrganisationId = new HashMap<>();
    private Integer explorationOperatorId;
    private Integer storageOperatorId;

    private LicenceMapping(
        Map<String, Integer> organisationUnitIdByRegisteredNumber,
        List<String> warnings,
        List<String> errors
    ) {
      this.organisationUnitIdByRegisteredNumber = organisationUnitIdByRegisteredNumber;
      this.warnings = warnings;
      this.errors = errors;
    }

    private CsMappedLicence map(List<CsChangeRow> changes) {
      var positions = changes.stream().map(this::position).toList();

      var firstChange = changes.getFirst();
      var lastChange = changes.getLast();
      var status = status(lastChange);
      var statusDate = status == LicenceStatusType.EXTANT ? firstChange.dateFinalised() : lastChange.dateFinalised();

      if (licenseeIds.isEmpty()) {
        warnings.add("%s: the licence holds no licensees after its last change".formatted(lastChange.describe()));
      }

      return new CsMappedLicence(
          lastChange.licenceReference(),
          positions,
          status,
          statusDate,
          List.copyOf(licenseeIds)
      );
    }

    private CsMappedPosition position(CsChangeRow change) {
      var date = change.dateFinalised();
      var changes = new ArrayList<List<LicenceOperation>>();

      var heldLicensees = heldLicensees(change);
      licenseeChange(heldLicensees.keySet()).ifPresent(changes::add);
      equityChange(change, heldLicensees).ifPresent(changes::add);
      operatorChanges(change).forEach(changes::add);

      return new CsMappedPosition(change.changeId(), date, List.copyOf(changes));
    }

    /**
     * A licence always has an operator of one kind or the other, so a row naming no operator at all has not recorded
     * them rather than removed them, and the operators are left as they were.
     */
    private List<List<LicenceOperation>> operatorChanges(CsChangeRow change) {
      var namesNoOperator = change.explorationOperators().isEmpty() && change.storageOperators().isEmpty();
      var hasOperator = explorationOperatorId != null || storageOperatorId != null;

      if (namesNoOperator && hasOperator) {
        warnings.add("%s: names no operators, so the operators are left as they were".formatted(change.describe()));
        return List.of();
      }

      var changes = new ArrayList<List<LicenceOperation>>();

      var newExplorationOperatorId = operatorId(change, change.explorationOperators(), "exploration operators");
      if (!Objects.equals(explorationOperatorId, newExplorationOperatorId)) {
        changes.add(List.of(LicenceOperation.newExplorationOperatorOperation()
            .withOperator(newExplorationOperatorId)
            .build()));
        explorationOperatorId = newExplorationOperatorId;
      }

      var newStorageOperatorId = operatorId(change, change.storageOperators(), "storage operators");
      if (!Objects.equals(storageOperatorId, newStorageOperatorId)) {
        changes.add(List.of(LicenceOperation.newStorageOperatorOperation()
            .withOperator(newStorageOperatorId)
            .build()));
        storageOperatorId = newStorageOperatorId;
      }

      return changes;
    }

    /**
     * The licensees holding the licence on the date of the change, by organisation unit.
     */
    private Map<Integer, CsParty> heldLicensees(CsChangeRow change) {
      var heldLicensees = new LinkedHashMap<Integer, CsParty>();
      for (var licensee : change.licensees()) {
        if (licensee.heldOn(change.dateFinalised())
            && heldLicensees.putIfAbsent(organisationUnitId(licensee), licensee) != null) {
          warnings.add("%s: licensee %s is named more than once; the first is used".formatted(
              change.describe(),
              licensee.registeredNumber()
          ));
        }
      }
      return heldLicensees;
    }

    private Optional<List<LicenceOperation>> licenseeChange(Set<Integer> heldLicenseeIds) {
      var licenseesToAdd = heldLicenseeIds.stream().filter(id -> !licenseeIds.contains(id)).sorted().toList();
      var licenseesToRemove = licenseeIds.stream().filter(id -> !heldLicenseeIds.contains(id)).sorted().toList();

      if (licenseesToAdd.isEmpty() && licenseesToRemove.isEmpty()) {
        return Optional.empty();
      }

      licenseeIds.addAll(licenseesToAdd);
      licenseesToRemove.forEach(licenseeIds::remove);

      return Optional.of(List.of(LicenceOperation.newLicenseeOperation()
          .withLicenseesToAdd(licenseesToAdd)
          .withLicenseesToRemove(licenseesToRemove)
          .build()));
    }

    /**
     * Sets the beneficial interest of every licensee whose interest has changed, and takes the interest of any
     * licensee that has left to zero. A sole licensee given no interest holds all of it; a licensee among several given
     * no interest keeps whatever it held before.
     */
    private Optional<List<LicenceOperation>> equityChange(
        CsChangeRow change,
        Map<Integer, CsParty> heldLicensees
    ) {
      var newEquityByOrganisationId = new TreeMap<Integer, BigDecimal>();
      equityByOrganisationId.forEach((organisationId, equity) -> {
        if (!heldLicensees.containsKey(organisationId) && equity.signum() != 0) {
          newEquityByOrganisationId.put(organisationId, BigDecimal.ZERO);
        }
      });

      var interestsGiven = true;
      for (var heldLicensee : heldLicensees.entrySet()) {
        var beneficialInterest = heldLicensee.getValue().beneficialInterest();
        if (beneficialInterest == null && heldLicensees.size() == 1) {
          beneficialInterest = WHOLE_INTEREST;
        }

        if (beneficialInterest == null) {
          interestsGiven = false;
          warnings.add("%s: no beneficial interest is given for licensee %s, so it is left as it was".formatted(
              change.describe(),
              heldLicensee.getValue().registeredNumber()
          ));
        } else {
          var currentEquity = equityByOrganisationId.get(heldLicensee.getKey());
          if (currentEquity == null || currentEquity.compareTo(beneficialInterest) != 0) {
            newEquityByOrganisationId.put(heldLicensee.getKey(), beneficialInterest);
          }
        }
      }

      if (newEquityByOrganisationId.isEmpty()) {
        return Optional.empty();
      }

      equityByOrganisationId.putAll(newEquityByOrganisationId);

      var totalEquity = heldLicensees.keySet().stream()
          .map(organisationId -> equityByOrganisationId.getOrDefault(organisationId, BigDecimal.ZERO))
          .reduce(BigDecimal.ZERO, BigDecimal::add);
      if (interestsGiven && !heldLicensees.isEmpty() && totalEquity.compareTo(WHOLE_INTEREST) != 0) {
        warnings.add("%s: the licensees' beneficial interests add up to %s%%".formatted(
            change.describe(),
            totalEquity.toPlainString()
        ));
      }

      return Optional.of(newEquityByOrganisationId.entrySet().stream()
          .<LicenceOperation>map(equity -> LicenceOperation.newSetEquityOperation()
              .withTransferTo(equity.getKey())
              .withEquity(equity.getValue())
              .build())
          .toList());
    }

    /**
     * The operator holding the role on the date of the change. Where the spreadsheet has several holding it at once,
     * the one that started most recently is taken to have taken over.
     */
    @Nullable
    private Integer operatorId(CsChangeRow change, List<CsParty> operators, String role) {
      var heldOperators = operators.stream()
          .filter(operator -> operator.heldOn(change.dateFinalised()))
          .toList();

      if (heldOperators.isEmpty()) {
        return null;
      }

      var operator = heldOperators.stream()
          .max(Comparator.comparing(CsParty::startDate, Comparator.nullsFirst(Comparator.naturalOrder())))
          .orElseThrow();

      if (heldOperators.size() > 1) {
        warnings.add("%s: %d %s are current (%s); %s, which started last, is used".formatted(
            change.describe(),
            heldOperators.size(),
            role,
            heldOperators.stream().map(CsParty::name).collect(Collectors.joining(", ")),
            operator.name()
        ));
      }

      return organisationUnitId(operator);
    }

    private Integer organisationUnitId(CsParty party) {
      return Objects.requireNonNull(
          organisationUnitIdByRegisteredNumber.get(party.registeredNumber()),
          () -> "No organisation unit was resolved for registered number " + party.registeredNumber()
      );
    }

    /**
     * The status the licence is left in by its last change. The spreadsheet records a surrendered or split licence as
     * terminated, so the kind of change that ended it says which.
     */
    @Nullable
    private LicenceStatusType status(CsChangeRow lastChange) {
      return switch (lastChange.licenceStatus().toLowerCase(Locale.UK)) {
        case "extant" -> LicenceStatusType.EXTANT;
        case "expired" -> LicenceStatusType.EXPIRED;
        case "revoked" -> LicenceStatusType.REVOKED;
        case "surrendered" -> LicenceStatusType.SURRENDERED;
        case "split" -> LicenceStatusType.SPLIT_AND_TERMINATED;
        case "terminated" -> terminatedStatus(lastChange);
        default -> {
          errors.add("%s: '%s' is not a licence status this import knows".formatted(
              lastChange.describe(),
              lastChange.licenceStatus()
          ));
          yield null;
        }
      };
    }

    private LicenceStatusType terminatedStatus(CsChangeRow lastChange) {
      return switch (lastChange.transactionType().toLowerCase(Locale.UK)) {
        case "full surrender" -> LicenceStatusType.SURRENDERED;
        case "licence division" -> LicenceStatusType.SPLIT_AND_TERMINATED;
        default -> {
          warnings.add("%s: terminated by a '%s', which has no matching status; recorded as surrendered".formatted(
              lastChange.describe(),
              lastChange.transactionType()
          ));
          yield LicenceStatusType.SURRENDERED;
        }
      };
    }
  }
}
