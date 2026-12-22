package uk.co.nstauthority.licensingmanagementservice.licence.schedule;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import uk.co.nstauthority.licensingmanagementservice.licence.rules.LicenceTypeRulesResolver;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licencescheduledetail.LicenceScheduleDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licenceschedulephase.LicenceSchedulePhase;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licenceschedulephase.LicenceSchedulePhaseRequestCache;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licenceschedulephase.LicenceSchedulePhaseService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licencescheduleterm.LicenceScheduleTerm;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licencescheduleterm.LicenceScheduleTermRequestCache;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.licencescheduleterm.LicenceScheduleTermService;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.workprogrammeactivity.WorkProgrammeActivityService;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.amendjourney.WorkProgrammeActivityView;

@Service
public class LicenceScheduleStateService {

  private final LicenceScheduleTermService licenceScheduleTermService;
  private final LicenceSchedulePhaseService licenceSchedulePhaseService;
  private final LicenceTypeRulesResolver licenceTypeRulesResolver;
  private final WorkProgrammeActivityService workProgrammeActivityService;
  private final Clock clock;
  private final LicenceScheduleTermRequestCache licenceScheduleTermRequestCache;
  private final LicenceSchedulePhaseRequestCache licenceSchedulePhaseRequestCache;

  public LicenceScheduleStateService(
      LicenceScheduleTermService licenceScheduleTermService,
      LicenceSchedulePhaseService licenceSchedulePhaseService,
      LicenceTypeRulesResolver licenceTypeRulesResolver,
      WorkProgrammeActivityService workProgrammeActivityService,
      Clock clock,
      LicenceScheduleTermRequestCache licenceScheduleTermRequestCache,
      LicenceSchedulePhaseRequestCache licenceSchedulePhaseRequestCache
  ) {
    this.licenceScheduleTermService = licenceScheduleTermService;
    this.licenceSchedulePhaseService = licenceSchedulePhaseService;
    this.licenceTypeRulesResolver = licenceTypeRulesResolver;
    this.workProgrammeActivityService = workProgrammeActivityService;
    this.clock = clock;
    this.licenceScheduleTermRequestCache = licenceScheduleTermRequestCache;
    this.licenceSchedulePhaseRequestCache = licenceSchedulePhaseRequestCache;
  }

  public LicenceScheduleTerm getCurrentTerm(LicenceScheduleDetail licenceScheduleDetail) {
    var licenceScheduleTerms = licenceScheduleTermService.getTermsByLicenceScheduleDetail(
        licenceScheduleDetail);
    return getCurrentTerm(licenceScheduleTerms);
  }

  public LicenceScheduleTerm getCurrentTerm(List<LicenceScheduleTerm> licenceScheduleTerms) {
    return licenceScheduleTerms
        .stream()
        .filter(term -> isCurrentlyActive(term.getStartDate(), term.getEndDate()))
        .findFirst()
        .orElse(null);
  }

  public LicenceSchedulePhase getCurrentPhase(LicenceScheduleTerm licenceScheduleTerm) {
    var licenceSchedulePhases = licenceSchedulePhaseService.getPhasesByTerm(licenceScheduleTerm);
    return getCurrentPhase(licenceSchedulePhases);
  }

  public LicenceSchedulePhase getCurrentPhase(List<LicenceSchedulePhase> licenceSchedulePhases) {
    return licenceSchedulePhases
        .stream()
        .filter(phase -> isCurrentlyActive(phase.getStartDate(), phase.getEndDate()))
        .findFirst()
        .orElse(null);
  }

  public LicenceSchedulePhase getCurrentPhase(LicenceScheduleDetail licenceScheduleDetail) {
    var currentTerm = getCurrentTerm(licenceScheduleDetail);
    return currentTerm == null ? null : getCurrentPhase(currentTerm);
  }

  private boolean isCurrentlyActive(LocalDate startDate, LocalDate endDate) {
    LocalDate today = LocalDate.now(clock);

    if (startDate == null || endDate == null) {
      throw new IllegalArgumentException("Start date and end date cannot be null");
    }

    boolean hasStarted = startDate.isBefore(today) || startDate.isEqual(today);
    boolean hasNotEnded = endDate.isAfter(today);

    return hasStarted && hasNotEnded;
  }

