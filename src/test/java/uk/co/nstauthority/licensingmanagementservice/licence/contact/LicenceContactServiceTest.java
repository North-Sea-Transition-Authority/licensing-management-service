package uk.co.nstauthority.licensingmanagementservice.licence.contact;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetail;
import uk.co.nstauthority.licensingmanagementservice.authentication.ServiceUserDetailTestUtil;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisationgroup.OrganisationGroupDto;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisationgroup.OrganisationGroupQueryService;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisations.OrganisationUnitJson;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisations.OrganisationUnitQueryService;
import uk.co.nstauthority.licensingmanagementservice.exception.LmsEntityNotFoundException;
import uk.co.nstauthority.licensingmanagementservice.fds.table.SortableTableRow;
import uk.co.nstauthority.licensingmanagementservice.fds.table.SortableTableValue;
import uk.co.nstauthority.licensingmanagementservice.fds.table.SortableTableView;
import uk.co.nstauthority.licensingmanagementservice.fds.tag.Tag;
import uk.co.nstauthority.licensingmanagementservice.fds.tag.TagColour;
import uk.co.nstauthority.licensingmanagementservice.licence.Licence;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceStatusType;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTestUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.application.ApplicationDetail;
import uk.co.nstauthority.licensingmanagementservice.licence.licenceresponsibleorganisation.LicenceOrganisationService;
import uk.co.nstauthority.licensingmanagementservice.licence.licenceresponsibleorganisation.LicenceResponsibleOrganisation;
import uk.co.nstauthority.licensingmanagementservice.licence.licenceresponsibleorganisation.LicenceResponsibleOrganisationService;
import uk.co.nstauthority.licensingmanagementservice.licence.status.LicenceStatusService;
import uk.co.nstauthority.licensingmanagementservice.teams.RegulatorRoleService;

@ExtendWith(MockitoExtension.class)
class LicenceContactServiceTest {

  private static final Integer LICENCE_ID = 1;
  private static final Integer ORG_ID = 10;
  private static final Licence LICENCE = LicenceTestUtil.builder()
      .withId(LICENCE_ID)
      .withLicenceReference("P 123")
      .build();
  public static final String SHELL_U_K_LIMITED = "Shell U.K. Limited";
  private static final OrganisationUnitJson ORG_UNIT = new OrganisationUnitJson(ORG_ID, SHELL_U_K_LIMITED);

  private final ServiceUserDetail user = ServiceUserDetailTestUtil.newBuilder().build();
  private final ServiceUserDetail nstaContactsManager = ServiceUserDetailTestUtil.newBuilder().withWuaId(400L).build();

  @Mock
  private LicenceContactRepository licenceContactRepository;

  @Mock
  private LicenceResponsibleOrganisationService licenceResponsibleOrganisationService;

  @Mock
  private LicenceOrganisationService licenceOrganisationService;

  @Mock
  private OrganisationUnitQueryService organisationUnitQueryService;

  @Mock
  private OrganisationGroupQueryService organisationGroupQueryService;

  @Mock
  private LicenceContactEmailService licenceContactEmailService;

  @Mock
  private RegulatorRoleService regulatorRoleService;

  @Mock
  private LicenceStatusService licenceStatusService;

  @InjectMocks
  private LicenceContactService licenceContactService;

  @Captor
  private ArgumentCaptor<LicenceContact> contactCaptor;

  @Test
  void getContactEmailForLicensee_whenContactExists_returnsContactEmail() {
    var contact = new LicenceContact();
    contact.setContactEmail("contact@example.com");
    when(licenceContactRepository.findByLicensee_LicenceAndLicensee_ResponsibleOrganisationId(LICENCE, ORG_ID))
        .thenReturn(Optional.of(contact));

    assertThat(licenceContactService.getContactEmailForLicensee(LICENCE, ORG_ID)).contains("contact@example.com");
  }

  @Test
  void getContactEmailForLicensee_whenNoContactExists_returnsEmpty() {
    when(licenceContactRepository.findByLicensee_LicenceAndLicensee_ResponsibleOrganisationId(LICENCE, ORG_ID))
        .thenReturn(Optional.empty());

    assertThat(licenceContactService.getContactEmailForLicensee(LICENCE, ORG_ID)).isEmpty();
  }

  @Test
  void getContactEmailForLicensee_whenContactHasNoEmail_returnsEmpty() {
    when(licenceContactRepository.findByLicensee_LicenceAndLicensee_ResponsibleOrganisationId(LICENCE, ORG_ID))
        .thenReturn(Optional.of(new LicenceContact()));

    assertThat(licenceContactService.getContactEmailForLicensee(LICENCE, ORG_ID)).isEmpty();
  }

  @Test
  void hasContactForLicensee_whenContactExistsForThatLicence_returnsTrue() {
    var licensee = licensee();
    when(licenceContactRepository.findAllByLicensee_ResponsibleOrganisationIdIn(Set.of(ORG_ID)))
        .thenReturn(List.of(contact(licensee, "licensing@example.com")));

    assertThat(licenceContactService.hasContactForLicensee(applicationDetail(LICENCE, ORG_ID))).isTrue();
  }

  @Test
  void hasContactForLicensee_whenLicenseeHasNoContactAtAll_returnsFalse() {
    when(licenceContactRepository.findAllByLicensee_ResponsibleOrganisationIdIn(Set.of(ORG_ID)))
        .thenReturn(List.of());

    assertThat(licenceContactService.hasContactForLicensee(applicationDetail(LICENCE, ORG_ID))).isFalse();
  }

