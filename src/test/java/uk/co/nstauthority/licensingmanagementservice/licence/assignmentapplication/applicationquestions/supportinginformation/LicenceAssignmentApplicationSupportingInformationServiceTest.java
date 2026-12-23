package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions.supportinginformation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.fivium.fileuploadlibrary.FileUploadLibraryUtils;
import uk.co.fivium.fileuploadlibrary.core.UploadedFile;
import uk.co.nstauthority.licensingmanagementservice.file.ApplicationFileService;
import uk.co.nstauthority.licensingmanagementservice.file.ApplicationFileTestUtil;
import uk.co.nstauthority.licensingmanagementservice.file.FileUploadTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationService;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.AddPositionChangeType;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryDataView;
import uk.co.nstauthority.licensingmanagementservice.summary.UploadedFileView;

@ExtendWith(MockitoExtension.class)
class LicenceAssignmentApplicationSupportingInformationServiceTest {

  private LicenceAssignmentApplicationDetail detail;

  private LicenceAssignmentApplicationSupportingInformationFileUsage fileUsages;

  @Mock
  private LicenceAssignmentApplicationService licenceAssignmentApplicationService;

  @Mock
  private ApplicationFileService applicationFileService;

  private LicenceAssignmentApplicationSupportingInformationService supportingInformationService;

  @BeforeEach
  void setUp() {
    detail = new LicenceAssignmentApplicationDetail(UUID.randomUUID());
    fileUsages = new LicenceAssignmentApplicationSupportingInformationFileUsage(
        detail.getId().toString(),
        "LICENCE-ASSIGNMENT-APPLICATION-SUPPORTING-DOCUMENT",
        "licence-assignment-application-supporting-document"
    );
    supportingInformationService = new LicenceAssignmentApplicationSupportingInformationService(
        licenceAssignmentApplicationService,
        new LicenceAssignmentApplicationSupportingInformationFormValidator(),
        applicationFileService
    );
  }

  @Test
  void getForm() {
    detail.setHasSupportingDocuments(true);
    detail.setAdditionalInformation("Some information");
    var uploadedFile = ApplicationFileTestUtil.createdUploadedFile(fileUsages);
    when(applicationFileService.getUploadedFiles(fileUsages)).thenReturn(List.of(uploadedFile));

    var form = supportingInformationService.getForm(detail);

    var expectedForm = new LicenceAssignmentApplicationSupportingInformationForm();
    expectedForm.setHasSupportingDocuments(true);
    expectedForm.setDocuments(List.of(FileUploadLibraryUtils.asForm(uploadedFile)));
    expectedForm.getAdditionalInformation().setInputValue("Some information");
    assertThat(form).usingRecursiveComparison().isEqualTo(expectedForm);
  }

  @Test
  void save_whenYes_thenAnswersAndDocumentsSaved() {
    var documents = List.of(FileUploadTestUtil.getUploadedFileFormWithDescription(
        FileUploadTestUtil.FILE_NAME_1,
        FileUploadTestUtil.FILE_DESCRIPTION_1
    ));
    var form = new LicenceAssignmentApplicationSupportingInformationForm();
    form.setHasSupportingDocuments(true);
    form.setDocuments(documents);
    form.getAdditionalInformation().setInputValue("Some information");

    supportingInformationService.save(detail, form);

    verify(licenceAssignmentApplicationService).setSupportingInformation(detail, true, "Some information");
    verify(applicationFileService).saveDocuments(fileUsages, documents);
    verifyNoMoreInteractions(applicationFileService);
  }

  @Test
  void save_whenNo_thenDocumentsDeletedAndBlankInformationSavedAsNull() {
    var form = new LicenceAssignmentApplicationSupportingInformationForm();
    form.setHasSupportingDocuments(false);
    form.getAdditionalInformation().setInputValue(" ");

    supportingInformationService.save(detail, form);

    verify(licenceAssignmentApplicationService).setSupportingInformation(detail, false, null);
    verify(applicationFileService).deleteFiles(fileUsages);
    verifyNoMoreInteractions(applicationFileService);
  }

