package uk.co.nstauthority.licensingmanagementservice.mockups.notmindedto;

import java.util.List;

/**
 * Stand-in for the document library's section summary view, with the methods the real
 * {@code lms/document/sections/_documentSections.ftl} macros call, so the mockup can reuse them unchanged.
 */
public record MockDocumentSectionView(
    String id,
    String titleWithSectionNumber,
    String content,
    String conditionTitle,
    boolean hasPageBreakBefore,
    SectionUrls documentTemplateSectionUrls,
    List<MockDocumentSectionView> children
) {

  /**
   * The same actions, for a section of a letter generated from the template rather than the template itself.
   */
  public SectionUrls documentInstanceSectionUrls() {
    return documentTemplateSectionUrls;
  }

  /**
   * The add, edit and remove actions on a section.
   */
  public record SectionUrls(
      String addSectionBeforeUrl,
      String addSectionAfterUrl,
      String addSubsectionUrl,
      String editUrl,
      String removeUrl
  ) {
  }
}