  @Test
  void hasContactForLicensee_whenContactIsOnlyOnAnotherLicence_returnsFalse() {
    var licenseeOnOtherLicence = licenseeOnLicence(otherLicence());
    when(licenceContactRepository.findAllByLicensee_ResponsibleOrganisationIdIn(Set.of(ORG_ID)))
        .thenReturn(List.of(contact(licenseeOnOtherLicence, "licensing@example.com")));

    assertThat(licenceContactService.hasContactForLicensee(applicationDetail(LICENCE, ORG_ID))).isFalse();
  }

  @Test
  void hasContactForLicensee_whenNoResponsibleOrganisation_returnsFalseWithoutQuerying() {
    assertThat(licenceContactService.hasContactForLicensee(applicationDetail(LICENCE, null))).isFalse();

    verifyNoInteractions(licenceContactRepository);
  }

  @Test
  void hasContactForLicensee_whenNoLicence_returnsFalseWithoutQuerying() {
    assertThat(licenceContactService.hasContactForLicensee(applicationDetail(null, ORG_ID))).isFalse();

    verifyNoInteractions(licenceContactRepository);
  }

  @Test
  void getIndustryContactsTable_whenUserHasNoOrgUnits_returnsEmptyTable() {
    when(licenceOrganisationService.getUsersOrgUnits(user)).thenReturn(List.of());

    var tableView = licenceContactService.getIndustryContactsTable(user, true, new LicenceContactFilterForm());

    assertThat(tableView.tableJson()).doesNotContain("licence-contacts/");
    assertThat(tableView.contactCount()).isZero();
  }

  @Test
  void getIndustryContactsTable_whenLicenseeHasNoContact_showsNotAssigned() {
    when(licenceOrganisationService.getUsersOrgUnits(user)).thenReturn(List.of(ORG_UNIT));
    when(licenceResponsibleOrganisationService.getAllByResponsibleOrganisationIdIn(Set.of(ORG_ID)))
        .thenReturn(List.of(licensee()));
    givenExtantLicences(licensee());
    when(licenceContactRepository.findAllByLicensee_ResponsibleOrganisationIdIn(Set.of(ORG_ID)))
        .thenReturn(List.of());

    var tableView = licenceContactService.getIndustryContactsTable(user, true, new LicenceContactFilterForm());

    assertThat(tableView.tableJson())
        .contains("P 123")
        .contains(SHELL_U_K_LIMITED)
        .contains("Not assigned")
        .contains("\"licence-contacts/licence/%d/responsible-organisation/%d\"".formatted(LICENCE_ID, ORG_ID));
    assertThat(tableView.contactCount()).isEqualTo(1);
  }

  @Test
  void getIndustryContactsTable_whenLicenseeHasContact_showsEmail() {
    var licensee = licensee();
    when(licenceOrganisationService.getUsersOrgUnits(user)).thenReturn(List.of(ORG_UNIT));
    when(licenceResponsibleOrganisationService.getAllByResponsibleOrganisationIdIn(Set.of(ORG_ID)))
        .thenReturn(List.of(licensee));
    givenExtantLicences(licensee);
    when(licenceContactRepository.findAllByLicensee_ResponsibleOrganisationIdIn(Set.of(ORG_ID)))
        .thenReturn(List.of(contact(licensee, "licensing@example.com")));

    var tableView = licenceContactService.getIndustryContactsTable(user, true, new LicenceContactFilterForm());

    assertThat(tableView.tableJson())
        .contains("licensing@example.com")
        .doesNotContain("Not assigned");
  }

  @Test
  void getIndustryContactsTable_whenUserCannotManage_hasNoActionLink() {
    when(licenceOrganisationService.getUsersOrgUnits(user)).thenReturn(List.of(ORG_UNIT));
    when(licenceResponsibleOrganisationService.getAllByResponsibleOrganisationIdIn(Set.of(ORG_ID)))
        .thenReturn(List.of(licensee()));
    givenExtantLicences(licensee());
    when(licenceContactRepository.findAllByLicensee_ResponsibleOrganisationIdIn(Set.of(ORG_ID)))
        .thenReturn(List.of());

    var tableView = licenceContactService.getIndustryContactsTable(user, false, new LicenceContactFilterForm());

    assertThat(tableView.tableJson())
        .contains("P 123")
        .doesNotContain("licence-contacts/");
  }

  @Test
  void getRegulatorContactsTable_whenNoLicensees_returnsEmptyTable() {
    when(licenceResponsibleOrganisationService.getAll()).thenReturn(List.of());

    var tableView = licenceContactService.getRegulatorContactsTable(false, new LicenceContactFilterForm());

    assertThat(tableView.tableJson()).doesNotContain("P 123");
    assertThat(tableView.contactCount()).isZero();
  }

  @Test
  void getRegulatorContactsTable_whenLicenseeHasContact_showsEmailAndNoActionColumn() {
    var licensee = licensee();
    when(licenceResponsibleOrganisationService.getAll()).thenReturn(List.of(licensee));
    givenExtantLicences(licensee);
    when(organisationUnitQueryService.getOrganisationUnitNamesByIds(List.of(ORG_ID)))
        .thenReturn(Map.of(ORG_ID, SHELL_U_K_LIMITED));
    when(licenceContactRepository.findAllByLicensee_ResponsibleOrganisationIdIn(List.of(ORG_ID)))
        .thenReturn(List.of(contact(licensee, "licensing@example.com")));

    var tableView = licenceContactService.getRegulatorContactsTable(false, new LicenceContactFilterForm());

    assertThat(tableView.tableJson())
        .contains("P 123")
        .contains(SHELL_U_K_LIMITED)
        .contains("licensing@example.com")
        .doesNotContain("Not assigned")
        .doesNotContain("licence-contacts/");
    assertThat(tableView.contactCount()).isEqualTo(1);
  }

