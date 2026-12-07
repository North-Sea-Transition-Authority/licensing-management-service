package uk.co.nstauthority.licensingmanagementservice.caseevent;

import jakarta.annotation.Nullable;
import jakarta.transaction.Transactional;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import uk.co.fivium.fileuploadlibrary.core.FileService;
import uk.co.fivium.fileuploadlibrary.core.UploadedFile;
import uk.co.nstauthority.licensingmanagementservice.audit.AuditRevisionUtil;
import uk.co.nstauthority.licensingmanagementservice.authentication.UserDetailService;
import uk.co.nstauthority.licensingmanagementservice.caseevent.payload.CaseEventDisplayContext;
import uk.co.nstauthority.licensingmanagementservice.caseevent.payload.CaseEventPayload;
import uk.co.nstauthority.licensingmanagementservice.caseevent.payload.DspAddendumCorrectedPayload;
import uk.co.nstauthority.licensingmanagementservice.caseevent.payload.DspAddendumUploadedPayload;
import uk.co.nstauthority.licensingmanagementservice.energyportal.user.EnergyPortalUserService;
import uk.co.nstauthority.licensingmanagementservice.energyportal.user.WebUserAccountId;
import uk.co.nstauthority.licensingmanagementservice.licence.application.Application;
import uk.co.nstauthority.licensingmanagementservice.summary.UploadedFileView;

@Service
public class CaseEventService {

  static final String CASE_EVENT_USER_PURPOSE = "Fetch user names for application case events";
  static final String SYSTEM_USER_DISPLAY_NAME = "System";

  private final CaseEventRepository caseEventRepository;
  private final DecisionHistoryRequestCache decisionHistoryRequestCache;
  private final UserDetailService userDetailService;
  private final EnergyPortalUserService energyPortalUserService;
  private final FileService fileService;
  private final Clock clock;

  public CaseEventService(
      CaseEventRepository caseEventRepository,
      DecisionHistoryRequestCache decisionHistoryRequestCache,
      UserDetailService userDetailService,
      EnergyPortalUserService energyPortalUserService,
      FileService fileService,
      Clock clock
  ) {
    this.caseEventRepository = caseEventRepository;
    this.decisionHistoryRequestCache = decisionHistoryRequestCache;
    this.userDetailService = userDetailService;
    this.energyPortalUserService = energyPortalUserService;
    this.fileService = fileService;
    this.clock = clock;
  }

  @Transactional
  public CaseEvent recordCaseEvent(
      CaseEventType eventType,
      Application application,
      @Nullable CaseEventPayload payload
  ) {
    var caseEvent = new CaseEvent(
        application.getId(),
        eventType,
        clock.instant(),
        getCurrentUser(),
        payload
    );
    return caseEventRepository.save(caseEvent);
  }

  public List<CaseEventView> getCaseEventViews(Application application) {
    return getCaseEventViews(application, fileId -> {
      throw new IllegalStateException("No download route for case event file " + fileId);
    });
  }

  public List<CaseEventView> getCaseEventViews(
      Application application,
      Function<UUID, String> downloadUrlByFileId
  ) {
    var caseEvents = findCaseEvents(application);

    if (caseEvents.isEmpty()) {
      return List.of();
    }

    // One call to the Energy Portal for every user, rather than one per event.
    var displayContext = new CaseEventDisplayContext(energyPortalUserService.getEnergyPortalUserMap(
        getUserWuaIds(caseEvents),
        CASE_EVENT_USER_PURPOSE
    ));

    var filesById = getFilesById(caseEvents);

    return caseEvents.stream()
        .map(caseEvent -> createViewFrom(caseEvent, displayContext, filesById, downloadUrlByFileId))
        .toList();
  }

  // Oldest first; a corrected addendum takes the place of the one it replaced.
  public List<List<UUID>> getAddendumFileIdGroups(Application application) {
    var groups = new ArrayList<List<UUID>>();
    for (var caseEvent : findCaseEvents(application).reversed()) {
      var payload = caseEvent.getPayload();
      if (payload instanceof DspAddendumUploadedPayload(var fileIds)) {
        groups.add(fileIds);
      } else if (payload instanceof DspAddendumCorrectedPayload(var replacedIds, var correctedIds)) {
        groups.replaceAll(group -> Collections.disjoint(group, replacedIds) ? group : correctedIds);
      }
    }
    return groups;
  }

  public boolean isFileOnApplicationEvent(UUID fileId, Application application) {
    return findCaseEvents(application).stream()
        .anyMatch(caseEvent -> getFileIdsByLabel(caseEvent.getPayload()).values().stream()
            .anyMatch(fileIds -> fileIds.contains(fileId)));
  }

  public DecisionHistory getDecisionHistory(Application application) {
    return decisionHistoryRequestCache.getByApplicationId(application.getId());
  }

