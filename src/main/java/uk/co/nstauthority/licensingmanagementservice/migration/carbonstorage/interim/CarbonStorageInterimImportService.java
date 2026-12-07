package uk.co.nstauthority.licensingmanagementservice.migration.carbonstorage.interim;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceService;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.licenceresponsibleorganisation.LicenceResponsibleOrganisationService;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicenceCleardownService;
import uk.co.nstauthority.licensingmanagementservice.licence.position.LicencePositionService;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChangeService;
import uk.co.nstauthority.licensingmanagementservice.licence.position.change.LicencePositionChangeStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.status.LicenceStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.status.LicenceStatusRepository;
import uk.co.nstauthority.licensingmanagementservice.licence.transaction.LicenceTransaction;
import uk.co.nstauthority.licensingmanagementservice.licence.transaction.LicenceTransactionService;
import uk.co.nstauthority.licensingmanagementservice.util.ListUtil;

/**
 * Loads carbon storage licences from the two CSV exports of the interim CS spreadsheet: a licence for each licence
 * number, a position for each finalised change to it, its status and its current licensees.
 *
 * <p>A licence that already exists keeps its id, schedule and contacts, but everything it holds is cleared and rebuilt
 * from the spreadsheet, so an import can be run again with corrected data.
 *
 * <p>The files are read, the organisations looked up in the Energy Portal and the positions worked out before the
 * transaction that writes them is opened. That transaction writes every licence or none.
 */
@Service
public class CarbonStorageInterimImportService {

  private final CsInterimCsvReader csInterimCsvReader;
  private final CsOrganisationResolver csOrganisationResolver;
  private final CsLicenceMapper csLicenceMapper;
  private final LicenceService licenceService;
  private final LicenceCleardownService licenceCleardownService;
  private final LicenceTransactionService licenceTransactionService;
  private final LicencePositionService licencePositionService;
  private final LicencePositionChangeService licencePositionChangeService;
  private final LicenceStatusRepository licenceStatusRepository;
  private final LicenceResponsibleOrganisationService licenceResponsibleOrganisationService;
  private final TransactionOperations transactionOperations;

  CarbonStorageInterimImportService(
      CsInterimCsvReader csInterimCsvReader,
      CsOrganisationResolver csOrganisationResolver,
      CsLicenceMapper csLicenceMapper,
      LicenceService licenceService,
      LicenceCleardownService licenceCleardownService,
      LicenceTransactionService licenceTransactionService,
      LicencePositionService licencePositionService,
      LicencePositionChangeService licencePositionChangeService,
      LicenceStatusRepository licenceStatusRepository,
      LicenceResponsibleOrganisationService licenceResponsibleOrganisationService,
      TransactionOperations transactionOperations
  ) {
    this.csInterimCsvReader = csInterimCsvReader;
    this.csOrganisationResolver = csOrganisationResolver;
    this.csLicenceMapper = csLicenceMapper;
    this.licenceService = licenceService;
    this.licenceCleardownService = licenceCleardownService;
    this.licenceTransactionService = licenceTransactionService;
    this.licencePositionService = licencePositionService;
    this.licencePositionChangeService = licencePositionChangeService;
    this.licenceStatusRepository = licenceStatusRepository;
    this.licenceResponsibleOrganisationService = licenceResponsibleOrganisationService;
    this.transactionOperations = transactionOperations;
  }

  /**
   * Imports the licences the two files hold.
   *
   * @param changesCsv     the Changes_CS_Licences export
   * @param caseTrackerCsv the Case_Tracker export
   * @throws CsInterimImportException if the upload cannot be imported as it stands, in which case nothing is written
   */
  public CsInterimImportReport importLicences(byte[] changesCsv, byte[] caseTrackerCsv) {
    var upload = csInterimCsvReader.read(changesCsv, caseTrackerCsv);
    var organisationUnitIdByRegisteredNumber =
        csOrganisationResolver.resolve(upload.organisationNameByRegisteredNumber());
    var plan = csLicenceMapper.map(upload, organisationUnitIdByRegisteredNumber);

    return transactionOperations.execute(status -> write(plan));
  }

