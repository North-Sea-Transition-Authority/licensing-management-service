package uk.co.nstauthority.licensingmanagementservice.licence.application;

import java.util.LinkedHashSet;
import java.util.Set;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import uk.co.nstauthority.licensingmanagementservice.energyportal.organisations.OrganisationUnitQueryService;
import uk.co.nstauthority.licensingmanagementservice.licence.contact.LicenceContactService;
import uk.co.nstauthority.licensingmanagementservice.teams.IndustryTeamService;
import uk.co.nstauthority.licensingmanagementservice.teams.management.view.TeamMemberView;

@Service
public class ApplicantEmailRecipientService {

  private static final Logger LOGGER = LoggerFactory.getLogger(ApplicantEmailRecipientService.class);

  private final LicenceContactService licenceContactService;
  private final IndustryTeamService industryTeamService;
  private final OrganisationUnitQueryService organisationUnitQueryService;

  public ApplicantEmailRecipientService(
      LicenceContactService licenceContactService,
      IndustryTeamService industryTeamService,
      OrganisationUnitQueryService organisationUnitQueryService
  ) {
    this.licenceContactService = licenceContactService;
    this.industryTeamService = industryTeamService;
    this.organisationUnitQueryService = organisationUnitQueryService;
  }

  /**
   * The responsible organisation's application submitters and its licence contact, lower case and de-duplicated.
   */
  public Set<String> getRecipientEmails(ApplicationDetail applicationDetail) {
    var recipientEmails = new LinkedHashSet<String>();

    var organisationGroupId = organisationUnitQueryService
        .findOrganisationGroupIdByUnitId(applicationDetail.getResponsibleOrganisationUnitId());
    if (organisationGroupId.isEmpty()) {
      LOGGER.warn("No organisation group found for organisation unit {}, submitters will not be notified",
          applicationDetail.getResponsibleOrganisationUnitId());
    } else {
      for (TeamMemberView submitter : industryTeamService.getSubmitterDetails(organisationGroupId.get())) {
        recipientEmails.add(submitter.email().toLowerCase());
      }
    }

    licenceContactService
        .getContactEmailForLicensee(applicationDetail.getLicence(), applicationDetail.getResponsibleOrganisationUnitId())
        .filter(StringUtils::isNotBlank)
        .ifPresent(contactEmail -> recipientEmails.add(contactEmail.toLowerCase()));

    return recipientEmails;
  }
}
