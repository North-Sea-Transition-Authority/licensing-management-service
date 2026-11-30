package uk.co.nstauthority.licensingmanagementservice.licence.assignmentapplication.startjourney;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.correction.position.change.AddPositionChangeType;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.tasklist.TaskListItem;
import uk.co.nstauthority.licensingmanagementservice.tasklist.TaskListLabel;
import uk.co.nstauthority.licensingmanagementservice.tasklist.TaskListSection;

@ExtendWith(MockitoExtension.class)
class LicenceAssignmentApplicationTaskListServiceTest {

  private static final LicenceType LICENCE_TYPE = LicenceType.SEAWARD_PRODUCTION;

  private final ServiceUserDetail user = ServiceUserDetailTestUtil.newBuilder().build();

  private final Licence firstLicence = LicenceTestUtil.builder()
      .withId(1)
      .withLicenceType(LICENCE_TYPE)
      .withLicenceReference("P1")
      .build();

  private final Licence secondLicence = LicenceTestUtil.builder()
      .withId(2)
      .withLicenceType(LICENCE_TYPE)
      .withLicenceReference("P2")
      .build();

  @Mock
  private LicenceAssignmentApplicationStartJourneyService licenceAssignmentApplicationStartJourneyService;

  @InjectMocks
  private LicenceAssignmentApplicationTaskListService licenceAssignmentApplicationTaskListService;

  @Test
  void getSections() {
    var licenceIds = List.of(1, 2);
    when(licenceAssignmentApplicationStartJourneyService.getLicencesOfType(licenceIds, LICENCE_TYPE))
        .thenReturn(List.of(firstLicence, secondLicence));
    var declaredChanges = List.of(
        new DeclaredChange(1, AddPositionChangeType.LICENSEE),
        new DeclaredChange(1, AddPositionChangeType.ADMINISTRATOR)
    );

    var result = licenceAssignmentApplicationTaskListService.getSections(
        LICENCE_TYPE,
        licenceIds,
        declaredChanges,
        user
    );

    var changes = List.of("1:ADMINISTRATOR", "1:LICENSEE");
    assertThat(result).containsExactly(
        new TaskListSection("Tailor your application", 10, List.of(
            new TaskListItem(
                "Licences on this application",
                TaskListLabel.COMPLETE,
                ReverseRouter.route(on(LicenceAssignmentApplicationLicencesController.class).render(LICENCE_TYPE))
            ),
            new TaskListItem(
                "Changes to P1",
                TaskListLabel.COMPLETE,
                changesUrl(firstLicence, licenceIds, changes)
            ),
            new TaskListItem(
                "Changes to P2",
                TaskListLabel.NOT_COMPLETE,
                changesUrl(secondLicence, licenceIds, changes)
            )
        )),
        new TaskListSection("P1", 20, List.of(
            notAvailableItem("Licence administrator", licenceIds, changes),
            notAvailableItem("Licensee", licenceIds, changes)
        )),
        new TaskListSection("P2", 20, List.of(
            new TaskListItem(
                "Select the changes you are making to this licence first",
                TaskListLabel.CANNOT_START_YET,
                null
            )
        )),
        new TaskListSection("Application questions", 30, List.of(
            notAvailableItem("Application questions", licenceIds, changes),
            notAvailableItem("Supporting information", licenceIds, changes)
        )),
        new TaskListSection("Submit", 40, List.of(
            notAvailableItem("Review and submit", licenceIds, changes)
        ))
    );
  }

  @Test
  void getSections_whenChangesNotValidForApplication_thenIgnored() {
    var licenceIds = List.of(1);
    when(licenceAssignmentApplicationStartJourneyService.getLicencesOfType(licenceIds, LICENCE_TYPE))
        .thenReturn(List.of(firstLicence));
    var declaredChanges = List.of(
        new DeclaredChange(1, AddPositionChangeType.LICENSEE),
        new DeclaredChange(1, AddPositionChangeType.LICENSEE),
        new DeclaredChange(1, AddPositionChangeType.STORAGE_OPERATOR),
        new DeclaredChange(3, AddPositionChangeType.ADMINISTRATOR)
    );

    var result = licenceAssignmentApplicationTaskListService.getSections(
        LICENCE_TYPE,
        licenceIds,
        declaredChanges,
        user
    );

    var changes = List.of("1:LICENSEE");
    assertThat(result).containsExactly(
        new TaskListSection("Tailor your application", 10, List.of(
            new TaskListItem(
                "Licences on this application",
                TaskListLabel.COMPLETE,
                ReverseRouter.route(on(LicenceAssignmentApplicationLicencesController.class).render(LICENCE_TYPE))
            ),
            new TaskListItem(
                "Changes to P1",
                TaskListLabel.COMPLETE,
                changesUrl(firstLicence, licenceIds, changes)
            )
        )),
        new TaskListSection("P1", 20, List.of(
            notAvailableItem("Licensee", licenceIds, changes)
        )),
        new TaskListSection("Application questions", 30, List.of(
            notAvailableItem("Application questions", licenceIds, changes),
            notAvailableItem("Supporting information", licenceIds, changes)
        )),
        new TaskListSection("Submit", 40, List.of(
            notAvailableItem("Review and submit", licenceIds, changes)
        ))
    );
  }

  @Test
  void getSections_whenNoLicences_thenLicencesNotComplete() {
    when(licenceAssignmentApplicationStartJourneyService.getLicencesOfType(List.of(), LICENCE_TYPE))
        .thenReturn(List.of());

    var result = licenceAssignmentApplicationTaskListService.getSections(LICENCE_TYPE, List.of(), List.of(), user);

    assertThat(result.getFirst()).isEqualTo(
        new TaskListSection("Tailor your application", 10, List.of(
            new TaskListItem(
                "Licences on this application",
                TaskListLabel.NOT_COMPLETE,
                ReverseRouter.route(on(LicenceAssignmentApplicationLicencesController.class).render(LICENCE_TYPE))
            )
        ))
    );
  }

  private String changesUrl(Licence licence, List<Integer> licenceIds, List<String> changes) {
    return ReverseRouter.route(on(LicenceAssignmentApplicationChangesController.class)
        .renderSelectChanges(LICENCE_TYPE, licence, licenceIds, changes));
  }

  private TaskListItem notAvailableItem(String text, List<Integer> licenceIds, List<String> changes) {
    return new TaskListItem(
        text,
        TaskListLabel.NOT_COMPLETE,
        ReverseRouter.route(on(LicenceAssignmentApplicationTaskListController.class)
            .renderNotAvailable(LICENCE_TYPE, text, licenceIds, changes))
    );
  }
}
