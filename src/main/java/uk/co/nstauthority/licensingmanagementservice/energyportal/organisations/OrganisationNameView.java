package uk.co.nstauthority.licensingmanagementservice.energyportal.organisations;

import jakarta.annotation.Nullable;

/**
 * An organisation's name and registered number, kept apart so a page can lay them out in columns.
 */
public record OrganisationNameView(
    String organisationName,
    @Nullable String registeredNumber
) {
}
