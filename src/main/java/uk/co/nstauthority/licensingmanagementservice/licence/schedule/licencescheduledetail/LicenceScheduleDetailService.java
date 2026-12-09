package uk.co.nstauthority.licensingmanagementservice.licence.schedule.licencescheduledetail;

import jakarta.transaction.Transactional;
import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authentication.UserDetailService;
import uk.co.nstauthority.licensingmanagementservice.exception.LmsEntityNotFoundException;
import uk.co.nstauthority.licensingmanagementservice.formatting.DateFormatUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.LicenceSchedule;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.LicenceScheduleService;
import uk.co.nstauthority.licensingmanagementservice.teams.Role;
import uk.co.nstauthority.licensingmanagementservice.teams.TeamQueryService;
import uk.co.nstauthority.licensingmanagementservice.util.StreamUtil;

@Service
public class LicenceScheduleDetailService {

  private final LicenceScheduleDetailRepository licenceScheduleDetailRepository;
  private final LicenceScheduleService licenceScheduleService;
  private final TeamQueryService teamQueryService;
  private final UserDetailService userDetailService;
  private final Clock clock;

  public LicenceScheduleDetailService(
      LicenceScheduleDetailRepository licenceScheduleDetailRepository,
      LicenceScheduleService licenceScheduleService,
      TeamQueryService teamQueryService,
      UserDetailService userDetailService,
      Clock clock
  ) {
    this.licenceScheduleDetailRepository = licenceScheduleDetailRepository;
    this.licenceScheduleService = licenceScheduleService;
    this.teamQueryService = teamQueryService;
    this.userDetailService = userDetailService;
    this.clock = clock;
  }

  public LicenceScheduleDetail getByIdOrThrow(UUID id) {
    return licenceScheduleDetailRepository.findById(id)
        .orElseThrow(() -> new LmsEntityNotFoundException(
            "licence schedule detail not found for id: %s".formatted(id.toString()))
        );
  }

  public LicenceScheduleDetail getScheduleDetailByLicenceAndStatusOrThrow(Licence licence, LicenceScheduleDetailStatus status) {
    return licenceScheduleDetailRepository.findByLicenceSchedule_LicenceAndStatus(licence, status)
        .orElseThrow(() -> new LmsEntityNotFoundException("licence schedule detail", licence.getId()));
  }

  public List<LicenceScheduleDetail> getAllScheduleDetailsByLicence(Licence licence) {
    return licenceScheduleDetailRepository.findAllByLicenceSchedule_Licence(licence);
  }

  public Optional<LicenceScheduleDetail> getScheduleDetailByLicenceAndStatus(
      Licence licence,
      LicenceScheduleDetailStatus status
  ) {
    return licenceScheduleDetailRepository.findByLicenceSchedule_LicenceAndStatus(licence, status);
  }

  public List<LicenceScheduleDetail> getAllDraftLicenceScheduleDetailsForUser(ServiceUserDetail serviceUserDetail) {
    var roleSet = Set.of(Role.SCHEDULE_ADMINISTRATOR, Role.WORK_PROGRAMME_ADMINISTRATOR);

    if (!teamQueryService.userHasAtLeastOneRoleIn(serviceUserDetail.wuaId(), roleSet)) {
      return List.of();
    }

    return licenceScheduleDetailRepository.findAllByStatus(LicenceScheduleDetailStatus.DRAFT);
  }

  @Transactional
  public LicenceScheduleDetail createNewLicenceScheduleEntitiesForLicence(Licence licence) {
    var licenceSchedule = licenceScheduleService.getOrCreateNewLicenceScheduleForLicence(licence);

    return createNewDraftLicenceScheduleDetail(licenceSchedule);
  }