  public Optional<LocalDate> getNextTermPhaseStartDate(LicenceScheduleDetail licenceScheduleDetail) {
    var possibleCurrentTerm = Optional.ofNullable(getCurrentTerm(licenceScheduleDetail));

    if (possibleCurrentTerm.isEmpty()) {
      return Optional.empty();
    }

    var currentTerm = possibleCurrentTerm.get();
    var licence = licenceScheduleDetail.getLicenceSchedule().getLicence();
    var licenceTypeHasPhases = licenceTypeRulesResolver.hasPhases(licence.getType());

    if (licenceTypeHasPhases) {
      var nextPhaseStartDate = getNextPhaseStartDateInTerm(currentTerm);
      if (nextPhaseStartDate.isPresent()) {
        return nextPhaseStartDate;
      }
    }

    var terms = licenceScheduleTermService.getTermsByLicenceScheduleDetail(licenceScheduleDetail);
    return getNextTerm(terms, currentTerm)
        .map(nextTerm -> resolveStartDateForTerm(nextTerm, licenceTypeHasPhases));
  }

  private Optional<LocalDate> getNextPhaseStartDateInTerm(LicenceScheduleTerm term) {
    var possibleCurrentPhase = Optional.ofNullable(getCurrentPhase(term));

    if (possibleCurrentPhase.isEmpty()) {
      return Optional.empty();
    }

    var currentPhase = possibleCurrentPhase.get();
    var phases = licenceSchedulePhaseService.getPhasesByTerm(term);
    return getNextPhase(phases, currentPhase).map(LicenceSchedulePhase::getStartDate);
  }

  private LocalDate resolveStartDateForTerm(LicenceScheduleTerm term, boolean licenceTypeHasPhases) {
    if (licenceTypeHasPhases) {
      var firstPhaseStartDate = licenceSchedulePhaseService.getPhasesByTerm(term)
          .stream()
          .min(Comparator.comparing(LicenceSchedulePhase::getStartDate))
          .map(LicenceSchedulePhase::getStartDate)
          .orElse(null);
      if (firstPhaseStartDate != null) {
        return firstPhaseStartDate;
      }
    }
    return term.getStartDate();
  }

  public Optional<LicenceScheduleTerm> getNextTerm(List<LicenceScheduleTerm> terms, LicenceScheduleTerm currentTerm) {
    return terms.stream()
        .filter(term -> term.getStartDate().isAfter(currentTerm.getStartDate()))
        .min(Comparator.comparing(LicenceScheduleTerm::getStartDate));
  }

  public Optional<LicenceSchedulePhase> getNextPhase(
      List<LicenceSchedulePhase> phases,
      LicenceSchedulePhase currentPhase
  ) {
    return phases.stream()
        .filter(phase -> phase.getStartDate().isAfter(currentPhase.getStartDate()))
        .min(Comparator.comparing(LicenceSchedulePhase::getStartDate));
  }

  public ScheduleState getScheduleState(LicenceScheduleDetail licenceScheduleDetail) {
    var terms = licenceScheduleTermRequestCache.getTermsByLicenceScheduleDetail(licenceScheduleDetail);
    var currentTerm = getCurrentTerm(terms);

    LicenceSchedulePhase currentPhase = null;
    LicenceScheduleTerm nextTerm = null;
    LicenceSchedulePhase nextPhase = null;

    if (currentTerm != null) {
      var currentTermPhases = licenceSchedulePhaseRequestCache.getPhasesByTerm(currentTerm);
      currentPhase = getCurrentPhase(currentTermPhases);

      nextPhase = getNextPhaseInSameTerm(currentTermPhases, currentPhase);

      if (nextPhase != null) {
        nextTerm = currentTerm;
      } else {
        nextTerm = getNextTerm(terms, currentTerm).orElse(null);
        nextPhase = getFirstPhaseOfTerm(nextTerm).orElse(null);
      }
    }

    return new ScheduleState(currentTerm, currentPhase, nextTerm, nextPhase);
  }

