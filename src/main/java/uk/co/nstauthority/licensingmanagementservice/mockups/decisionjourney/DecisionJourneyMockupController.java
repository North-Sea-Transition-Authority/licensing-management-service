package uk.co.nstauthority.licensingmanagementservice.mockups.decisionjourney;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

import jakarta.servlet.http.HttpSession;
import java.util.List;
import java.util.UUID;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.view.RedirectView;
import uk.co.fivium.fileuploadlibrary.core.UploadedFile;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.overallrequest.LicenceScheduleSupportingInformationController;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.recordofdecision.RecordOfDecisionResponse;
import uk.co.nstauthority.licensingmanagementservice.mvc.ReverseRouter;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryCard;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryFileView;
import uk.co.nstauthority.licensingmanagementservice.summary.SummaryItem;

@Controller
@RequestMapping("/mockups/decision-journey")
@Profile("mockups")
public class DecisionJourneyMockupController {

  private static final String JOURNEY_URL = "/lms/mockups/decision-journey";

  @GetMapping("/start")
  ModelAndView renderStart(HttpSession session) {
    DecisionJourneyMockupState.reset(session);
    return new ModelAndView("lms/mockups/decisionjourney/startDecision")
        .addObject("pageTitle", "Record a decision")
        .addObject("pageCaption", "SWP/2026/0042")
        .addObject("startUrl", "/mockups/decision-journey/start")
        .addObject("backUrl", "/mockups/decision-journey");
  }

  @PostMapping("/start")
  RedirectView submitStart() {
    return new RedirectView(JOURNEY_URL);
  }

  @GetMapping
  ModelAndView renderTaskList(HttpSession session) {
    return new ModelAndView("lms/mockups/decisionjourney/taskList")
        .addObject("pageTitle", "Record of decision")
        .addObject("state", DecisionJourneyMockupState.get(session))
        .addObject("summaryItem", getSignDspSummaryItem());
  }

  @GetMapping("/record-decision")
  ModelAndView renderRecordDecision(HttpSession session) {
    var state = DecisionJourneyMockupState.get(session);
    var form = new DecisionJourneyMockupForm();
    form.setExtensionDecision(state.getExtensionDecision());
    form.setWorkProgrammeDecision(state.getWorkProgrammeDecision());

    return new ModelAndView("lms/mockups/decisionjourney/recordDecision")
        .addObject("form", form)
        .addObject("decisionOptions", RecordOfDecisionResponse.getOptions())
        .addObject("pageTitle", "What is the decision?");
  }

  @PostMapping("/record-decision")
  RedirectView submitRecordDecision(DecisionJourneyMockupForm form, HttpSession session) {
    var state = DecisionJourneyMockupState.get(session);
    state.setExtensionDecision(form.getExtensionDecision());
    state.setWorkProgrammeDecision(form.getWorkProgrammeDecision());
    state.save(session);
    return new RedirectView(JOURNEY_URL);
  }

  @GetMapping("/review")
  ModelAndView renderReview(HttpSession session) {
    var state = DecisionJourneyMockupState.get(session);
    return new ModelAndView("lms/mockups/decisionjourney/reviewDecision")
        .addObject("pageTitle", "Review record of decision")
        .addObject("pageCaption", "SWP/2026/0042")
        .addObject("state", state)
        .addObject("decisionOptions", RecordOfDecisionResponse.getOptions())
        .addObject("isSubmittable", state.isSubmittable());
  }

  @PostMapping("/review")
  RedirectView submitReview(HttpSession session) {
    if (!DecisionJourneyMockupState.get(session).isSubmittable()) {
      return new RedirectView(JOURNEY_URL + "/review");
    }
    DecisionJourneyMockupState.reset(session);
    return new RedirectView(JOURNEY_URL + "/start");
  }

  @GetMapping("/record-decision2")
  ModelAndView renderRecordDecision2() {
    return new ModelAndView("lms/mockups/decisionjourney/recordDecision2")
        .addObject("form", new DecisionJourneyMockupForm())
        .addObject("pageTitle", "What is the decision?");
  }

  @NotNull
  private static SummaryItem getSignDspSummaryItem() {
    var uploadedFile = new UploadedFile(UUID.randomUUID());
    uploadedFile.setName("signed-dsp.pdf");

    var dspFile = SummaryFileView.newFromUploadedFile(
        String.valueOf(UUID.randomUUID()),
        uploadedFile,
        ReverseRouter.route(on(LicenceScheduleSupportingInformationController.class).downloadFile(
            UUID.randomUUID(),
            UUID.randomUUID(),
            null,
            null
        ))
    );

    return SummaryItem.withCards(null,
        List.of(SummaryCard.filesSummaryCardWithHeading("Signed DSP", List.of(dspFile))));
  }
}
