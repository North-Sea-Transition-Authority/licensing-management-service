package uk.co.nstauthority.licensingmanagementservice.caseevent;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.EntityManager;
import java.lang.reflect.RecordComponent;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Month;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;
import uk.co.nstauthority.licensingmanagementservice.caseevent.casenote.CaseNoteForm;
import uk.co.nstauthority.licensingmanagementservice.caseevent.casenote.CaseNoteService;
import uk.co.nstauthority.licensingmanagementservice.caseevent.payload.ApplicationWithdrawnPayload;
import uk.co.nstauthority.licensingmanagementservice.caseevent.payload.CaseAllocationPayload;
import uk.co.nstauthority.licensingmanagementservice.caseevent.payload.CaseEventPayload;
import uk.co.nstauthority.licensingmanagementservice.caseevent.payload.CaseNotePayload;
import uk.co.nstauthority.licensingmanagementservice.caseevent.payload.CaseUpdateRequestPayload;
import uk.co.nstauthority.licensingmanagementservice.caseevent.payload.CaseUpdateSubmittedPayload;
import uk.co.nstauthority.licensingmanagementservice.caseevent.payload.DspAddendumCorrectedPayload;
import uk.co.nstauthority.licensingmanagementservice.caseevent.payload.DspAddendumUploadedPayload;
import uk.co.nstauthority.licensingmanagementservice.caseevent.payload.DspCorrectedPayload;
import uk.co.nstauthority.licensingmanagementservice.caseevent.payload.DspUploadedPayload;
import uk.co.nstauthority.licensingmanagementservice.caseevent.payload.FurtherInformationRequestedPayload;
import uk.co.nstauthority.licensingmanagementservice.caseevent.payload.FurtherInformationSubmittedPayload;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.LicenceSchedule;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.LicenceScheduleTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplication;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationRepository;
import uk.co.nstauthority.licensingmanagementservice.util.IntegrationTest;

@IntegrationTest
class CaseEventIntegrationTest {

  private static final int LICENCE_ID = 9801;

  @Autowired
  private CaseEventRepository caseEventRepository;

  @Autowired
  private CaseNoteService caseNoteService;

  @Autowired
  private ScheduleWorkProgrammeApplicationRepository scheduleWorkProgrammeApplicationRepository;

  @Autowired
  private TransactionTemplate transactionTemplate;

  @Autowired
  private EntityManager em;

  @Test
  void addCaseNote_whenTransactionRollsBack_thenNoEventIsSaved() {
    var form = new CaseNoteForm();
    form.setNoteText("Chased the operator for the missing map");

    var applicationId = transactionTemplate.execute(status -> {
      var application = persistApplication(persistLicenceSchedule());
      caseNoteService.addCaseNote(application, form);
      status.setRollbackOnly();
      return application.getId();
    });

    assertThat(caseEventRepository.findByApplicationIdOrderByEventInstantDesc(applicationId)).isEmpty();
  }

  @Test
  void findByApplicationIdOrderByEventInstantDesc_returnsThisApplicationsEventsNewestFirst() {
    transactionTemplate.executeWithoutResult(status -> {
      var licenceSchedule = persistLicenceSchedule();
      var application = persistApplication(licenceSchedule);
      var otherApplication = persistApplication(licenceSchedule);
      var older = saveEvent(application.getId(), Instant.parse("2026-09-01T09:00:00Z"));
      var newer = saveEvent(application.getId(), Instant.parse("2026-09-02T09:00:00Z"));
      saveEvent(otherApplication.getId(), Instant.parse("2026-09-03T09:00:00Z"));
      em.flush();
      em.clear();

      assertThat(caseEventRepository.findByApplicationIdOrderByEventInstantDesc(application.getId()))
          .extracting(CaseEvent::getId)
          .containsExactly(newer.getId(), older.getId());

      status.setRollbackOnly();
    });
  }

  @ParameterizedTest
  @MethodSource("payloads")
  void payload_isSavedAsJsonAndReadBackAsTheSameType(CaseEventType eventType, CaseEventPayload payload) {
    transactionTemplate.executeWithoutResult(status -> {
      var application = persistApplication(persistLicenceSchedule());
      caseEventRepository.save(new CaseEvent(
          application.getId(),
          eventType,
          Instant.parse("2026-09-01T09:00:00Z"),
          CaseEventUser.system(),
          payload
      ));
      em.flush();
      em.clear();

      assertThat(caseEventRepository.findByApplicationIdOrderByEventInstantDesc(application.getId()))
          .extracting(CaseEvent::getPayload)
          .containsExactly(payload);

      status.setRollbackOnly();
    });
  }

  @ParameterizedTest
  @MethodSource("payloads")
  void payload_isSavedWithOnlyItsTypeAndRecordComponents(CaseEventType eventType, CaseEventPayload payload) {
    transactionTemplate.executeWithoutResult(status -> {
      var application = persistApplication(persistLicenceSchedule());
      caseEventRepository.save(new CaseEvent(
          application.getId(),
          eventType,
          Instant.parse("2026-09-01T09:00:00Z"),
          CaseEventUser.system(),
          payload
      ));
      em.flush();

      @SuppressWarnings("unchecked")
      List<String> storedKeys = em.createNativeQuery(
              "SELECT jsonb_object_keys(payload) FROM lms.case_events WHERE application_id = :applicationId")
          .setParameter("applicationId", application.getId())
          .getResultList();

      var expectedKeys = Stream.concat(
          Stream.of("type"),
          Arrays.stream(payload.getClass().getRecordComponents()).map(RecordComponent::getName)
      ).toList();
      assertThat(storedKeys).containsExactlyInAnyOrderElementsOf(expectedKeys);

      status.setRollbackOnly();
    });
  }