  public DspChanges getDspChangesSince(Application application, Instant since) {
    var events = caseEventRepository.findByApplicationIdAndEventTypeInAndEventInstantAfter(
        application.getId(),
        CaseEventType.DSP_CHANGE_TYPES,
        since
    );

    return new DspChanges(
        countOfType(events, CaseEventType.DSP_CORRECTED),
        countOfType(events, CaseEventType.DSP_ADDENDUM_UPLOADED),
        countOfType(events, CaseEventType.DSP_ADDENDUM_CORRECTED)
    );
  }

  private static int countOfType(List<CaseEvent> events, CaseEventType eventType) {
    return (int) events.stream()
        .filter(event -> event.getEventType() == eventType)
        .count();
  }

  private List<CaseEvent> findCaseEvents(Application application) {
    return caseEventRepository.findByApplicationIdOrderByEventInstantDesc(application.getId());
  }

  private Map<UUID, UploadedFile> getFilesById(List<CaseEvent> caseEvents) {
    var fileIds = caseEvents.stream()
        .flatMap(caseEvent -> getFileIdsByLabel(caseEvent.getPayload()).values().stream())
        .flatMap(List::stream)
        .distinct()
        .toList();

    if (fileIds.isEmpty()) {
      return Map.of();
    }

    return fileService.findAll(fileIds).stream()
        .collect(Collectors.toMap(UploadedFile::getId, Function.identity()));
  }

  private static Map<String, List<UUID>> getFileIdsByLabel(@Nullable CaseEventPayload payload) {
    return payload == null ? new LinkedHashMap<>() : payload.fileIdsByLabel();
  }

  private List<WebUserAccountId> getUserWuaIds(List<CaseEvent> caseEvents) {
    return caseEvents.stream()
        .flatMap(caseEvent -> getWuaIdsOnEvent(caseEvent).stream())
        .filter(Objects::nonNull)
        .distinct()
        .map(WebUserAccountId::from)
        .toList();
  }

  private static List<Long> getWuaIdsOnEvent(CaseEvent caseEvent) {
    var wuaIds = new ArrayList<Long>();
    wuaIds.add(getDisplayUserWuaId(caseEvent));
    if (caseEvent.getPayload() != null) {
      wuaIds.addAll(caseEvent.getPayload().referencedWuaIds());
    }
    return wuaIds;
  }

  private CaseEventUser getCurrentUser() {
    var loggedInUser = userDetailService.findUserDetail();
    if (loggedInUser.isPresent()) {
      return CaseEventUser.from(loggedInUser.get());
    }

    var fallbackUser = AuditRevisionUtil.getFallbackAuditUser();
    if (fallbackUser != null) {
      return CaseEventUser.from(fallbackUser);
    }

    return CaseEventUser.system();
  }

  private CaseEventView createViewFrom(
      CaseEvent caseEvent,
      CaseEventDisplayContext displayContext,
      Map<UUID, UploadedFile> filesById,
      Function<UUID, String> downloadUrlByFileId
  ) {
    return new CaseEventView(
        caseEvent.getEventType(),
        getDetails(caseEvent.getPayload(), displayContext),
        getFiles(caseEvent.getPayload(), filesById, downloadUrlByFileId),
        getEventBy(caseEvent, displayContext),
        caseEvent.getEventInstant()
    );
  }

  private static String getEventBy(CaseEvent caseEvent, CaseEventDisplayContext displayContext) {
    if (caseEvent.isSystem()) {
      return SYSTEM_USER_DISPLAY_NAME;
    }

    return displayContext.userDisplayText(getDisplayUserWuaId(caseEvent));
  }

  private static Map<String, String> getDetails(
      @Nullable CaseEventPayload payload,
      CaseEventDisplayContext displayContext
  ) {
    return payload == null ? new LinkedHashMap<>() : payload.details(displayContext);
  }

  private static Map<String, List<UploadedFileView>> getFiles(
      @Nullable CaseEventPayload payload,
      Map<UUID, UploadedFile> filesById,
      Function<UUID, String> downloadUrlByFileId
  ) {
    var files = new LinkedHashMap<String, List<UploadedFileView>>();
    getFileIdsByLabel(payload).forEach((label, fileIds) -> {
      var fileViews = fileIds.stream()
          .map(filesById::get)
          .filter(Objects::nonNull)
          .map(file -> UploadedFileView.from(file, downloadUrlByFileId.apply(file.getId())))
          .toList();
      if (!fileViews.isEmpty()) {
        files.put(label, fileViews);
      }
    });
    return files;
  }

  private static Long getDisplayUserWuaId(CaseEvent caseEvent) {
    return caseEvent.getProxyWuaId() != null
        ? caseEvent.getProxyWuaId()
        : caseEvent.getUserWuaId();
  }
}
