package uk.co.nstauthority.licensingmanagementservice.licence.application.version;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import uk.co.nstauthority.licensingmanagementservice.formatting.DateFormatUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationStatus;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailTestUtil;

@ExtendWith(MockitoExtension.class)
class ApplicationVersionOptionsTest {

  private static final Set<ApplicationStatus> VIEWABLE = Set.of(ApplicationStatus.SUBMITTED);

  @Test
  void getOptions_listsOnlyViewableSubmittedVersionsNewestFirst() {
    var draft = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withVersionNumber(3)
        .withStatus(ApplicationStatus.DRAFT)
        .build();
    var submitted = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withVersionNumber(2)
        .withStatus(ApplicationStatus.SUBMITTED)
        .withSubmittedDatetime(Instant.parse("2024-03-15T10:30:00Z"))
        .build();
    var deleted = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withVersionNumber(1)
        .withStatus(ApplicationStatus.DELETED)
        .withSubmittedDatetime(Instant.parse("2024-02-15T10:30:00Z"))
        .build();

    var result = ApplicationVersionOptions.getOptions(List.of(deleted, submitted, draft), VIEWABLE);

    var expected = new LinkedHashMap<String, String>();
    expected.put(submitted.getId().toString(),
        "(2) " + DateFormatUtil.convertToDisplayTextWithTime(submitted.getSubmittedDatetime()));
    assertThat(result).isEqualTo(expected);
  }

  @Test
  void getPreviousDetail_whenVersionsHaveGapsAndUnviewableVersions_thenReturnsHighestViewableLowerVersion() {
    var viewableOld = submittedDetail(1, ApplicationStatus.SUBMITTED);
    var viewablePrevious = submittedDetail(3, ApplicationStatus.SUBMITTED);
    var deleted = submittedDetail(4, ApplicationStatus.DELETED);
    var current = submittedDetail(5, ApplicationStatus.SUBMITTED);
    var draft = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withVersionNumber(6)
        .withStatus(ApplicationStatus.DRAFT)
        .build();

    var result = ApplicationVersionOptions.getPreviousDetail(
        List.of(draft, current, deleted, viewablePrevious, viewableOld), current, VIEWABLE);

    assertThat(result).contains(viewablePrevious);
  }

  @Test
  void getPreviousDetail_whenFirstVersion_thenReturnsEmpty() {
    var first = submittedDetail(1, ApplicationStatus.SUBMITTED);
    var later = submittedDetail(2, ApplicationStatus.SUBMITTED);

    var result = ApplicationVersionOptions.getPreviousDetail(List.of(later, first), first, VIEWABLE);

    assertThat(result).isEmpty();
  }

  @Test
  void getForm_whenCompareWithPrevious_thenCompareWithPreviousIsSet() {
    var detail = submittedDetail(2, ApplicationStatus.SUBMITTED);

    var result = ApplicationVersionOptions.getForm(detail, true);

    var expected = new ApplicationVersionForm();
    expected.setApplicationDetailId(detail.getId().toString());
    expected.setCompareWithPrevious(true);
    assertThat(result).usingRecursiveComparison().isEqualTo(expected);
  }

  @Test
  void resolveSelectedDetailId_whenFormIsBlank_thenReturnsCurrentDetail() {
    var currentId = UUID.randomUUID();

    var result = ApplicationVersionOptions.resolveSelectedDetailId(
        new ApplicationVersionForm(), currentId, Map.of(currentId.toString(), "Version 1"));

    assertThat(result).isEqualTo(currentId);
  }

  @Test
  void resolveSelectedDetailId_whenVersionNotOffered_thenThrowsBadRequest() {
    var currentId = UUID.randomUUID();
    var form = new ApplicationVersionForm();
    form.setApplicationDetailId(UUID.randomUUID().toString());

    assertThatThrownBy(() -> ApplicationVersionOptions.resolveSelectedDetailId(
        form, currentId, Map.of(currentId.toString(), "Version 1")))
        .isInstanceOfSatisfying(ResponseStatusException.class,
            e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
  }

  private static ApplicationDetail submittedDetail(int versionNumber, ApplicationStatus status) {
    return ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withVersionNumber(versionNumber)
        .withStatus(status)
        .withSubmittedDatetime(Instant.parse("2024-03-15T10:30:00Z"))
        .build();
  }
}
