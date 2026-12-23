package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.AddPositionChangeType;
import uk.co.nstauthority.licensingmanagementservice.util.DateUtil;

@Service
public class LicenceAssignmentApplicationService {

  private static final String APPLICATION_REFERENCE_FORMAT = "LAA/%d/%d";

  private final LicenceAssignmentApplicationRepository licenceAssignmentApplicationRepository;
  private final LicenceAssignmentApplicationDetailRepository licenceAssignmentApplicationDetailRepository;
  private final LicenceAssignmentApplicationLicenceRepository licenceAssignmentApplicationLicenceRepository;
  private final LicenceAssignmentApplicationChangeRepository licenceAssignmentApplicationChangeRepository;
  private final Clock clock;

  LicenceAssignmentApplicationService(
      LicenceAssignmentApplicationRepository licenceAssignmentApplicationRepository,
      LicenceAssignmentApplicationDetailRepository licenceAssignmentApplicationDetailRepository,
      LicenceAssignmentApplicationLicenceRepository licenceAssignmentApplicationLicenceRepository,
      LicenceAssignmentApplicationChangeRepository licenceAssignmentApplicationChangeRepository,
      Clock clock
  ) {
    this.licenceAssignmentApplicationRepository = licenceAssignmentApplicationRepository;
    this.licenceAssignmentApplicationDetailRepository = licenceAssignmentApplicationDetailRepository;
    this.licenceAssignmentApplicationLicenceRepository = licenceAssignmentApplicationLicenceRepository;
    this.licenceAssignmentApplicationChangeRepository = licenceAssignmentApplicationChangeRepository;
    this.clock = clock;
  }

  @Transactional
  public LicenceAssignmentApplicationDetail createDraft(
      LicenceType licenceType,
      Integer responsibleOrganisationUnitId,
      String applicantReference,
      LocalDate plannedDate,
      ServiceUserDetail user
  ) {
    var application = licenceAssignmentApplicationRepository.save(new LicenceAssignmentApplication());

    var detail = new LicenceAssignmentApplicationDetail();
    detail.setLicenceAssignmentApplication(application);
    detail.setVersionNumber(1);
    detail.setStatus(ApplicationStatus.DRAFT);
    detail.setCreatedDatetime(Instant.now(clock));
    detail.setCreatedByWuaId(user.wuaId());
    detail.setResponsibleOrganisationUnitId(responsibleOrganisationUnitId);
    detail.setLicenceType(licenceType);
    detail.setApplicantReference(applicantReference);
    detail.setPlannedDate(plannedDate);

    return licenceAssignmentApplicationDetailRepository.save(detail);
  }

  @Transactional
  public void deleteDraft(LicenceAssignmentApplicationDetail detail) {
    detail.setStatus(ApplicationStatus.DELETED);
    licenceAssignmentApplicationDetailRepository.save(detail);
  }

  @Transactional
  public LicenceAssignmentApplication submit(LicenceAssignmentApplicationDetail detail, ServiceUserDetail user) {
    var application = detail.getLicenceAssignmentApplication();
    application.setApplicationReference(generateApplicationReference());
    licenceAssignmentApplicationRepository.save(application);

    detail.setStatus(ApplicationStatus.SUBMITTED);
    detail.setSubmittedDatetime(Instant.now(clock));
    detail.setSubmittedByWuaId(user.wuaId());
    licenceAssignmentApplicationDetailRepository.save(detail);

    return application;
  }

  @Transactional
  public void setSupportingInformation(
      LicenceAssignmentApplicationDetail detail,
      Boolean hasSupportingDocuments,
      String additionalInformation
  ) {
    detail.setHasSupportingDocuments(hasSupportingDocuments);
    detail.setAdditionalInformation(additionalInformation);
    licenceAssignmentApplicationDetailRepository.save(detail);
  }

  @Transactional
  public void saveDetail(LicenceAssignmentApplicationDetail detail) {
    licenceAssignmentApplicationDetailRepository.save(detail);
  }

  public Optional<LicenceAssignmentApplicationDetail> findDetailById(UUID id) {
    return licenceAssignmentApplicationDetailRepository.findById(id);
  }

  public List<LicenceAssignmentApplicationLicence> getLicences(LicenceAssignmentApplicationDetail detail) {
    return licenceAssignmentApplicationLicenceRepository.findAllByApplicationDetailOrderByDisplayOrder(detail);
  }

