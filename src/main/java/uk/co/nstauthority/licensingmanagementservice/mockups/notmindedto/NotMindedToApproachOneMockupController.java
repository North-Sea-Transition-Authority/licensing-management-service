package uk.co.nstauthority.licensingmanagementservice.mockups.notmindedto;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.view.RedirectView;
import uk.co.nstauthority.licensingmanagementservice.breadcrumbs.Breadcrumbs;
import uk.co.nstauthority.licensingmanagementservice.breadcrumbs.BreadcrumbsUtil;
import uk.co.nstauthority.licensingmanagementservice.document.DocumentTemplateType;
import uk.co.nstauthority.licensingmanagementservice.document.search.DocumentTemplateSearchFilterForm;
import uk.co.nstauthority.licensingmanagementservice.document.viewtemplates.LmsDocumentTemplateSectionForm;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.mvc.PageView;
import uk.co.nstauthority.licensingmanagementservice.query.QueryPaginationUtil;
import uk.co.nstauthority.licensingmanagementservice.query.SearchResultItem;
import uk.co.nstauthority.licensingmanagementservice.query.SearchTabItem;
import uk.co.nstauthority.licensingmanagementservice.util.enumutil.DisplayableEnumOptionUtil;

/**
 * Mockup of the managed letter template for approach 1 of the not minded to process. The document library gains an
 * "Application processing" tab holding a "Not Minded To Letter" template. Its overview and section editing reuse the
 * real document template screens, with the add, edit and remove actions only shown to a document template
 * administrator. The template wording is a placeholder until it is confirmed by the NSTA, and the reasons are a "??"
 * placeholder the case manager replaces when the letter is generated. Sending the letter is in
 * {@link NotMindedToApproachOneLetterMockupController}. Nothing is persisted.
 */
@Controller
@RequestMapping(NotMindedToApproachOneMockupController.PAGE_URL)
@Profile("mockups")
public class NotMindedToApproachOneMockupController {

  public static final String PAGE_URL = "/mockups/not-minded-to/approach-1";

  private static final String DOCUMENT_LIBRARY_URL = PAGE_URL + "/document-library";
  private static final String TEMPLATE_URL = PAGE_URL + "/template";
  private static final String EDIT_SECTION_URL = TEMPLATE_URL + "/section/edit";

  private static final String TEMPLATE_PATH = "lms/mockups/notmindedto/approach1/";

  private static final String DOCUMENT_LIBRARY = "Document library";

  static final String TEMPLATE_TITLE = "Not Minded To Letter";

  private static final String TEMPLATE_DESCRIPTION =
      "Letter to inform the applicant that the NSTA is not minded to approve their application.";

  static final String SECTION_TITLE = "Not Minded To";

  /**
   * The reasons, as a manual field the case manager must replace before the letter can be sent.
   */
  static final String REASONS_PLACEHOLDER = "??Set out the reasons the NSTA is not minded to approve the Application??";

  static final String REASONS_PARAGRAPH = "<p style=\"text-align: left\">%s</p>".formatted(REASONS_PLACEHOLDER);

  /**
   * The values each mail merge field in the template is filled with when the letter is generated.
   */
  static final Map<String, String> MAIL_MERGE_VALUES = Map.of(
      "APPLICATION_REFERENCE", NotMindedToMockupData.APPLICATION_REFERENCE,
      "COMPANY_NAME", "Example Energy (UK) Limited",
      "DEADLINE_DATE", NotMindedToMockupData.DEADLINE_DATE,
      "LICENCE_REFERENCE", "P2411",
      "REGULATOR_MNEMONIC", "NSTA",
      "REGULATOR_NAME", "North Sea Transition Authority",
      "SIGNATORY_NAME", "Jordan Smith"
  );