  private CsInterimImportReport write(CsImportPlan plan) {
    var existingLicenceByReference = existingLicences(plan);
    existingLicenceByReference.values().forEach(licenceCleardownService::clear);

    var licenceByReference = new HashMap<>(existingLicenceByReference);
    var newLicences = newLicences(plan, existingLicenceByReference);
    licenceService.saveLicences(newLicences)
        .forEach(licence -> licenceByReference.put(licence.getLicenceReference(), licence));

    var transactionByChangeId = new HashMap<String, LicenceTransaction>();
    var positionsSaved = 0;
    var changesSaved = 0;

    for (var mappedLicence : plan.licences()) {
      var licence = licenceByReference.get(mappedLicence.licenceReference());

      for (var mappedPosition : mappedLicence.positions()) {
        var licenceTransaction = transactionByChangeId.computeIfAbsent(
            mappedPosition.changeId(),
            licenceTransactionService::createLicenceTransaction
        );
        var licencePosition = licencePositionService.createLicencePosition(
            licence,
            licenceTransaction,
            mappedPosition.positionDate()
        );
        positionsSaved++;

        var changeOrder = 0;
        for (var operations : mappedPosition.changes()) {
          licencePositionChangeService.createLicencePositionChange(
              licencePosition,
              operations,
              ++changeOrder,
              LicencePositionChangeStatus.CONSENTED
          );
          changesSaved++;
        }
      }

      saveStatus(licence, mappedLicence);
      licenceResponsibleOrganisationService.saveLicenseesFromForm(
          licence,
          ListUtil.toStrings(mappedLicence.licenseeIds())
      );
    }

    return new CsInterimImportReport(
        newLicences.size(),
        existingLicenceByReference.size(),
        transactionByChangeId.size(),
        positionsSaved,
        changesSaved,
        plan.skipped(),
        plan.warnings()
    );
  }

  /**
   * The licences of the plan that already exist. The import only ever replaces a carbon storage licence.
   */
  private Map<String, Licence> existingLicences(CsImportPlan plan) {
    var existingLicenceByReference = new LinkedHashMap<String, Licence>();
    var errors = new ArrayList<String>();

    var allReferences = plan.licences().stream().map(CsMappedLicence::licenceReference).collect(Collectors.toSet());

    for (var licence : licenceService.getLicencesByReference(allReferences)) {
      if (LicenceType.CARBON_STORAGE == licence.getType()) {
        existingLicenceByReference.put(licence.getLicenceReference(), licence);
      } else {
        errors.add("%s already exists as a %s licence".formatted(
            licence.getLicenceReference(),
            licence.getType().getDisplayName()
        ));
      }
    }

    if (!errors.isEmpty()) {
      throw new CsInterimImportException(errors);
    }

    return existingLicenceByReference;
  }

  private ArrayList<Licence> newLicences(CsImportPlan plan, Map<String, Licence> existingLicenceByReference) {
    var nextLicenceId = licenceService.getNextLicenceId();
    var newLicences = new ArrayList<Licence>();

    for (var mappedLicence : plan.licences()) {
      if (!existingLicenceByReference.containsKey(mappedLicence.licenceReference())) {
        var licence = new Licence();
        licence.setId(nextLicenceId++);
        licence.setType(LicenceType.CARBON_STORAGE);
        licence.setPrefix(LicenceType.CARBON_STORAGE.getPrefix());
        licence.setLicenceNumber(mappedLicence.licenceNumber());
        licence.setLicenceReference(mappedLicence.licenceReference());
        newLicences.add(licence);
      }
    }

    return newLicences;
  }

  /**
   * Leaves the licence's current status as the spreadsheet has it, keeping the statuses that came before.
   *
   * <p>The spreadsheet records the licence up to its last change, so a status dated after the spreadsheet's, or on the
   * same date but different, was left by an earlier import of data since corrected, and is removed. A current status
   * that then matches the spreadsheet's has its date corrected; any other is followed by the spreadsheet's.
   */
  private void saveStatus(Licence licence, CsMappedLicence mappedLicence) {
    var statusDate = mappedLicence.statusDate();
    var statuses = licenceStatusRepository.findAllByLicence(licence);

    var supersededStatuses = statuses.stream()
        .filter(status -> status.getStatusDate() != null)
        .filter(status -> status.getStatusDate().isAfter(statusDate)
            || (status.getStatusDate().isEqual(statusDate) && status.getStatus() != mappedLicence.status()))
        .toList();
    licenceStatusRepository.deleteAll(supersededStatuses);

    var licenceStatus = statuses.stream()
        .filter(status -> !supersededStatuses.contains(status))
        .max(Comparator.comparing(LicenceStatus::getStatusDate, Comparator.nullsFirst(Comparator.naturalOrder())))
        .filter(currentStatus -> currentStatus.getStatus() == mappedLicence.status())
        .orElseGet(() -> {
          var newStatus = new LicenceStatus();
          newStatus.setLicence(licence);
          newStatus.setStatus(mappedLicence.status());
          return newStatus;
        });

    licenceStatus.setStatusDate(statusDate);
    licenceStatusRepository.save(licenceStatus);
  }
}
