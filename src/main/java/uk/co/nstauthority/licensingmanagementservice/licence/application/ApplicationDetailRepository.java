package uk.co.nstauthority.licensingmanagementservice.licence.application;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import uk.co.nstauthority.licensingmanagementservice.duplication.NotDuplicationSource;

@Repository
public interface ApplicationDetailRepository extends JpaRepository<ApplicationDetail, UUID>, NotDuplicationSource {

  List<ApplicationDetail> findAllByApplicationOrderByVersionNumberDesc(Application application);
}