  @Test
  void isComplete_whenAnswered_thenTrue() {
    detail.setHasSupportingDocuments(false);

    var isComplete = supportingInformationService.isComplete(detail);

    assertThat(isComplete).isTrue();
  }

  @Test
  void isComplete_whenYesButNoDocuments_thenFalse() {
    detail.setHasSupportingDocuments(true);
    when(applicationFileService.getUploadedFiles(fileUsages)).thenReturn(List.of());

    var isComplete = supportingInformationService.isComplete(detail);

    assertThat(isComplete).isFalse();
  }

  @Test
  void isComplete_whenNotAnswered_thenFalse() {
    var isComplete = supportingInformationService.isComplete(detail);

    assertThat(isComplete).isFalse();
  }

  @Test
  void getSummaryData_whenHasSupportingDocuments_thenFilesListedWithDownloadLinks() {
    detail.setHasSupportingDocuments(true);
    detail.setAdditionalInformation("Some information");
    var firstFile = ApplicationFileTestUtil.createdUploadedFile(fileUsages);
    var secondFile = ApplicationFileTestUtil.createdUploadedFile(fileUsages);
    when(applicationFileService.getUploadedFiles(fileUsages)).thenReturn(List.of(firstFile, secondFile));

    var result = supportingInformationService.getSummaryData(detail);

    assertThat(result).usingRecursiveComparison().isEqualTo(SummaryDataView.newBuilder()
        .addStringValue("Do you have any supporting documents to provide with this application?", "Yes")
        .addFileValue("Provide supporting documents", List.of(fileView(firstFile), fileView(secondFile)))
        .addStringValue(
            "Provide additional information you think relevant to this application and which NSTA should know",
            "Some information"
        )
        .build());
  }

  @ParameterizedTest
  @NullSource
  @ValueSource(booleans = false)
  void getSummaryData_whenNotHasSupportingDocuments_thenFilesRowOmitted(Boolean hasSupportingDocuments) {
    detail.setHasSupportingDocuments(hasSupportingDocuments);

    var result = supportingInformationService.getSummaryData(detail);

    assertThat(result).usingRecursiveComparison().isEqualTo(SummaryDataView.newBuilder()
        .addStringValue(
            "Do you have any supporting documents to provide with this application?",
            hasSupportingDocuments
        )
        .addStringValue(
            "Provide additional information you think relevant to this application and which NSTA should know",
            null
        )
        .build());
    verifyNoInteractions(applicationFileService);
  }

  @ParameterizedTest
  @EnumSource(
      value = AddPositionChangeType.class,
      names = {"SUBAREA_OPERATOR", "FIELD_OPERATOR", "STORAGE_OPERATOR", "EXPLORATION_OPERATOR"}
  )
  void hasOperatorChange_whenAnyLicenceHasOperatorChange_thenTrue(AddPositionChangeType operatorChangeType) {
    when(licenceAssignmentApplicationService.getChangeTypesForApplication(detail))
        .thenReturn(List.of(AddPositionChangeType.LICENSEE, operatorChangeType));

    var hasOperatorChange = supportingInformationService.hasOperatorChange(detail);

    assertThat(hasOperatorChange).isTrue();
  }

  @ParameterizedTest
  @EnumSource(
      value = AddPositionChangeType.class,
      names = {"SUBAREA_OPERATOR", "FIELD_OPERATOR", "STORAGE_OPERATOR", "EXPLORATION_OPERATOR"},
      mode = EnumSource.Mode.EXCLUDE
  )
  void hasOperatorChange_whenNoOperatorChange_thenFalse(AddPositionChangeType nonOperatorChangeType) {
    when(licenceAssignmentApplicationService.getChangeTypesForApplication(detail)).thenReturn(List.of(nonOperatorChangeType));

    var hasOperatorChange = supportingInformationService.hasOperatorChange(detail);

    assertThat(hasOperatorChange).isFalse();
  }

  private UploadedFileView fileView(UploadedFile uploadedFile) {
    return UploadedFileView.from(
        uploadedFile,
        ReverseRouter.route(on(LicenceAssignmentApplicationSupportingInformationController.class)
            .downloadFile(detail, uploadedFile.getId(), null))
    );
  }
}