  /**
   * Placeholder wording in the style of the extension approval letter, until the NSTA confirms the real wording.
   */
  static final String SECTION_CONTENT = """
      <p style="text-align: left">Dear ((COMPANY_NAME)),</p>
      <p style="text-align: center">
        <b>Not Minded To Letter - RE: Licence ((LICENCE_REFERENCE)) ("the Licence")</b>
      </p>
      <p style="text-align: left">
        Thank you for ((COMPANY_NAME))'s application ((APPLICATION_REFERENCE)) in relation to the Licence
        ('the Application').
      </p>
      <p style="text-align: left">
        Having considered the Application, the ((REGULATOR_MNEMONIC)) is not minded to approve it for the following
        reasons:
      </p>
      %s
      <p style="text-align: left">
        If you wish to make representations in response to this letter, please send them to me no later than
        ((DEADLINE_DATE)). Any representations received by that date will be considered before a final decision is
        made on the Application.
      </p>
      <p style="text-align: left">Yours sincerely,</p>
      <p style="text-align: left">((SIGNATORY_NAME))<br>For and on behalf of the ((REGULATOR_NAME))</p>
      """.formatted(REASONS_PARAGRAPH);

  /**
   * The existing fields a letter can use, plus APPLICATION_REFERENCE and DEADLINE_DATE, which the not minded to letter
   * would need and do not exist yet. The deadline comes from the "Not minded to" screen.
   */
  static final List<MockMailMergeFieldView> MAIL_MERGE_FIELDS = List.of(
      new MockMailMergeFieldView("APPLICATION_REFERENCE", "The reference of the application"),
      new MockMailMergeFieldView("COMPANY_NAME", "The name of the company"),
      new MockMailMergeFieldView("COMPANY_REGISTERED_ADDRESS", "The registered address of the company"),
      new MockMailMergeFieldView("CURRENT_DATE", "Today's date"),
      new MockMailMergeFieldView("DEADLINE_DATE",
          "The date by which the applicant must respond to the not minded to letter"),
      new MockMailMergeFieldView("LICENCE_REFERENCE", "The reference of the licence"),
      new MockMailMergeFieldView("REGULATOR_MNEMONIC", "The mnemonic of the regulator"),
      new MockMailMergeFieldView("REGULATOR_NAME", "The name of the regulator"),
      new MockMailMergeFieldView("SIGNATORY_NAME", "The name of the person signing the document")
  );

  @GetMapping
  ModelAndView renderStart() {
    return redirectTo(DOCUMENT_LIBRARY_URL);
  }

  @GetMapping("/document-library")
  ModelAndView renderDocumentLibrary(@RequestParam(defaultValue = "application-processing") String tab) {
    var selectedTab = MockDocumentTemplateTab.fromValue(tab);

    var searchItemsByTab = Arrays.stream(MockDocumentTemplateTab.values())
        .map(this::getSearchTabItem)
        .toList();

    return new ModelAndView(TEMPLATE_PATH + "documentLibrary")
        .addObject("form", new DocumentTemplateSearchFilterForm())
        .addObject("licenceTypes", DisplayableEnumOptionUtil.getDisplayableOptions(LicenceType.class))
        .addObject("searchItemsByTab", searchItemsByTab)
        .addObject("tabs", searchItemsByTab.stream().map(SearchTabItem::tabView).toList())
        .addObject("selectedTab", selectedTab)
        .addObject("clearFilterUrl", DOCUMENT_LIBRARY_URL)
        .addObject("controllerUrl", DOCUMENT_LIBRARY_URL);
  }

  /**
   * Shows the template as a document template administrator by default. Any other regulator user sees it without
   * the add, edit and remove actions.
   */
  @GetMapping("/template")
  ModelAndView renderTemplateOverview(@RequestParam(defaultValue = "administrator") String view) {
    var isAdministrator = !"viewer".equals(view);

    var modelAndView = new ModelAndView(TEMPLATE_PATH + "templateOverview")
        .addObject("templateTitle", TEMPLATE_TITLE)
        .addObject("accordionId", "not-minded-to-template")
        .addObject("userHasValidPermission", isAdministrator)
        .addObject("hasMoreThanOneSection", false)
        .addObject("sections", List.of(getSection()))
        .addObject("previewUrl", TEMPLATE_URL)
        .addObject("administratorUrl", TEMPLATE_URL + "?view=administrator")
        .addObject("viewerUrl", TEMPLATE_URL + "?view=viewer");

    var breadcrumbs = Breadcrumbs.builder(TEMPLATE_TITLE)
        .addBreadcrumb(DOCUMENT_LIBRARY, DOCUMENT_LIBRARY_URL)
        .build();
    BreadcrumbsUtil.addBreadcrumbsToModel(modelAndView, breadcrumbs);

    return modelAndView;
  }

