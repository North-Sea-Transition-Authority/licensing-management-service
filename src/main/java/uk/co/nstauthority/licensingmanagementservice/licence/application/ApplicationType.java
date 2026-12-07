package uk.co.nstauthority.licensingmanagementservice.licence.application;

import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import uk.co.nstauthority.licensingmanagementservice.endpointvalidation.PathVariableEnum;
import uk.co.nstauthority.licensingmanagementservice.fds.tag.TagColour;
import uk.co.nstauthority.licensingmanagementservice.phasedrelease.PhaseGated;
import uk.co.nstauthority.licensingmanagementservice.phasedrelease.ReleaseFeature;
import uk.co.nstauthority.licensingmanagementservice.util.StreamUtil;
import uk.co.nstauthority.licensingmanagementservice.util.enumutil.Displayable;

public enum ApplicationType implements Displayable, PathVariableEnum, PhaseGated {

  SCHEDULE_AMENDMENT_APPLICATION(
      "Schedule and work programme extension and amendment application",
      "schedule-and-work-programme-extension-and-amendment-application",
      10,
      "I want to extend a term, phase or work programme activity due date, or amend a work programme activity",
      ReleaseFeature.SCHEDULE_APPLICATION,
      TagColour.BLUE,
      "Extension"
  ),
  CONTINUATION_APPLICATION(
      "Licence continuation application",
      "licence-continuation-application",
      20,
      "I want to continue into the next term or phase of my production licence",
      ReleaseFeature.CONTINUATION_APPLICATION,
      TagColour.PURPLE,
      "Continuation"
  ),
  LICENCE_ASSIGNMENT_APPLICATION(
      "Licence assignment application",
      "licence-assignment-application",
      30,
      "I want to change the licensees, equity, beneficial interests or operators on a licence",
      ReleaseFeature.LICENCE_ASSIGNMENT_APPLICATION,
      TagColour.YELLOW,
      "Assignment"
  ),
  ;

  private final String displayName;
  private final String urlSlug;
  private final int displayOrder;
  private final String selectionDisplay;
  private final ReleaseFeature releaseFeature;
  private final TagColour tagColour;
  private final String tagDisplayName;

  ApplicationType(
      String displayName,
      String urlSlug,
      int displayOrder,
      String selectionDisplay,
      ReleaseFeature releaseFeature,
      TagColour tagColour,
      String tagDisplayName
  ) {
    this.displayName = displayName;
    this.urlSlug = urlSlug;
    this.displayOrder = displayOrder;
    this.selectionDisplay = selectionDisplay;
    this.releaseFeature = releaseFeature;
    this.tagColour = tagColour;
    this.tagDisplayName = tagDisplayName;
  }

  @Override
  public String getDisplayName() {
    return displayName;
  }

  public String getUrlSlug() {
    return urlSlug;
  }

  @Override
  public String getPathVariableName() {
    return ApplicationTypeArgumentResolver.APPLICATION_TYPE;
  }

  @Override
  public int getDisplayOrder() {
    return displayOrder;
  }

  public String getSelectionDisplay() {
    return selectionDisplay;
  }

  public TagColour getTagColour() {
    return tagColour;
  }

  public String getTagDisplayName() {
    return tagDisplayName;
  }

  @Override
  public ReleaseFeature getReleaseFeature() {
    return releaseFeature;
  }

  public static Optional<ApplicationType> getByUrlSlug(String urlSlug) {
    return Arrays.stream(values())
        .filter(type -> type.getUrlSlug().equals(urlSlug))
        .findFirst();
  }

  public static Map<String, String> getSelectionDisplayOptions() {
    return getSelectionDisplayOptions(Arrays.asList(ApplicationType.values()));
  }

  public static Map<String, String> getSelectionDisplayOptions(Collection<ApplicationType> applicationTypes) {
    return applicationTypes.stream()
        .sorted(Comparator.comparingInt(Displayable::getDisplayOrder))
        .collect(StreamUtil.toLinkedHashMap(ApplicationType::getEnumName, ApplicationType::getSelectionDisplay));
  }


}
