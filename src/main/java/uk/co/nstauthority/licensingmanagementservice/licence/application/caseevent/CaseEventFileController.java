package uk.co.nstauthority.licensingmanagementservice.licence.application.caseevent;

import java.util.UUID;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.IsMemberOfRegulatorTeam;
import uk.co.nstauthority.licensingmanagementservice.authorisation.rules.application.InvokingUserCanAccessApplication;
import uk.co.nstauthority.licensingmanagementservice.caseevent.CaseEventService;
import uk.co.nstauthority.licensingmanagementservice.file.FileControllerHelperService;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationType;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationTypeHandlerRegistry;

@Controller
@RequestMapping("/application/{applicationType}/{applicationDetailId}/case-event-files")
@IsMemberOfRegulatorTeam
@InvokingUserCanAccessApplication(viewOnly = true)
public class CaseEventFileController {

  private final ApplicationTypeHandlerRegistry applicationTypeHandlerRegistry;
  private final CaseEventService caseEventService;
  private final FileControllerHelperService fileControllerHelperService;

  public CaseEventFileController(
      ApplicationTypeHandlerRegistry applicationTypeHandlerRegistry,
      CaseEventService caseEventService,
      FileControllerHelperService fileControllerHelperService
  ) {
    this.applicationTypeHandlerRegistry = applicationTypeHandlerRegistry;
    this.caseEventService = caseEventService;
    this.fileControllerHelperService = fileControllerHelperService;
  }

  @GetMapping("/{fileId}")
  public ResponseEntity<InputStreamResource> download(
      ApplicationType applicationType,
      @PathVariable UUID applicationDetailId,
      @PathVariable UUID fileId
  ) {
    var application = applicationTypeHandlerRegistry.getHandler(applicationType)
        .getDetail(applicationDetailId)
        .getApplication();

    return fileControllerHelperService.downloadIf(
        fileId,
        file -> caseEventService.isFileOnApplicationEvent(file.getId(), application)
    );
  }
}