  @Test
  void getRegulatorContactsTable_whenUserCanManage_hasActionLink() {
    var licensee = licensee();
    when(licenceResponsibleOrganisationService.getAll()).thenReturn(List.of(licensee));
    givenExtantLicences(licensee);
    when(organisationUnitQueryService.getOrganisationUnitNamesByIds(List.of(ORG_ID)))
        .thenReturn(Map.of(ORG_ID, SHELL_U_K_LIMITED));
    when(licenceContactRepository.findAllByLicensee_ResponsibleOrganisationIdIn(List.of(ORG_ID)))
        .thenReturn(List.of());

    var tableView = licenceContactService.getRegulatorContactsTable(true, new LicenceContactFilterForm());

    assertThat(tableView.tableJson())
        .contains("Add contact email")
        .contains("\"licence-contacts/licence/%d/responsible-organisation/%d\"".formatted(LICENCE_ID, ORG_ID));
  }

  @Test
  void getRegulatorContactsTable_whenLicenseeHasNoContact_showsNotAssigned() {
    var licensee = licensee();
    when(licenceResponsibleOrganisationService.getAll()).thenReturn(List.of(licensee));
    givenExtantLicences(licensee);
    when(organisationUnitQueryService.getOrganisationUnitNamesByIds(List.of(ORG_ID)))
        .thenReturn(Map.of(ORG_ID, SHELL_U_K_LIMITED));
    when(licenceContactRepository.findAllByLicensee_ResponsibleOrganisationIdIn(List.of(ORG_ID)))
        .thenReturn(List.of());

    var tableView = licenceContactService.getRegulatorContactsTable(false, new LicenceContactFilterForm());

    assertThat(tableView.tableJson())
        .contains("P 123")
        .contains(SHELL_U_K_LIMITED)
        .contains("Not assigned");
  }

  @Test
  void getIndustryContactsTable_whenLicenceReferenceFilter_showsOnlyMatchingRows() {
    var otherOrgLicensee = licenseeOnLicence(otherLicence());
    when(licenceOrganisationService.getUsersOrgUnits(user)).thenReturn(List.of(ORG_UNIT));
    when(licenceResponsibleOrganisationService.getAllByResponsibleOrganisationIdIn(Set.of(ORG_ID)))
        .thenReturn(List.of(licensee(), otherOrgLicensee));
    givenExtantLicences(licensee(), otherOrgLicensee);
    when(licenceContactRepository.findAllByLicensee_ResponsibleOrganisationIdIn(Set.of(ORG_ID)))
        .thenReturn(List.of());

    var filterForm = new LicenceContactFilterForm();
    filterForm.setLicenceReference("456");

    var tableView = licenceContactService.getIndustryContactsTable(user, true, filterForm);

    assertThat(tableView.tableJson())
        .contains("P 456")
        .doesNotContain("P 123");
    assertThat(tableView.contactCount()).isEqualTo(1);
  }

  @Test
  void getIndustryContactsTable_whenContactEmailFilter_showsOnlyRowsWithMatchingEmail() {
    var licenseeWithContact = licensee();
    var licenseeWithoutContact = licenseeOnLicence(otherLicence());
    when(licenceOrganisationService.getUsersOrgUnits(user)).thenReturn(List.of(ORG_UNIT));
    when(licenceResponsibleOrganisationService.getAllByResponsibleOrganisationIdIn(Set.of(ORG_ID)))
        .thenReturn(List.of(licenseeWithContact, licenseeWithoutContact));
    givenExtantLicences(licenseeWithContact, licenseeWithoutContact);
    when(licenceContactRepository.findAllByLicensee_ResponsibleOrganisationIdIn(Set.of(ORG_ID)))
        .thenReturn(List.of(contact(licenseeWithContact, "licensing@example.com")));

    var filterForm = new LicenceContactFilterForm();
    filterForm.setContactEmail("licensing@");

    var tableView = licenceContactService.getIndustryContactsTable(user, true, filterForm);

    assertThat(tableView.tableJson())
        .contains("P 123")
        .doesNotContain("P 456");
    assertThat(tableView.contactCount()).isEqualTo(1);
  }

  @Test
  void getIndustryContactsTable_whenNoContactAssignedFilter_showsOnlyRowsWithoutEmail() {
    var licenseeWithContact = licensee();
    var licenseeWithoutContact = licenseeOnLicence(otherLicence());
    when(licenceOrganisationService.getUsersOrgUnits(user)).thenReturn(List.of(ORG_UNIT));
    when(licenceResponsibleOrganisationService.getAllByResponsibleOrganisationIdIn(Set.of(ORG_ID)))
        .thenReturn(List.of(licenseeWithContact, licenseeWithoutContact));
    givenExtantLicences(licenseeWithContact, licenseeWithoutContact);
    when(licenceContactRepository.findAllByLicensee_ResponsibleOrganisationIdIn(Set.of(ORG_ID)))
        .thenReturn(List.of(contact(licenseeWithContact, "licensing@example.com")));

    var filterForm = new LicenceContactFilterForm();
    filterForm.setNoContactAssigned(true);

    var tableView = licenceContactService.getIndustryContactsTable(user, true, filterForm);

    assertThat(tableView.tableJson())
        .contains("P 456")
        .doesNotContain("P 123");
    assertThat(tableView.contactCount()).isEqualTo(1);
  }

