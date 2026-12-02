package uk.co.nstauthority.licensingmanagementservice.mockups.schedule;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.view.RedirectView;
import uk.co.nstauthority.licensingmanagementservice.formatting.DateFormatUtil;
import uk.co.nstauthority.licensingmanagementservice.licence.LicenceType;
import uk.co.nstauthority.licensingmanagementservice.licence.PhaseType;
import uk.co.nstauthority.licensingmanagementservice.licence.TermType;
import uk.co.nstauthority.licensingmanagementservice.licence.schedule.otherscheduleevent.OtherScheduleEventDateOption;
import uk.co.nstauthority.licensingmanagementservice.util.enumutil.DisplayableEnumOptionUtil;

/**
 * Mockup of the other schedule event screen with a "Bespoke milestone" category added. A bespoke milestone captures the
 * same details as "Other activity": a mandatory free text category and description, when the event will occur, and
 * optional comments. The form is pre-filled with a bespoke milestone so the nested category input is shown. Saving
 * redirects to the licence schedule timeline mockup, which includes the same milestone. Nothing is persisted.
 */
@Controller
@RequestMapping(BespokeMilestoneMockupController.PAGE_URL)
@Profile("mockups")
public class BespokeMilestoneMockupController {

  public static final String PAGE_URL = "/mockups/bespoke-milestone";

  private static final LicenceType LICENCE_TYPE = LicenceType.SEAWARD_PRODUCTION;

  private static final String LICENCE_REFERENCE = "P2411";

  /**
   * Matches the format {@code LicenceService.getLicencePageCaption} produces for the real screen.
   */
  private static final String PAGE_CAPTION = LICENCE_TYPE.getDisplayName() + " - " + LICENCE_REFERENCE;

  private static final String SECOND_TERM_ID = "2";

  @GetMapping
  ModelAndView renderBespokeMilestoneMockup() {
    var form = new BespokeMilestoneMockupForm();
    form.setOtherScheduleEventCategory(MockOtherScheduleEventCategory.BESPOKE_MILESTONE);
    form.setOtherCategoryName(LicenceScheduleMockupData.BESPOKE_MILESTONE_CATEGORY);
    form.setDescription(LicenceScheduleMockupData.BESPOKE_MILESTONE_DESCRIPTION);
    form.setOtherScheduleEventDateOption(OtherScheduleEventDateOption.WITHIN_A_TERM);
    form.setLicenceScheduleTermId(SECOND_TERM_ID);

    return new ModelAndView("lms/mockups/schedule/createBespokeMilestone")
        .addObject("form", form)
        .addObject("pageCaption", PAGE_CAPTION)
        .addObject("categoryRadioOptions", MockOtherScheduleEventCategory.getRadioOptions())
        .addObject("eventDateRadioOptions", DisplayableEnumOptionUtil.getDisplayableOptions(OtherScheduleEventDateOption.class))
        .addObject("termOptions", getTermOptions())
        .addObject("phaseOptions", getPhaseOptions())
        .addObject("relativeOptions", getRelativeOptions())
        .addObject("cancelUrl", LicenceScheduleMockupController.PAGE_URL);
  }

  /**
   * Redirects to the timeline mockup rather than saving, mirroring the real "Save and complete" journey.
   */
  @PostMapping
  ModelAndView submitBespokeMilestoneMockup(@ModelAttribute("form") BespokeMilestoneMockupForm form) {
    return new ModelAndView(new RedirectView("/lms" + LicenceScheduleMockupController.PAGE_URL));
  }

  private static Map<String, String> getTermOptions() {
    var options = new LinkedHashMap<String, String>();
    options.put("1", TermType.INITIAL.getDisplayName());
    options.put(SECOND_TERM_ID, TermType.SECOND.getDisplayName());
    options.put("3", TermType.THIRD.getDisplayName());
    return options;
  }

  private static Map<String, String> getPhaseOptions() {
    var options = new LinkedHashMap<String, String>();
    options.put("4", PhaseType.PHASE_A.getDisplayName());
    options.put("5", PhaseType.PHASE_B.getDisplayName());
    options.put("6", PhaseType.PHASE_C.getDisplayName());
    return options;
  }

  /**
   * Matches the labels {@code LicenceScheduleRelativeOptionsService.getRelativeEventOptions} produces: phases where a
   * term has them, otherwise the start of the term.
   */
  private static Map<String, String> getRelativeOptions() {
    var options = new LinkedHashMap<String, String>();
    options.put("4", startOf(PhaseType.PHASE_A.getDisplayName(), LocalDate.of(2020, 1, 1)));
    options.put("5", startOf(PhaseType.PHASE_B.getDisplayName(), LocalDate.of(2021, 1, 1)));
    options.put("6", startOf(PhaseType.PHASE_C.getDisplayName(), LocalDate.of(2023, 1, 1)));
    options.put(SECOND_TERM_ID, startOf(TermType.SECOND.getDisplayName(), LocalDate.of(2024, 1, 1)));
    options.put("3", startOf(TermType.THIRD.getDisplayName(), LocalDate.of(2028, 1, 1)));
    return options;
  }

  private static String startOf(String name, LocalDate startDate) {
    return "Start of %s (%s)".formatted(name, DateFormatUtil.convertToDisplayText(startDate));
  }
}
