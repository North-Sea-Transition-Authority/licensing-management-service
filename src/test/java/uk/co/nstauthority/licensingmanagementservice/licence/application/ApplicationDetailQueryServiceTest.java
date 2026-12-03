package uk.co.nstauthority.licensingmanagementservice.licence.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetailTestUtil;

@ExtendWith(MockitoExtension.class)
class ApplicationDetailQueryServiceTest {

  @Mock
  private ApplicationDetailRepository applicationDetailRepository;

  @InjectMocks
  private ApplicationDetailQueryService applicationDetailQueryService;

  @Test
  void getVersionOptions_onlyOffersSubmittedVersionsInViewableStatuses() {
    var submitted = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withVersionNumber(2)
        .withStatus(ApplicationStatus.SUBMITTED)
        .withSubmittedDatetime(Instant.parse("2024-03-12T10:30:00Z"))
        .build();
    var draft = ScheduleWorkProgrammeApplicationDetailTestUtil.builder()
        .withId(UUID.randomUUID())
        .withVersionNumber(3)
        .withStatus(ApplicationStatus.DRAFT)
        .build();

    when(applicationDetailRepository.findAllByApplicationOrderByVersionNumberDesc(submitted.getApplication()))
        .thenReturn(List.of(submitted, draft));

    var result = applicationDetailQueryService.getVersionOptions(submitted, Set.of(ApplicationStatus.SUBMITTED));

    assertThat(result).containsOnlyKeys(submitted.getId().toString());
  }
}
