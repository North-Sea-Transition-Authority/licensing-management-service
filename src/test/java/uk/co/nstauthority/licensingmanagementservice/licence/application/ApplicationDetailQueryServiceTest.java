package uk.co.nstauthority.licensingmanagementservice.licence.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.nstauthority.licensingmanagementservice.licence.application.version.ApplicationVersions;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailTestUtil;

@ExtendWith(MockitoExtension.class)
class ApplicationDetailQueryServiceTest {

  @Mock
  private ApplicationDetailRepository applicationDetailRepository;

  @InjectMocks
  private ApplicationDetailQueryService applicationDetailQueryService;

  @Test
  void getVersions_loadsVersionsOnceAndOnlyOffersSubmittedVersionsInViewableStatuses() {
    var previous = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withVersionNumber(1)
        .withStatus(ApplicationStatus.SUBMITTED)
        .withSubmittedDatetime(Instant.parse("2024-03-12T10:30:00Z"))
        .build();
    var current = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withVersionNumber(2)
        .withStatus(ApplicationStatus.SUBMITTED)
        .withSubmittedDatetime(Instant.parse("2024-03-15T10:30:00Z"))
        .build();
    var draft = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withVersionNumber(3)
        .withStatus(ApplicationStatus.DRAFT)
        .build();
    when(applicationDetailRepository.findAllByApplicationOrderByVersionNumberDesc(current.getApplication()))
        .thenReturn(List.of(draft, current, previous));

    var result = applicationDetailQueryService.getVersions(current, Set.of(ApplicationStatus.SUBMITTED));

    var expected = new ApplicationVersions(
        Map.of(),
        Optional.of(previous)
    );
    assertThat(result.previousDetail()).isEqualTo(expected.previousDetail());
    assertThat(result.options()).containsOnlyKeys(current.getId().toString(), previous.getId().toString());
    verify(applicationDetailRepository, times(1))
        .findAllByApplicationOrderByVersionNumberDesc(current.getApplication());
  }
}