  @Transactional
  LicenceScheduleDetail createNewDraftLicenceScheduleDetail(LicenceSchedule licenceSchedule) {
    var licenceScheduleDetail = new LicenceScheduleDetail();
    licenceScheduleDetail.setLicenceSchedule(licenceSchedule);
    licenceScheduleDetail.setStatus(LicenceScheduleDetailStatus.DRAFT);
    licenceScheduleDetail.setCreatedInstant(clock.instant());
    licenceScheduleDetail.setCreatedByWuaId(userDetailService.getUserDetail().wuaId());

    return licenceScheduleDetailRepository.save(licenceScheduleDetail);
  }

  @Transactional
  public void saveLicenceScheduleDetails(List<LicenceScheduleDetail> licenceScheduleDetails) {
    licenceScheduleDetailRepository.saveAll(licenceScheduleDetails);
  }

  public boolean nonDeletedScheduleExistsForLicence(Licence licence) {
    return licenceScheduleDetailRepository.existsByLicenceSchedule_LicenceAndStatusIn(
        licence,
        List.of(
            LicenceScheduleDetailStatus.ACTIVE,
            LicenceScheduleDetailStatus.DRAFT,
            LicenceScheduleDetailStatus.REPLACED
        )
    );
  }

  public List<LicenceScheduleDetail> searchByLicenceReferenceLicenceTypeAndStatus(
      String searchTerm,
      List<LicenceType> licenceTypes,
      LicenceScheduleDetailStatus status
  ) {
    return licenceScheduleDetailRepository.searchByLicenceReferenceLicenceTypesAndStatus(searchTerm, licenceTypes, status);
  }

  @Transactional
  public void applyAndReplaceActiveScheduleDetail(LicenceScheduleDetail licenceScheduleDetail) {
    var previousActiveDetail = licenceScheduleDetailRepository.findByLicenceSchedule_LicenceAndStatus(
        licenceScheduleDetail.getLicenceSchedule().getLicence(),
        LicenceScheduleDetailStatus.ACTIVE
    );

    previousActiveDetail.ifPresent(this::replaceScheduleDetail);

    licenceScheduleDetail.setStatus(LicenceScheduleDetailStatus.ACTIVE);
    licenceScheduleDetail.setAppliedInstant(Instant.now(clock));
    licenceScheduleDetail.setAppliedByWuaId(userDetailService.getUserDetail().wuaId());

    licenceScheduleDetailRepository.save(licenceScheduleDetail);
  }

  @Transactional
  public void replaceScheduleDetail(LicenceScheduleDetail licenceScheduleDetail) {
    licenceScheduleDetail.setStatus(LicenceScheduleDetailStatus.REPLACED);
    licenceScheduleDetailRepository.save(licenceScheduleDetail);
  }

  @Transactional
  public void deleteDraftScheduleDetail(LicenceScheduleDetail licenceScheduleDetail) {
    if (licenceScheduleDetail.getStatus() != LicenceScheduleDetailStatus.DRAFT) {
      throw new IllegalStateException(
          "LicenceScheduleDetail %s cannot be deleted as it is not a draft".formatted(licenceScheduleDetail.getId())
      );
    }

    licenceScheduleDetail.setStatus(LicenceScheduleDetailStatus.DELETED);
    licenceScheduleDetailRepository.save(licenceScheduleDetail);
  }

  public Map<String, String> getScheduleDetailHistoryOptions(Licence licence) {
    return licenceScheduleDetailRepository.findAllByLicenceSchedule_LicenceAndStatusIn(
            licence,
            List.of(LicenceScheduleDetailStatus.ACTIVE, LicenceScheduleDetailStatus.REPLACED)
        )
        .stream()
        .sorted(Comparator.comparing(LicenceScheduleDetail::getAppliedInstant).reversed())
        .collect(StreamUtil.toLinkedHashMap(
            licenceScheduleDetail -> licenceScheduleDetail.getId().toString(),
            licenceScheduleDetail -> "Applied date: %s"
                .formatted(DateFormatUtil.convertToDisplayTextWithTime(licenceScheduleDetail.getAppliedInstant())))
        );
  }
}
