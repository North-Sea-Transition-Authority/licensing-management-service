package uk.co.nstauthority.licensingmanagementservice.mockups.decisionjourney.workprogrammeamendment;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import jakarta.servlet.http.HttpSession;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.view.RedirectView;
import uk.co.nstauthority.licensingmanagementservice.fds.searchselector.SearchSelectorService;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceTypeUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.internalapi.LicenceInternalApiRestController;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.workprogrammeactivity.WorkProgrammeActivityCategory;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.workprogrammeactivity.WorkProgrammeActivityCommitment;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.workprogrammeactivity.WorkProgrammeActivityDateOption;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.workprogrammeactivity.WorkProgrammeActivityForm;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.recordofdecision.RecordWorkProgrammeAmendmentSummaryOptions;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.recordofdecision.WorkProgrammeAmendmentDecision;
import uk.co.nstauthority.licensingmanagementservice.mockups.decisionjourney.DecisionJourneyMockupState;
import uk.co.nstauthority.licensingmanagementservice.mockups.decisionjourney.DecisionJourneyMockupState.AmendmentRow;
import uk.co.nstauthority.licensingmanagementservice.mockups.decisionjourney.MockupPeriods;
import uk.co.nstauthority.licensingmanagementservice.util.enumutil.DisplayableEnumOptionUtil;

@Controller
@RequestMapping("/mockups/work-programme-amendment")
@Profile("mockups")
public class WorkProgrammeAmendmentMockupController {

  private static final String BASE_URL = "/lms/mockups/work-programme-amendment";
  private static final String TASK_LIST_URL = "/mockups/decision-journey";
  private static final String NEW_ACTIVITY = "NEW";

  private static final Map<String, String> TERM_OPTIONS = ordered("secondTerm", "Second term", "thirdTerm", "Third term");
  private static final Map<String, String> PHASE_OPTIONS =
      ordered("phaseA", "Phase A", "phaseB", "Phase B", "phaseC", "Phase C");
  private static final Map<String, String> EVENT_OPTIONS =
      ordered("start", "Licence start date", "approval", "Programme approval date");

  static final List<MockWorkProgramme> WORK_PROGRAMMES = List.of(
      new MockWorkProgramme("wp1", "Drill well to 3,000m", "Drilling", "27 July 2027", "Firm"),
      new MockWorkProgramme("wp2", "Acquire 3D seismic data", "Seismic", "17 June 2027", "Firm"),
      new MockWorkProgramme("wp3", "Geological evaluation of Block A", "Geological study", "17 July 2028", "Contingent"),
      new MockWorkProgramme("wp4", "Drill a third appraisal well", "Drilling", "17 July 2030", "Contingent"),
      new MockWorkProgramme("wpx1", "Complete geophysical survey of Block C", "Seismic", "17 July 2028", "Firm"),
      new MockWorkProgramme("wpx2", "Plug and abandon legacy well", "Drilling", "17 July 2030", "Firm"),
      new MockWorkProgramme("wpx3", "Submit updated field development plan", "Field development", "17 July 2030", "Firm")
  );

  @GetMapping
  ModelAndView renderSelect(HttpSession session) {
    var addedIds = DecisionJourneyMockupState.get(session).getAmendments().stream().map(AmendmentRow::id).toList();
    var available = WORK_PROGRAMMES.stream()
        .filter(wp -> !addedIds.contains(wp.id()))
        .toList();

    return new ModelAndView("lms/mockups/workprogrammeamendment/selectWorkProgramme")
        .addObject("form", new WorkProgrammeSelectMockupForm())
        .addObject("workProgrammeActivityViews", available)
        .addObject("allActivitiesActioned", available.isEmpty())
        .addObject("cancelUrl", TASK_LIST_URL)
        .addObject("pageTitle", "Which work programme activity forms part of the decision?");
  }

  @PostMapping
  RedirectView submitSelect(WorkProgrammeSelectMockupForm form, HttpSession session) {
    var wpId = form.getWorkProgrammeActivityId();
    if (wpId == null || wpId.isBlank()) {
      return new RedirectView(BASE_URL);
    }
    if (NEW_ACTIVITY.equals(wpId)) {
      return new RedirectView(BASE_URL + "/new-activity");
    }
    return new RedirectView(BASE_URL + "/" + wpId + "/impact");
  }

  @GetMapping("/new-activity")
  ModelAndView renderNewActivity() {
    return new ModelAndView("lms/mockups/workprogrammeamendment/newWorkProgrammeActivity")
        .addObject("form", new WorkProgrammeActivityForm())
        .addObject("categoryRadioOptions",
            WorkProgrammeActivityCategory.getCategoriesForLicenceType(LicenceType.SEAWARD_PRODUCTION))
        .addObject("commitmentRadioOptions",
            DisplayableEnumOptionUtil.getDisplayableOptions(WorkProgrammeActivityCommitment.class))
        .addObject("activityDateRadioOptions",
            DisplayableEnumOptionUtil.getDisplayableOptions(WorkProgrammeActivityDateOption.class))
        .addObject("termOptions", TERM_OPTIONS)
        .addObject("phaseOptions", PHASE_OPTIONS)
        .addObject("relativeOptions", EVENT_OPTIONS)
        .addObject("cancelUrl", "/mockups/work-programme-amendment");
  }

  @PostMapping("/new-activity")
  RedirectView submitNewActivity(WorkProgrammeActivityForm form, HttpSession session) {
    var state = DecisionJourneyMockupState.get(session);
    state.getAmendments().add(new AmendmentRow(
        "new-" + state.getAmendments().size(),
        form.getDescription(),
        newActivityDueDate(form),
        "New work programme activity",
        "",
        "",
        "",
        newActivityCategory(form),
        form.getWorkProgrammeActivityCommitment() == null ? "" : form.getWorkProgrammeActivityCommitment().getDisplayName(),
        form.getComments() == null ? "" : form.getComments()));
    state.save(session);
    return new RedirectView(BASE_URL + "/summary");
  }

