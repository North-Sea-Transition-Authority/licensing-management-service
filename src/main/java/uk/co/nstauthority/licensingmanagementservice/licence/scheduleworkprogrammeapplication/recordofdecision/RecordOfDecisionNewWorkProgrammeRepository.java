package uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.recordofdecision;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import uk.co.nstauthority.licensingmanagementservice.duplication.NotDuplicationSource;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.ScheduleWorkProgrammeApplicationDetail;

@Repository
public interface RecordOfDecisionNewWorkProgrammeRepository
    extends JpaRepository<RecordOfDecisionNewWorkProgramme, UUID>, NotDuplicationSource {

  @EntityGraph(attributePaths = {"licenceScheduleTerm", "licenceSchedulePhase"})
  List<RecordOfDecisionNewWorkProgramme> findAllByScheduleWorkProgrammeApplicationDetail(
      ScheduleWorkProgrammeApplicationDetail scheduleWorkProgrammeApplicationDetail);

  Optional<RecordOfDecisionNewWorkProgramme> findByIdAndScheduleWorkProgrammeApplicationDetail(
      UUID id,
      ScheduleWorkProgrammeApplicationDetail scheduleWorkProgrammeApplicationDetail);

  boolean existsByScheduleWorkProgrammeApplicationDetail(
      ScheduleWorkProgrammeApplicationDetail scheduleWorkProgrammeApplicationDetail);
}