  @Test
  void getRegulatorContactsTable_whenLicenseeOrgUnitFilter_showsOnlyThatOrganisation() {
    var shellLicensee = licensee();
    var otherOrgLicensee = licenseeForOrg(otherLicence(), 20);
    when(licenceResponsibleOrganisationService.getAll()).thenReturn(List.of(shellLicensee, otherOrgLicensee));
    givenExtantLicences(shellLicensee, otherOrgLicensee);
    when(organisationUnitQueryService.getOrganisationUnitNamesByIds(List.of(ORG_ID, 20)))
        .thenReturn(Map.of(ORG_ID, SHELL_U_K_LIMITED, 20, "BP Exploration"));
    when(licenceContactRepository.findAllByLicensee_ResponsibleOrganisationIdIn(List.of(ORG_ID, 20)))
        .thenReturn(List.of());

    var filterForm = new LicenceContactFilterForm();
    filterForm.setLicenseeOrgUnitId(20);

    var tableView = licenceContactService.getRegulatorContactsTable(false, filterForm);

    assertThat(tableView.tableJson())
        .contains("BP Exploration")
        .doesNotContain(SHELL_U_K_LIMITED);
    assertThat(tableView.contactCount()).isEqualTo(1);
  }

  @Test
  void getRegulatorContactsTable_whenLicenseeOrgGroupFilter_showsOnlyGroupMembers() {
    var shellLicensee = licensee();
    var otherOrgLicensee = licenseeForOrg(otherLicence(), 20);
    when(licenceResponsibleOrganisationService.getAll()).thenReturn(List.of(shellLicensee, otherOrgLicensee));
    givenExtantLicences(shellLicensee, otherOrgLicensee);
    when(organisationUnitQueryService.getOrganisationUnitNamesByIds(List.of(ORG_ID, 20)))
        .thenReturn(Map.of(ORG_ID, SHELL_U_K_LIMITED, 20, "BP Exploration"));
    when(licenceContactRepository.findAllByLicensee_ResponsibleOrganisationIdIn(List.of(ORG_ID, 20)))
        .thenReturn(List.of());
    when(organisationGroupQueryService.getOrganisationUnitsByOrganisationGroupIds(List.of(55)))
        .thenReturn(List.of(ORG_UNIT));
    when(organisationUnitQueryService.getOrganisationGroupNamesByUnitIds(List.of(ORG_ID)))
        .thenReturn(Map.of(ORG_ID, "Shell Group"));

    var filterForm = new LicenceContactFilterForm();
    filterForm.setLicenseeOrgGroupId(55);

    var tableView = licenceContactService.getRegulatorContactsTable(false, filterForm);

    assertThat(tableView.tableJson())
        .contains(SHELL_U_K_LIMITED)
        .contains("Shell Group")
        .doesNotContain("BP Exploration");
    assertThat(tableView.contactCount()).isEqualTo(1);
  }

  @Test
  void getRegulatorContactsTable_showsLicenseeGroupOfEachLicensee() {
    var shellLicensee = licensee();
    var ungroupedLicensee = licenseeForOrg(otherLicence(), 20);
    when(licenceResponsibleOrganisationService.getAll()).thenReturn(List.of(shellLicensee, ungroupedLicensee));
    givenExtantLicences(shellLicensee, ungroupedLicensee);
    when(organisationUnitQueryService.getOrganisationUnitNamesByIds(List.of(ORG_ID, 20)))
        .thenReturn(Map.of(ORG_ID, SHELL_U_K_LIMITED, 20, "Independent Ltd"));
    when(licenceContactRepository.findAllByLicensee_ResponsibleOrganisationIdIn(List.of(ORG_ID, 20)))
        .thenReturn(List.of());
    when(organisationUnitQueryService.getOrganisationGroupNamesByUnitIds(List.of(ORG_ID, 20)))
        .thenReturn(Map.of(ORG_ID, "Shell Group"));

    var tableView = licenceContactService.getRegulatorContactsTable(false, new LicenceContactFilterForm());

    var notAssigned = new SortableTableValue("", List.of(new Tag("Not assigned", TagColour.GREY)));
    var expectedTable = SortableTableView.sortableTableBuilder()
        .newWithHeadings("Licence", "Licensee group", "Licensee", "Contact email")
        .addRow(SortableTableRow.builder()
            .withValue(new SortableTableValue("P 123", "0", null, List.of()))
            .withValue("Shell Group")
            .withValue(SHELL_U_K_LIMITED)
            .withValue(notAssigned)
            .build())
        .addRow(SortableTableRow.builder()
            .withValue(new SortableTableValue("P 456", "1", null, List.of()))
            .withValue("")
            .withValue("Independent Ltd")
            .withValue(notAssigned)
            .build())
        .build();
    assertThat(tableView).isEqualTo(new LicenceContactsTableView(expectedTable.toString(), 2));
  }

  @Test
  void getRegulatorContactsTable_whenLicenceReferencesDifferInLength_thenOrdersByLicenceNumber() {
    var longerReferenceLicensee = licenseeOnLicence(
        LicenceTestUtil.builder().withId(3).withLicenceReference("P2341").build());
    var shorterReferenceLicensee = licenseeOnLicence(
        LicenceTestUtil.builder().withId(4).withLicenceReference("P236").build());
    when(licenceResponsibleOrganisationService.getAll())
        .thenReturn(List.of(longerReferenceLicensee, shorterReferenceLicensee));
    givenExtantLicences(longerReferenceLicensee, shorterReferenceLicensee);
    when(organisationUnitQueryService.getOrganisationUnitNamesByIds(List.of(ORG_ID)))
        .thenReturn(Map.of(ORG_ID, SHELL_U_K_LIMITED));
    when(licenceContactRepository.findAllByLicensee_ResponsibleOrganisationIdIn(List.of(ORG_ID)))
        .thenReturn(List.of());

    var tableView = licenceContactService.getRegulatorContactsTable(false, new LicenceContactFilterForm());

    var notAssigned = new SortableTableValue("", List.of(new Tag("Not assigned", TagColour.GREY)));
    var expectedTable = SortableTableView.sortableTableBuilder()
        .newWithHeadings("Licence", "Licensee group", "Licensee", "Contact email")
        .addRow(SortableTableRow.builder()
            .withValue(new SortableTableValue("P236", "0", null, List.of()))
            .withValue("")
            .withValue(SHELL_U_K_LIMITED)
            .withValue(notAssigned)
            .build())
        .addRow(SortableTableRow.builder()
            .withValue(new SortableTableValue("P2341", "1", null, List.of()))
            .withValue("")
            .withValue(SHELL_U_K_LIMITED)
            .withValue(notAssigned)
            .build())
        .build();
    assertThat(tableView).isEqualTo(new LicenceContactsTableView(expectedTable.toString(), 2));
  }