  @Transactional
  public void setLicences(LicenceAssignmentApplicationDetail detail, List<Licence> licences) {
    var existingByLicenceId = getLicences(detail).stream()
        .collect(Collectors.toMap(applicationLicence -> applicationLicence.getLicence().getId(), Function.identity()));
    var selectedByLicenceId = licences.stream()
        .collect(Collectors.toMap(Licence::getId, Function.identity(), (first, second) -> first, LinkedHashMap::new));

    var removed = existingByLicenceId.values().stream()
        .filter(applicationLicence -> !selectedByLicenceId.containsKey(applicationLicence.getLicence().getId()))
        .toList();
    licenceAssignmentApplicationChangeRepository.deleteAll(
        licenceAssignmentApplicationChangeRepository.findAllByApplicationLicenceIn(removed)
    );
    licenceAssignmentApplicationLicenceRepository.deleteAll(removed);

    var applicationLicences = new ArrayList<LicenceAssignmentApplicationLicence>();
    selectedByLicenceId.values().forEach(licence -> {
      var applicationLicence = Optional.ofNullable(existingByLicenceId.get(licence.getId()))
          .orElseGet(() -> new LicenceAssignmentApplicationLicence(detail, licence));
      applicationLicence.setDisplayOrder(applicationLicences.size() + 1);
      applicationLicences.add(applicationLicence);
    });
    licenceAssignmentApplicationLicenceRepository.saveAll(applicationLicences);
  }

  public List<AddPositionChangeType> getChangeTypesForLicence(LicenceAssignmentApplicationLicence applicationLicence) {
    var licenceType = applicationLicence.getApplicationDetail().getLicenceType();
    return licenceAssignmentApplicationChangeRepository.findAllByApplicationLicence(applicationLicence).stream()
        .map(LicenceAssignmentApplicationChange::getChangeType)
        .filter(changeType -> changeType.isAvailableForAssignment(licenceType))
        .sorted(Comparator.comparing(AddPositionChangeType::getDisplayOrder))
        .toList();
  }

  public List<AddPositionChangeType> getChangeTypesForApplication(LicenceAssignmentApplicationDetail detail) {
    var licenceType = detail.getLicenceType();
    return licenceAssignmentApplicationChangeRepository.findAllByApplicationLicence_ApplicationDetail(detail).stream()
        .map(LicenceAssignmentApplicationChange::getChangeType)
        .filter(changeType -> changeType.isAvailableForAssignment(licenceType))
        .toList();
  }

  public Map<UUID, List<AddPositionChangeType>> getChangeTypesByApplicationLicenceId(LicenceAssignmentApplicationDetail detail) {
    var licenceType = detail.getLicenceType();
    return licenceAssignmentApplicationChangeRepository.findAllByApplicationLicence_ApplicationDetail(detail).stream()
        .filter(change -> change.getChangeType().isAvailableForAssignment(licenceType))
        .sorted(Comparator.comparing(change -> change.getChangeType().getDisplayOrder()))
        .collect(Collectors.groupingBy(
            change -> change.getApplicationLicence().getId(),
            Collectors.mapping(LicenceAssignmentApplicationChange::getChangeType, Collectors.toList())
        ));
  }

  @Transactional
  public void setChangeTypes(
      LicenceAssignmentApplicationLicence applicationLicence,
      Collection<AddPositionChangeType> changeTypes
  ) {
    var existing = licenceAssignmentApplicationChangeRepository.findAllByApplicationLicence(applicationLicence);
    var existingChangeTypes = existing.stream()
        .map(LicenceAssignmentApplicationChange::getChangeType)
        .collect(Collectors.toSet());

    licenceAssignmentApplicationChangeRepository.deleteAll(existing.stream()
        .filter(change -> !changeTypes.contains(change.getChangeType()))
        .toList());
    licenceAssignmentApplicationChangeRepository.saveAll(changeTypes.stream()
        .distinct()
        .filter(changeType -> !existingChangeTypes.contains(changeType))
        .map(changeType -> new LicenceAssignmentApplicationChange(applicationLicence, changeType))
        .toList());
  }

  private String generateApplicationReference() {
    var currentYear = LocalDate.now(clock).getYear();
    var submissionsForYear = licenceAssignmentApplicationDetailRepository.countByVersionNumberAndSubmittedDatetimeBetween(
        1,
        DateUtil.getStartOfYear(clock, currentYear),
        DateUtil.getEndOfYear(clock, currentYear)
    );
    return APPLICATION_REFERENCE_FORMAT.formatted(currentYear, submissionsForYear + 1);
  }
}
