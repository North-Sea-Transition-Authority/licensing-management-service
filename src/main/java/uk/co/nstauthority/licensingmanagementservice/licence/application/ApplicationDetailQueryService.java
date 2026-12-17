package uk.co.nstauthority.licensingmanagementservice.licence.application;

import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import uk.co.nstauthority.licensingmanagementservice.licence.application.version.ApplicationVersionOptions;
import uk.co.nstauthority.licensingmanagementservice.licence.application.version.ApplicationVersions;

@Service
public class ApplicationDetailQueryService {

  private final ApplicationDetailRepository applicationDetailRepository;

  ApplicationDetailQueryService(ApplicationDetailRepository applicationDetailRepository) {
    this.applicationDetailRepository = applicationDetailRepository;
  }

  public List<ApplicationDetail> getAllByApplicationNewestFirst(Application application) {
    return applicationDetailRepository.findAllByApplicationOrderByVersionNumberDesc(application);
  }

  /**
   * Loads the application's versions once and derives both the dropdown options and the previous version from them.
   */
  public ApplicationVersions getVersions(
      ApplicationDetail currentDetail,
      Set<ApplicationStatus> viewableStatuses
  ) {
    var allDetails = getAllByApplicationNewestFirst(currentDetail.getApplication());
    return new ApplicationVersions(
        ApplicationVersionOptions.getOptions(allDetails, viewableStatuses),
        ApplicationVersionOptions.getPreviousDetail(allDetails, currentDetail, viewableStatuses)
    );
  }
}