  @Test
  void getIndustryContactsTable_showsLicenseeGroup() {
    when(licenceOrganisationService.getUsersOrgUnits(user)).thenReturn(List.of(ORG_UNIT));
    when(licenceResponsibleOrganisationService.getAllByResponsibleOrganisationIdIn(Set.of(ORG_ID)))
        .thenReturn(List.of(licensee()));
    givenExtantLicences(licensee());
    when(licenceContactRepository.findAllByLicensee_ResponsibleOrganisationIdIn(Set.of(ORG_ID)))
        .thenReturn(List.of());
    when(organisationUnitQueryService.getOrganisationGroupNamesByUnitIds(List.of(ORG_ID)))
        .thenReturn(Map.of(ORG_ID, "Shell Group"));

    var tableView = licenceContactService.getIndustryContactsTable(user, false, new LicenceContactFilterForm());

    assertThat(tableView.tableJson())
        .contains("Licensee group")
        .contains("Shell Group");
  }

  @ParameterizedTest
  @EnumSource(value = LicenceStatusType.class, names = "EXTANT", mode = EnumSource.Mode.EXCLUDE)
  void getRegulatorContactsTable_whenLicenceNotExtant_excludesLicence(LicenceStatusType status) {
    var extantLicensee = licensee();
    var nonExtantLicensee = licenseeForOrg(otherLicence(), 20);
    when(licenceResponsibleOrganisationService.getAll()).thenReturn(List.of(extantLicensee, nonExtantLicensee));
    when(licenceStatusService.getCurrentStatusesByLicenceId(List.of(LICENCE, otherLicence())))
        .thenReturn(Map.of(LICENCE_ID, LicenceStatusType.EXTANT, 2, status));
    when(organisationUnitQueryService.getOrganisationUnitNamesByIds(List.of(ORG_ID)))
        .thenReturn(Map.of(ORG_ID, SHELL_U_K_LIMITED));
    when(licenceContactRepository.findAllByLicensee_ResponsibleOrganisationIdIn(List.of(ORG_ID)))
        .thenReturn(List.of());

    var tableView = licenceContactService.getRegulatorContactsTable(true, new LicenceContactFilterForm());

    assertThat(tableView.tableJson())
        .contains("P 123")
        .doesNotContain("P 456");
    assertThat(tableView.contactCount()).isEqualTo(1);
  }

  @Test
  void getRegulatorContactsTable_whenLicenceHasNoStatus_excludesLicence() {
    var extantLicensee = licensee();
    var noStatusLicensee = licenseeForOrg(otherLicence(), 20);
    when(licenceResponsibleOrganisationService.getAll()).thenReturn(List.of(extantLicensee, noStatusLicensee));
    when(licenceStatusService.getCurrentStatusesByLicenceId(List.of(LICENCE, otherLicence())))
        .thenReturn(Map.of(LICENCE_ID, LicenceStatusType.EXTANT));
    when(organisationUnitQueryService.getOrganisationUnitNamesByIds(List.of(ORG_ID)))
        .thenReturn(Map.of(ORG_ID, SHELL_U_K_LIMITED));
    when(licenceContactRepository.findAllByLicensee_ResponsibleOrganisationIdIn(List.of(ORG_ID)))
        .thenReturn(List.of());

    var tableView = licenceContactService.getRegulatorContactsTable(true, new LicenceContactFilterForm());

    assertThat(tableView.tableJson())
        .contains("P 123")
        .doesNotContain("P 456");
    assertThat(tableView.contactCount()).isEqualTo(1);
  }

  @Test
  void getIndustryContactsTable_whenLicenceNotExtant_excludesLicence() {
    var extantLicensee = licensee();
    var nonExtantLicensee = licenseeOnLicence(otherLicence());
    when(licenceOrganisationService.getUsersOrgUnits(user)).thenReturn(List.of(ORG_UNIT));
    when(licenceResponsibleOrganisationService.getAllByResponsibleOrganisationIdIn(Set.of(ORG_ID)))
        .thenReturn(List.of(extantLicensee, nonExtantLicensee));
    when(licenceStatusService.getCurrentStatusesByLicenceId(List.of(LICENCE, otherLicence())))
        .thenReturn(Map.of(LICENCE_ID, LicenceStatusType.EXTANT, 2, LicenceStatusType.SURRENDERED));
    when(licenceContactRepository.findAllByLicensee_ResponsibleOrganisationIdIn(Set.of(ORG_ID)))
        .thenReturn(List.of());

    var tableView = licenceContactService.getIndustryContactsTable(user, true, new LicenceContactFilterForm());

    assertThat(tableView.tableJson())
        .contains("P 123")
        .doesNotContain("P 456");
    assertThat(tableView.contactCount()).isEqualTo(1);
  }

  @Test
  void getPreselectedOrganisationUnit_whenIdProvided_returnsNameMap() {
    when(organisationUnitQueryService.getOrganisationUnitNamesByIds(List.of(ORG_ID)))
        .thenReturn(Map.of(ORG_ID, SHELL_U_K_LIMITED));

    var result = licenceContactService.getPreselectedOrganisationUnit(ORG_ID);

    assertThat(result).isEqualTo(Map.of(ORG_ID.toString(), SHELL_U_K_LIMITED));
  }