  private LicenceSchedulePhase getNextPhaseInSameTerm(
      List<LicenceSchedulePhase> currentTermPhases,
      LicenceSchedulePhase currentPhase
  ) {
    if (currentPhase == null) {
      return null;
    }
    return getNextPhase(currentTermPhases, currentPhase).orElse(null);
  }

  private Optional<LicenceSchedulePhase> getFirstPhaseOfTerm(LicenceScheduleTerm term) {
    if (term == null) {
      return Optional.empty();
    }
    return licenceSchedulePhaseRequestCache.getPhasesByTerm(term).stream()
        .sorted(Comparator.comparing(LicenceSchedulePhase::getStartDate))
        .toList()
        .stream()
        .findFirst();
  }

  public boolean hasCurrentWorkProgrammeActivities(LicenceScheduleDetail licenceScheduleDetail) {
    var scheduleState = getScheduleState(licenceScheduleDetail);

    if (scheduleState.currentPhase() != null) {
      return workProgrammeActivityService.hasActivitiesForPhase(scheduleState.currentPhase());
    }

    if (scheduleState.currentTerm() != null) {
      return workProgrammeActivityService.hasActivitiesForTerm(scheduleState.currentTerm());
    }

    return false;
  }

  public boolean hasNextTermOrPhase(LicenceScheduleDetail licenceScheduleDetail) {
    var scheduleState = getScheduleState(licenceScheduleDetail);
    return scheduleState.nextTerm() != null || scheduleState.nextPhase() != null;
  }

  public List<LicenceScheduleDetail> getDetailsWithNextTermOrPhase(List<LicenceScheduleDetail> licenceScheduleDetails) {
    var termsByDetailId = licenceScheduleTermService.getTermsByLicenceScheduleDetails(licenceScheduleDetails)
        .stream()
        .collect(Collectors.groupingBy(term -> term.getLicenceScheduleDetail().getId()));

    var currentTerms = licenceScheduleDetails.stream()
        .map(detail -> getCurrentTerm(termsByDetailId.getOrDefault(detail.getId(), List.of())))
        .filter(Objects::nonNull)
        .toList();

    var phasesByTermId = licenceSchedulePhaseService.getPhasesByTerms(currentTerms)
        .stream()
        .collect(Collectors.groupingBy(phase -> phase.getLicenceScheduleTerm().getId()));

    return licenceScheduleDetails.stream()
        .filter(detail -> hasNextTermOrPhase(termsByDetailId.getOrDefault(detail.getId(), List.of()), phasesByTermId))
        .toList();
  }

  private boolean hasNextTermOrPhase(
      List<LicenceScheduleTerm> terms,
      Map<UUID, List<LicenceSchedulePhase>> phasesByTermId
  ) {
    var currentTerm = getCurrentTerm(terms);

    if (currentTerm == null) {
      return false;
    }

    var currentTermPhases = phasesByTermId.getOrDefault(currentTerm.getId(), List.of());
    var nextPhase = getNextPhaseInSameTerm(currentTermPhases, getCurrentPhase(currentTermPhases));

    return nextPhase != null || getNextTerm(terms, currentTerm).isPresent();
  }

  public List<WorkProgrammeActivityView> getCurrentWorkProgrammeActivitiesViews(
      LicenceScheduleDetail licenceScheduleDetail
  ) {
    var scheduleState = getScheduleState(licenceScheduleDetail);

    if (scheduleState.currentPhase() != null) {
      return workProgrammeActivityService.getLicenceWorkProgramActivitiesViewsForGivenPhase(scheduleState.currentPhase());
    }

    if (scheduleState.currentTerm() != null) {
      return workProgrammeActivityService.getLicenceWorkProgramActivitiesViewsForGivenTerm(scheduleState.currentTerm());
    }

    return List.of();
  }

  public String formatTermPhaseDisplay(LicenceScheduleTerm term, LicenceSchedulePhase phase) {
    if (term == null) {
      return null;
    }
    if (phase != null) {
      return String.format("%s (%s)", phase.getPhaseType().getDisplayName(), term.getTermType().getDisplayName());
    }
    return term.getTermType().getDisplayName();
  }
}
