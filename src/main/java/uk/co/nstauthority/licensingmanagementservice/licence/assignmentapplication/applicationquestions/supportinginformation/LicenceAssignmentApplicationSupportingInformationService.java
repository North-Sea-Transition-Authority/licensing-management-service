package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.supportinginformation;

import java.util.EnumSet;
import java.util.Set;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.BeanPropertyBindingResult;
import uk.co.fivium.fileuploadlibrary.FileUploadLibraryUtils;
import uk.co.nstauthority.licensingmanagementservice.file.ApplicationFileService;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.AddPositionChangeType;

@Service
public class LicenceAssignmentApplicationSupportingInformationService {

  private static final Set<AddPositionChangeType> OPERATOR_CHANGE_TYPES = EnumSet.of(
      AddPositionChangeType.SUBAREA_OPERATOR,
      AddPositionChangeType.FIELD_OPERATOR,
      AddPositionChangeType.STORAGE_OPERATOR,
      AddPositionChangeType.EXPLORATION_OPERATOR
  );

  private final LicenceAssignmentApplicationService licenceAssignmentApplicationService;
  private final LicenceAssignmentApplicationSupportingInformationFormValidator formValidator;
  private final ApplicationFileService applicationFileService;

  LicenceAssignmentApplicationSupportingInformationService(
      LicenceAssignmentApplicationService licenceAssignmentApplicationService,
      LicenceAssignmentApplicationSupportingInformationFormValidator formValidator,
      ApplicationFileService applicationFileService
  ) {
    this.licenceAssignmentApplicationService = licenceAssignmentApplicationService;
    this.formValidator = formValidator;
    this.applicationFileService = applicationFileService;
  }

  LicenceAssignmentApplicationSupportingInformationForm getForm(LicenceAssignmentApplicationDetail detail) {
    var uploadedDocuments = applicationFileService.getUploadedFiles(
            LicenceAssignmentApplicationSupportingInformationFileUsage.fromApplication(detail)
        )
        .stream()
        .map(FileUploadLibraryUtils::asForm)
        .toList();

    var form = new LicenceAssignmentApplicationSupportingInformationForm();
    form.setHasSupportingDocuments(detail.getHasSupportingDocuments());
    form.setDocuments(uploadedDocuments);
    form.getAdditionalInformation().setInputValue(detail.getAdditionalInformation());
    return form;
  }

  @Transactional
  void save(LicenceAssignmentApplicationDetail detail, LicenceAssignmentApplicationSupportingInformationForm form) {
    licenceAssignmentApplicationService.setSupportingInformation(
        detail,
        form.getHasSupportingDocuments(),
        StringUtils.defaultIfBlank(form.getAdditionalInformation().getInputValue(), null)
    );

    var fileUsages = LicenceAssignmentApplicationSupportingInformationFileUsage.fromApplication(detail);
    if (BooleanUtils.isTrue(form.getHasSupportingDocuments())) {
      applicationFileService.saveDocuments(fileUsages, form.getDocuments());
    } else {
      applicationFileService.deleteFiles(fileUsages);
    }
  }

  public boolean isComplete(LicenceAssignmentApplicationDetail detail) {
    var form = getForm(detail);
    return formValidator.isValid(form, new BeanPropertyBindingResult(form, "form"));
  }

  boolean hasOperatorChange(LicenceAssignmentApplicationDetail detail) {
    return licenceAssignmentApplicationService.getChangeTypes(detail).stream()
        .anyMatch(OPERATOR_CHANGE_TYPES::contains);
  }

}