  @Test
  void getPreselectedOrganisationUnit_whenNullId_returnsEmptyMap() {
    var result = licenceContactService.getPreselectedOrganisationUnit(null);

    assertThat(result).isEmpty();
    verifyNoInteractions(organisationUnitQueryService);
  }

  @Test
  void getPreselectedOrganisationGroup_whenGroupExists_returnsNameMap() {
    var groupDto = new OrganisationGroupDto();
    groupDto.setOrganisationGroupId(55);
    groupDto.setOrganisationGroupName("Shell Group");
    when(organisationGroupQueryService.getOrganisationGroupById(55)).thenReturn(Optional.of(groupDto));

    var result = licenceContactService.getPreselectedOrganisationGroup(55);

    assertThat(result).isEqualTo(Map.of("55", "Shell Group"));
  }

  @Test
  void getPreselectedOrganisationGroup_whenNullId_returnsEmptyMap() {
    var result = licenceContactService.getPreselectedOrganisationGroup(null);

    assertThat(result).isEmpty();
    verifyNoInteractions(organisationGroupQueryService);
  }

  @Test
  void getLicenceContactFormView_whenOrganisationNotInUsersGroups_throwsForbidden() {
    when(licenceOrganisationService.getScopedOrgUnitNameOrThrow(user, 999))
        .thenThrow(new ResponseStatusException(HttpStatus.FORBIDDEN));

    assertThatThrownBy(() -> licenceContactService.getLicenceContactFormView(user, LICENCE_ID, 999))
        .isInstanceOf(ResponseStatusException.class)
        .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
        .isEqualTo(HttpStatus.FORBIDDEN);

    verifyNoInteractions(licenceResponsibleOrganisationService, licenceContactRepository);
  }

  @Test
  void getLicenceContactFormView_whenLicenseeNotFound_throwsNotFound() {
    when(licenceOrganisationService.getScopedOrgUnitNameOrThrow(user, ORG_ID)).thenReturn(SHELL_U_K_LIMITED);
    when(licenceResponsibleOrganisationService.getByLicenceIdAndResponsibleOrganisationIdOrThrow(LICENCE_ID, ORG_ID))
        .thenThrow(new LmsEntityNotFoundException("licence responsible organisation", "1/10"));

    assertThatThrownBy(() -> licenceContactService.getLicenceContactFormView(user, LICENCE_ID, ORG_ID))
        .isInstanceOf(LmsEntityNotFoundException.class);
  }

  @Test
  void getLicenceContactFormViewWithCurrentEmail() {
    var licensee = licensee();
    when(licenceOrganisationService.getScopedOrgUnitNameOrThrow(user, ORG_ID)).thenReturn(SHELL_U_K_LIMITED);
    when(licenceResponsibleOrganisationService.getByLicenceIdAndResponsibleOrganisationIdOrThrow(LICENCE_ID, ORG_ID))
        .thenReturn(licensee);
    when(licenceContactRepository.findByLicensee(licensee))
        .thenReturn(Optional.of(contact(licensee, "licensing@example.com")));

    var context = licenceContactService.getLicenceContactFormView(user, LICENCE_ID, ORG_ID);

    assertThat(context.licenceReference()).isEqualTo("P 123");
    assertThat(context.currentEmail()).isEqualTo("licensing@example.com");
    assertThat(context.isUpdate()).isTrue();
  }

  @Test
  void getLicenceContactFormView_whenNstaContactsManager_skipsOrgGroupScopeCheck() {
    var licensee = licensee();
    when(regulatorRoleService.isLicenceContactsManager(nstaContactsManager)).thenReturn(true);
    when(organisationUnitQueryService.getOrganisationUnitNameById(ORG_ID)).thenReturn(Optional.of(SHELL_U_K_LIMITED));
    when(licenceResponsibleOrganisationService.getByLicenceIdAndResponsibleOrganisationIdOrThrow(LICENCE_ID, ORG_ID))
        .thenReturn(licensee);
    when(licenceContactRepository.findByLicensee(licensee))
        .thenReturn(Optional.of(contact(licensee, "licensing@example.com")));

    var context = licenceContactService.getLicenceContactFormView(nstaContactsManager, LICENCE_ID, ORG_ID);

    assertThat(context.licenceReference()).isEqualTo("P 123");
    assertThat(context.currentEmail()).isEqualTo("licensing@example.com");
    verifyNoInteractions(licenceOrganisationService);
  }

  @Test
  void getLicenceContactFormView_whenNstaContactsManagerAndOrgUnitNotFound_throwsNotFound() {
    when(regulatorRoleService.isLicenceContactsManager(nstaContactsManager)).thenReturn(true);
    when(organisationUnitQueryService.getOrganisationUnitNameById(999)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> licenceContactService.getLicenceContactFormView(nstaContactsManager, LICENCE_ID, 999))
        .isInstanceOf(LmsEntityNotFoundException.class);

    verifyNoInteractions(licenceResponsibleOrganisationService, licenceContactRepository);
  }

  @Test
  void getOtherLicencesHeldByLicensee_whenNstaContactsManager_usesPortalLicenseeName() {
    var currentLicensee = licensee();
    var otherLicensee = licenseeOnLicence(otherLicence());

    when(regulatorRoleService.isLicenceContactsManager(nstaContactsManager)).thenReturn(true);
    when(organisationUnitQueryService.getOrganisationUnitNameById(ORG_ID)).thenReturn(Optional.of(SHELL_U_K_LIMITED));
    when(licenceResponsibleOrganisationService.getAllByResponsibleOrganisationIdIn(Set.of(ORG_ID)))
        .thenReturn(List.of(currentLicensee, otherLicensee));
    givenExtantLicences(otherLicensee);
    when(licenceContactRepository.findAllByLicensee_ResponsibleOrganisationIdIn(Set.of(ORG_ID)))
        .thenReturn(List.of(contact(otherLicensee, "other@example.com")));

    var candidates = licenceContactService.getOtherLicencesHeldByLicensee(nstaContactsManager, LICENCE_ID, ORG_ID);

    assertThat(candidates)
        .containsExactly(new BulkContactCandidate(2, "P 456", SHELL_U_K_LIMITED, "other@example.com"));
    verifyNoInteractions(licenceOrganisationService);
  }

