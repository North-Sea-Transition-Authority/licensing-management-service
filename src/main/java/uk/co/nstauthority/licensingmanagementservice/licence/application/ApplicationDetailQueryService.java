package uk.co.nstauthority.licensingmanagementservice.licence.application;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import uk.co.nstauthority.licensingmanagementservice.licence.application.version.ApplicationVersionOptions;

@Service
public class ApplicationDetailQueryService {

  private final ApplicationDetailRepository applicationDetailRepository;

  ApplicationDetailQueryService(ApplicationDetailRepository applicationDetailRepository) {
    this.applicationDetailRepository = applicationDetailRepository;
  }

  public List<ApplicationDetail> getAllByApplicationNewestFirst(Application application) {
    return applicationDetailRepository.findAllByApplicationOrderByVersionNumberDesc(application);
  }

  public Map<String, String> getVersionOptions(
      ApplicationDetail currentDetail,
      Set<ApplicationStatus> viewableStatuses
  ) {
    return ApplicationVersionOptions.getOptions(
        getAllByApplicationNewestFirst(currentDetail.getApplication()),
        viewableStatuses
    );
  }
}