  @Test
  void payload_whenStoredRowIsMissingAField_thenStillLoads() {
    transactionTemplate.executeWithoutResult(status -> {
      var application = persistApplication(persistLicenceSchedule());
      caseEventRepository.save(new CaseEvent(
          application.getId(),
          CaseEventType.CASE_NOTE_ADDED,
          Instant.parse("2026-09-01T09:00:00Z"),
          CaseEventUser.system(),
          new CaseNotePayload(null, List.of())
      ));
      em.flush();
      em.clear();

      assertThat(caseEventRepository.findByApplicationIdOrderByEventInstantDesc(application.getId()))
          .extracting(CaseEvent::getPayload)
          .containsExactly(new CaseNotePayload(null, List.of()));

      status.setRollbackOnly();
    });
  }

  @Test
  void payload_whenStoredRowHasAnUnknownField_thenStillLoads() {
    transactionTemplate.executeWithoutResult(status -> {
      var application = persistApplication(persistLicenceSchedule());
      insertRawPayload(
          application.getId(),
          "{\"type\": \"case-note\", \"noteText\": \"Spoke to the operator\", \"removedField\": \"x\"}"
      );

      assertThat(caseEventRepository.findByApplicationIdOrderByEventInstantDesc(application.getId()))
          .extracting(CaseEvent::getPayload)
          .containsExactly(new CaseNotePayload("Spoke to the operator", List.of()));

      status.setRollbackOnly();
    });
  }

  private LicenceSchedule persistLicenceSchedule() {
    var licence = LicenceTestUtil.builder()
        .withId(LICENCE_ID)
        .withLicenceType(LicenceType.SEAWARD_PRODUCTION)
        .withLicenceReference("P " + LICENCE_ID)
        .build();
    em.persist(licence);

    var licenceSchedule = LicenceScheduleTestUtil.createLicenceSchedule(null, licence);
    em.persist(licenceSchedule);
    return licenceSchedule;
  }

  private ScheduleWorkProgrammeApplication persistApplication(LicenceSchedule licenceSchedule) {
    var application = new ScheduleWorkProgrammeApplication();
    application.setLicenceSchedule(licenceSchedule);
    return scheduleWorkProgrammeApplicationRepository.saveAndFlush(application);
  }

  private CaseEvent saveEvent(UUID applicationId, Instant eventInstant) {
    return caseEventRepository.save(new CaseEvent(
        applicationId,
        CaseEventType.CASE_NOTE_ADDED,
        eventInstant,
        CaseEventUser.system(),
        null
    ));
  }

  private static Stream<Arguments> payloads() {
    return Stream.of(
        Arguments.of(CaseEventType.CASE_NOTE_ADDED, new CaseNotePayload("Spoke to the operator", List.of(UUID.randomUUID()))),
        Arguments.of(CaseEventType.STEWARD_ALLOCATED, new CaseAllocationPayload(123L)),
        Arguments.of(CaseEventType.APPLICATION_UPDATE_REQUESTED, new CaseUpdateRequestPayload(LocalDate.of(2026, Month.DECEMBER, 1), "Further information is needed")),
        Arguments.of(CaseEventType.FURTHER_INFORMATION_REQUESTED, new FurtherInformationRequestedPayload(LocalDate.of(2026, Month.DECEMBER, 1), "More detail is needed")),
        Arguments.of(CaseEventType.FURTHER_INFORMATION_SUBMITTED, new FurtherInformationSubmittedPayload("Here is the detail", List.of(UUID.randomUUID()))),
        Arguments.of(CaseEventType.APPLICATION_WITHDRAWN, new ApplicationWithdrawnPayload("No longer needed")),
        Arguments.of(CaseEventType.APPLICATION_UPDATE_SUBMITTED, new CaseUpdateSubmittedPayload(2)),
        Arguments.of(CaseEventType.DSP_UPLOADED, new DspUploadedPayload(List.of(UUID.randomUUID(), UUID.randomUUID()))),
        Arguments.of(CaseEventType.DSP_CORRECTED, new DspCorrectedPayload(List.of(UUID.randomUUID()), List.of(UUID.randomUUID()))),
        Arguments.of(CaseEventType.DSP_ADDENDUM_UPLOADED, new DspAddendumUploadedPayload(List.of(UUID.randomUUID()))),
        Arguments.of(CaseEventType.DSP_ADDENDUM_CORRECTED, new DspAddendumCorrectedPayload(List.of(UUID.randomUUID()), List.of(UUID.randomUUID())))
    );
  }

  private void insertRawPayload(UUID applicationId, String json) {
    em.createNativeQuery(
            "INSERT INTO lms.case_events (id, application_id, event_type, event_instant, is_system, payload) "
                + "VALUES (:id, :applicationId, 'CASE_NOTE_ADDED', now(), TRUE, CAST(:payload AS jsonb))")
        .setParameter("id", UUID.randomUUID())
        .setParameter("applicationId", applicationId)
        .setParameter("payload", json)
        .executeUpdate();
    em.clear();
  }
}
