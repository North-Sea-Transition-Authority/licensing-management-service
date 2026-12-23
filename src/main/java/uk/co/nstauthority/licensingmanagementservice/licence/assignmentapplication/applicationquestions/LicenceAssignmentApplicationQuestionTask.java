package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.applicationquestions;

import uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.LicenceAssignmentApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryDataView;

public interface LicenceAssignmentApplicationQuestionTask {

  LicenceAssignmentApplicationQuestionCategory getCategory();

  boolean isComplete(LicenceAssignmentApplicationDetail detail);

  String getUrl(LicenceAssignmentApplicationDetail detail);

  SummaryDataView getSummaryData(LicenceAssignmentApplicationDetail detail);

}