  @GetMapping("/{wpId}/impact")
  ModelAndView renderImpact(@PathVariable String wpId) {
    var licenceTypeSlugList = LicenceTypeUtil.getUrlSlugList(List.of(
        LicenceType.LANDWARD_PRODUCTION,
        LicenceType.SEAWARD_PRODUCTION
    ));

    return new ModelAndView("lms/mockups/workprogrammeamendment/workProgrammeImpact")
        .addObject("form", new WorkProgrammeImpactMockupForm())
        .addObject("workProgrammeActivityDetails", findWorkProgramme(wpId))
        .addObject("decisionOptions", WorkProgrammeAmendmentDecision.getOptions())
        .addObject("targetLicences", List.of())
        .addObject("searchUrl",
            SearchSelectorService.route(on(LicenceInternalApiRestController.class)
                .searchActiveLicenceSchedulesByReferenceAndType(
                    licenceTypeSlugList, null, null)))
        .addObject("cancelUrl", TASK_LIST_URL)
        .addObject("pageTitle", "Work programme amendment details");
  }

  @PostMapping("/{wpId}/impact")
  RedirectView submitImpact(
      @PathVariable String wpId,
      WorkProgrammeImpactMockupForm form,
      HttpSession session) {

    var wp = findWorkProgramme(wpId);
    var decision = WorkProgrammeAmendmentDecision.valueOf(form.getDecision());
    var isAmend = decision == WorkProgrammeAmendmentDecision.AMEND;

    var amendedDuration = isAmend && Boolean.TRUE.equals(form.getAmendDuration())
        ? MockupPeriods.format(MockupPeriods.parse(form.getAmendedDuration()))
        : "";
    var amendedText = isAmend && Boolean.TRUE.equals(form.getAmendText())
        ? form.getAmendedText()
        : "";

    var state = DecisionJourneyMockupState.get(session);
    state.getAmendments().add(new AmendmentRow(
        wp.id(), wp.description(), wp.dueDate(), decision.getDisplayName(), amendedDuration, amendedText, "",
        wp.category(), wp.commitment(), ""));
    state.save(session);

    return new RedirectView(BASE_URL + "/summary");
  }

  @GetMapping("/summary")
  ModelAndView renderSummary(HttpSession session) {
    var amendments = DecisionJourneyMockupState.get(session).getAmendments();
    if (amendments.isEmpty()) {
      return new ModelAndView(new RedirectView(BASE_URL));
    }

    return new ModelAndView("lms/mockups/workprogrammeamendment/workProgrammeSummary")
        .addObject("form", new WorkProgrammeSummaryMockupForm())
        .addObject("workProgrammeAmendments", amendments)
        .addObject("summaryOptions", RecordWorkProgrammeAmendmentSummaryOptions.getOptions())
        .addObject("cancelUrl", TASK_LIST_URL)
        .addObject("pageTitle", "Work programme amendments");
  }

  @PostMapping("/summary")
  RedirectView submitSummary(WorkProgrammeSummaryMockupForm form, HttpSession session) {
    var option = RecordWorkProgrammeAmendmentSummaryOptions.valueOf(
        form.getRecordWorkProgrammeAmendmentSummaryOptions());

    if (option == RecordWorkProgrammeAmendmentSummaryOptions.YES_NOW) {
      return new RedirectView(BASE_URL);
    }

    var state = DecisionJourneyMockupState.get(session);
    state.setAmendmentsComplete(option == RecordWorkProgrammeAmendmentSummaryOptions.NO_ALL_ADDED);
    state.save(session);
    return new RedirectView("/lms" + TASK_LIST_URL);
  }

  private static Map<String, String> ordered(String... keysAndValues) {
    var map = new LinkedHashMap<String, String>();
    for (var i = 0; i < keysAndValues.length; i += 2) {
      map.put(keysAndValues[i], keysAndValues[i + 1]);
    }
    return map;
  }

  private static String newActivityCategory(WorkProgrammeActivityForm form) {
    var category = form.getWorkProgrammeActivityCategory();
    if (category == null) {
      return "";
    }
    return category == WorkProgrammeActivityCategory.OTHER_ACTIVITY && form.getOtherCategoryName() != null
        ? form.getOtherCategoryName()
        : category.getDisplayName();
  }

  private static String newActivityDueDate(WorkProgrammeActivityForm form) {
    var option = form.getWorkProgrammeActivityDateOption();
    if (option == null) {
      return "";
    }
    return switch (option) {
      case WITHIN_A_TERM -> "Within " + TERM_OPTIONS.getOrDefault(form.getLicenceScheduleTermId(), "a licence term");
      case WITHIN_A_PHASE -> "Within " + PHASE_OPTIONS.getOrDefault(form.getLicenceSchedulePhaseId(), "a licence phase");
      case RELATIVE_DATE -> MockupPeriods.format(MockupPeriods.parse(form.getRelativeDuration())) +
          " after " + EVENT_OPTIONS.getOrDefault(form.getRelativeEventId(), "another schedule event");
    };
  }

  private static MockWorkProgramme findWorkProgramme(String wpId) {
    return WORK_PROGRAMMES.stream()
        .filter(wp -> wp.id().equals(wpId))
        .findFirst()
        .orElse(new MockWorkProgramme(wpId, wpId, "Work programme", "", ""));
  }

  public record MockWorkProgramme(
      String id,
      String description,
      String category,
      String dueDate,
      String commitment
  ) {
  }
}