  @GetMapping("/template/section/edit")
  ModelAndView renderEditSection() {
    var form = new LmsDocumentTemplateSectionForm();
    form.setTitle(SECTION_TITLE);
    form.setContent(SECTION_CONTENT);
    form.setNumbered(false);
    form.setHasPageBreakBefore(false);

    var pageTitle = "Edit %s".formatted(SECTION_TITLE);

    var modelAndView = new ModelAndView(TEMPLATE_PATH + "editSection")
        .addObject("form", form)
        .addObject("pageTitle", pageTitle)
        .addObject("mailMergeFieldViews", MAIL_MERGE_FIELDS)
        .addObject("conditionsFdsSelectMap", Map.of())
        .addObject("cancelUrl", TEMPLATE_URL);

    var breadcrumbs = Breadcrumbs.builder(pageTitle)
        .addBreadcrumb(DOCUMENT_LIBRARY, DOCUMENT_LIBRARY_URL)
        .addBreadcrumb(TEMPLATE_TITLE, TEMPLATE_URL)
        .build();
    BreadcrumbsUtil.addBreadcrumbsToModel(modelAndView, breadcrumbs);

    return modelAndView;
  }

  @PostMapping("/template/section/edit")
  ModelAndView submitEditSection(@ModelAttribute("form") LmsDocumentTemplateSectionForm form) {
    return redirectTo(TEMPLATE_URL);
  }

  /**
   * The existing continuation and extension approval templates stay on their tabs. The not minded to letter is the
   * only template on the new tab.
   */
  private SearchTabItem getSearchTabItem(MockDocumentTemplateTab tab) {
    var items = switch (tab) {
      case CONTINUATION -> List.of(searchResultItem(
          DocumentTemplateType.CONTINUATION_LETTER.getTitle(),
          DocumentTemplateType.CONTINUATION_LETTER.getDescription(),
          DOCUMENT_LIBRARY_URL + "?tab=" + tab.getValue()
      ));
      case EXTENSION_AMENDMENT -> List.of(searchResultItem(
          DocumentTemplateType.EXTENSION_APPROVAL_LETTER.getTitle(),
          DocumentTemplateType.EXTENSION_APPROVAL_LETTER.getDescription(),
          DOCUMENT_LIBRARY_URL + "?tab=" + tab.getValue()
      ));
      case APPLICATION_PROCESSING -> List.of(searchResultItem(TEMPLATE_TITLE, TEMPLATE_DESCRIPTION, TEMPLATE_URL));
    };

    var page = PageView.fromPage(
        QueryPaginationUtil.convertSearchResultsToPage(items, 0),
        DOCUMENT_LIBRARY_URL + "?tab=" + tab.getValue()
    );

    return new SearchTabItem(page, tab.getTabView(items.size()));
  }

  private static SearchResultItem searchResultItem(String title, String description, String url) {
    return SearchResultItem.newBuilder()
        .withLinkHeadingText(title)
        .withLinkHeadingUrl(url)
        .withCaptionText(description)
        .build();
  }

  private static MockDocumentSectionView getSection() {
    return new MockDocumentSectionView(
        "1",
        SECTION_TITLE,
        SECTION_CONTENT,
        null,
        false,
        new MockDocumentSectionView.SectionUrls(TEMPLATE_URL, TEMPLATE_URL, TEMPLATE_URL, EDIT_SECTION_URL, TEMPLATE_URL),
        List.of()
    );
  }

  private static ModelAndView redirectTo(String url) {
    return new ModelAndView(new RedirectView("/lms" + url));
  }
}