  @Test
  void applyContactToLicences_whenNstaContactsManager_savesForEachLicenceAndSendsEmail() {
    var licensee1 = licensee();
    var licensee2 = licenseeOnLicence(otherLicence());

    when(regulatorRoleService.isLicenceContactsManager(nstaContactsManager)).thenReturn(true);
    when(organisationUnitQueryService.getOrganisationUnitNameById(ORG_ID)).thenReturn(Optional.of(SHELL_U_K_LIMITED));
    when(licenceResponsibleOrganisationService.getByLicenceIdAndResponsibleOrganisationIdOrThrow(LICENCE_ID, ORG_ID))
        .thenReturn(licensee1);
    when(licenceResponsibleOrganisationService.getByLicenceIdAndResponsibleOrganisationIdOrThrow(2, ORG_ID))
        .thenReturn(licensee2);
    when(licenceContactRepository.findByLicensee(licensee1)).thenReturn(Optional.empty());
    when(licenceContactRepository.findByLicensee(licensee2)).thenReturn(Optional.empty());

    licenceContactService.applyContactToLicences(nstaContactsManager, ORG_ID, "nsta@example.com", List.of(LICENCE_ID, 2));

    verify(licenceContactRepository, times(2)).save(contactCaptor.capture());
    assertThat(contactCaptor.getAllValues())
        .extracting(LicenceContact::getContactEmail)
        .containsExactly("nsta@example.com", "nsta@example.com");
    verify(licenceContactEmailService).sendContactUpdatedEmail(
        "nsta@example.com",
        SHELL_U_K_LIMITED,
        List.of("P 123", "P 456"),
        ORG_ID
    );
    verifyNoInteractions(licenceOrganisationService);
  }

  @Test
  void applyContactToLicences_whenExistingContact_updatesEmail() {
    var licensee = licensee();
    var existing = contact(licensee, "old@example.com");
    when(licenceOrganisationService.getScopedOrgUnitNameOrThrow(user, ORG_ID)).thenReturn(SHELL_U_K_LIMITED);
    when(licenceResponsibleOrganisationService.getByLicenceIdAndResponsibleOrganisationIdOrThrow(LICENCE_ID, ORG_ID))
        .thenReturn(licensee);
    when(licenceContactRepository.findByLicensee(licensee)).thenReturn(Optional.of(existing));

    licenceContactService.applyContactToLicences(user, ORG_ID, "new@example.com", List.of(LICENCE_ID));

    verify(licenceContactRepository).save(existing);
    assertThat(existing.getContactEmail()).isEqualTo("new@example.com");
  }

  @Test
  void applyContactToLicences_whenOrganisationNotInUsersGroups_throwsForbiddenAndDoesNotSave() {
    when(licenceOrganisationService.getScopedOrgUnitNameOrThrow(user, 999))
        .thenThrow(new ResponseStatusException(HttpStatus.FORBIDDEN));
    var licenceIds = List.of(LICENCE_ID);

    assertThatThrownBy(() -> licenceContactService.applyContactToLicences(user, 999, "x@example.com", licenceIds))
        .isInstanceOf(ResponseStatusException.class);

    verifyNoInteractions(licenceResponsibleOrganisationService, licenceContactRepository, licenceContactEmailService);
  }

  @Test
  void getOtherLicencesHeldByLicensee_excludesCurrentLicence_andJoinsCurrentEmails() {
    var currentLicensee = licensee();
    var otherLicensee = licenseeOnLicence(otherLicence());

    when(licenceOrganisationService.getScopedOrgUnitNameOrThrow(user, ORG_ID)).thenReturn(SHELL_U_K_LIMITED);
    when(licenceResponsibleOrganisationService.getAllByResponsibleOrganisationIdIn(Set.of(ORG_ID)))
        .thenReturn(List.of(currentLicensee, otherLicensee));
    givenExtantLicences(otherLicensee);
    when(licenceContactRepository.findAllByLicensee_ResponsibleOrganisationIdIn(Set.of(ORG_ID)))
        .thenReturn(List.of(contact(otherLicensee, "other@example.com")));

    var candidates = licenceContactService.getOtherLicencesHeldByLicensee(user, LICENCE_ID, ORG_ID);

    assertThat(candidates)
        .containsExactly(new BulkContactCandidate(2, "P 456", SHELL_U_K_LIMITED, "other@example.com"));
  }

  @Test
  void getAllLicenceIdsHeldByLicensee_returnsCurrentLicenceFirstThenOthers() {
    var currentLicensee = licensee();
    var otherLicensee = licenseeOnLicence(otherLicence());

    when(licenceOrganisationService.getScopedOrgUnitNameOrThrow(user, ORG_ID)).thenReturn(SHELL_U_K_LIMITED);
    when(licenceResponsibleOrganisationService.getAllByResponsibleOrganisationIdIn(Set.of(ORG_ID)))
        .thenReturn(List.of(currentLicensee, otherLicensee));
    givenExtantLicences(otherLicensee);
    when(licenceContactRepository.findAllByLicensee_ResponsibleOrganisationIdIn(Set.of(ORG_ID)))
        .thenReturn(List.of());

    var licenceIds = licenceContactService.getAllLicenceIdsHeldByLicensee(user, LICENCE_ID, ORG_ID);

    assertThat(licenceIds).containsExactly(LICENCE_ID, 2);
  }

  @Test
  void getOtherLicencesHeldByLicensee_whenOtherLicenceNotExtant_excludesIt() {
    var currentLicensee = licensee();
    var nonExtantLicensee = licenseeOnLicence(otherLicence());

    when(licenceOrganisationService.getScopedOrgUnitNameOrThrow(user, ORG_ID)).thenReturn(SHELL_U_K_LIMITED);
    when(licenceResponsibleOrganisationService.getAllByResponsibleOrganisationIdIn(Set.of(ORG_ID)))
        .thenReturn(List.of(currentLicensee, nonExtantLicensee));
    when(licenceStatusService.getCurrentStatusesByLicenceId(List.of(otherLicence())))
        .thenReturn(Map.of(2, LicenceStatusType.EXPIRED));
    when(licenceContactRepository.findAllByLicensee_ResponsibleOrganisationIdIn(Set.of(ORG_ID)))
        .thenReturn(List.of());

    var candidates = licenceContactService.getOtherLicencesHeldByLicensee(user, LICENCE_ID, ORG_ID);

    assertThat(candidates).isEmpty();
  }

  @Test
  void applyContactToLicences_savesTheContactForEachLicence() {
    var licensee1 = licensee();
    var licensee2 = licenseeOnLicence(otherLicence());

    when(licenceOrganisationService.getScopedOrgUnitNameOrThrow(user, ORG_ID)).thenReturn(SHELL_U_K_LIMITED);
    when(licenceResponsibleOrganisationService.getByLicenceIdAndResponsibleOrganisationIdOrThrow(LICENCE_ID, ORG_ID))
        .thenReturn(licensee1);
    when(licenceResponsibleOrganisationService.getByLicenceIdAndResponsibleOrganisationIdOrThrow(2, ORG_ID))
        .thenReturn(licensee2);
    when(licenceContactRepository.findByLicensee(licensee1)).thenReturn(Optional.empty());
    when(licenceContactRepository.findByLicensee(licensee2)).thenReturn(Optional.empty());

    licenceContactService.applyContactToLicences(user, ORG_ID, "new@example.com", List.of(LICENCE_ID, 2));

    verify(licenceContactRepository, times(2)).save(contactCaptor.capture());
    assertThat(contactCaptor.getAllValues())
        .extracting(LicenceContact::getContactEmail)
        .containsExactly("new@example.com", "new@example.com");
  }

  @Test
  void applyContactToLicences_sendsContactUpdatedEmail() {
    var licensee1 = licensee();
    var licensee2 = licenseeOnLicence(otherLicence());

    when(licenceOrganisationService.getScopedOrgUnitNameOrThrow(user, ORG_ID)).thenReturn(SHELL_U_K_LIMITED);
    when(licenceResponsibleOrganisationService.getByLicenceIdAndResponsibleOrganisationIdOrThrow(LICENCE_ID, ORG_ID))
        .thenReturn(licensee1);
    when(licenceResponsibleOrganisationService.getByLicenceIdAndResponsibleOrganisationIdOrThrow(2, ORG_ID))
        .thenReturn(licensee2);
    when(licenceContactRepository.findByLicensee(licensee1)).thenReturn(Optional.empty());
    when(licenceContactRepository.findByLicensee(licensee2)).thenReturn(Optional.empty());

    licenceContactService.applyContactToLicences(user, ORG_ID, "new@example.com", List.of(LICENCE_ID, 2));

    verify(licenceContactEmailService).sendContactUpdatedEmail(
        "new@example.com",
        SHELL_U_K_LIMITED,
        List.of("P 123", "P 456"),
        ORG_ID
    );
  }

  private static Licence otherLicence() {
    return LicenceTestUtil.builder().withId(2).withLicenceReference("P 456").build();
  }

  private static LicenceResponsibleOrganisation licenseeOnLicence(Licence licence) {
    return licenseeForOrg(licence, ORG_ID);
  }

  private static LicenceResponsibleOrganisation licenseeForOrg(Licence licence, Integer organisationId) {
    var licensee = new LicenceResponsibleOrganisation();
    licensee.setLicence(licence);
    licensee.setResponsibleOrganisationId(organisationId);
    licensee.setManagedByLms(false);
    return licensee;
  }

  private static LicenceResponsibleOrganisation licensee() {
    var licensee = new LicenceResponsibleOrganisation();
    licensee.setLicence(LICENCE);
    licensee.setResponsibleOrganisationId(ORG_ID);
    licensee.setManagedByLms(false);
    return licensee;
  }

  private void givenExtantLicences(LicenceResponsibleOrganisation... licensees) {
    var licences = Arrays.stream(licensees)
        .map(LicenceResponsibleOrganisation::getLicence)
        .toList();
    var statusByLicenceId = licences.stream()
        .collect(Collectors.toMap(Licence::getId, licence -> LicenceStatusType.EXTANT));
    when(licenceStatusService.getCurrentStatusesByLicenceId(licences)).thenReturn(statusByLicenceId);
  }

  private ApplicationDetail applicationDetail(Licence licence, Integer responsibleOrganisationUnitId) {
    var applicationDetail = mock(ApplicationDetail.class);
    when(applicationDetail.getLicence()).thenReturn(licence);
    when(applicationDetail.getResponsibleOrganisationUnitId()).thenReturn(responsibleOrganisationUnitId);
    return applicationDetail;
  }

  private static LicenceContact contact(LicenceResponsibleOrganisation licensee, String email) {
    var contact = new LicenceContact();
    contact.setLicensee(licensee);
    contact.setContactEmail(email);
    return contact;
  }

  @Test
  void getContactsForLicensees() {
    var licensees = List.of(new LicenceResponsibleOrganisation());

    licenceContactService.getContactsForLicensees(licensees);

    verify(licenceContactRepository).findAllByLicenseeIn(licensees);
  }
}
