package uk.co.nstauthority.licensingmanagementservice.mockups.decisionjourney.durationchanges;

import jakarta.servlet.http.HttpSession;
import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.view.RedirectView;
import uk.co.nstauthority.licensingmanagementservice.components.duration.ThreeFieldDurationInput;
import uk.co.nstauthority.licensingmanagementservice.licence.scheduleworkprogrammeapplication.recordofdecision.DurationChangeType;
import uk.co.nstauthority.licensingmanagementservice.mockups.decisionjourney.DecisionJourneyMockupState;
import uk.co.nstauthority.licensingmanagementservice.mockups.decisionjourney.DecisionJourneyMockupState.DurationChangeRow;
import uk.co.nstauthority.licensingmanagementservice.mockups.decisionjourney.MockupPeriods;

@Controller
@RequestMapping("/mockups/duration-changes")
@Profile("mockups")
public class DurationChangesMockupController {

  private static final DateTimeFormatter DATE_FORMAT =
      DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.UK);

  private static final String BASE_URL = "/lms/mockups/duration-changes";

  static final List<MockTerm> TERMS = List.of(
      new MockTerm("phaseA", "Phase A (Initial term)", "phase", LocalDate.of(2026, 5, 17), Period.ofYears(2)),
      new MockTerm("phaseB", "Phase B (Initial term)", "phase", LocalDate.of(2027, 6, 17), Period.ofYears(1)),
      new MockTerm("phaseC", "Phase C (Initial term)", "phase", LocalDate.of(2028, 7, 17), Period.ofYears(1)),
      new MockTerm("secondTerm", "Second term", "term", LocalDate.of(2030, 7, 17), Period.ofYears(2)),
      new MockTerm("thirdTerm", "Third term", "term", LocalDate.of(2034, 7, 17), Period.ofYears(4))
  );

  @GetMapping
  ModelAndView renderDurationChanges() {
    var form = new DurationChangesMockupForm();
    TERMS.forEach(term -> {
      form.getReduceDuration().put(term.id(), new ThreeFieldDurationInput("reduceDuration-" + term.id(), "reduction"));
      form.getExtendDuration().put(term.id(), new ThreeFieldDurationInput("extendDuration-" + term.id(), "extension"));
    });

    return new ModelAndView("lms/mockups/durationchanges/recordDurationChanges")
        .addObject("form", form)
        .addObject("durationChangeViews", TERMS.stream().map(MockTerm::toView).toList())
        .addObject("changeTypeOptions", DurationChangeType.getOptions())
        .addObject("cancelUrl", "/mockups/decision-journey")
        .addObject("pageTitle", "Term and phase durations");
  }

  @PostMapping
  RedirectView submitDurationChanges(DurationChangesMockupForm form, HttpSession session) {
    var rows = new ArrayList<DurationChangeRow>();
    for (var term : TERMS) {
      rows.add(toRow(term, form));
    }
    var state = DecisionJourneyMockupState.get(session);
    state.setDurationChanges(rows);
    state.save(session);
    return new RedirectView(BASE_URL + "/summary");
  }

  @GetMapping("/summary")
  ModelAndView renderSummary(HttpSession session) {
    var state = DecisionJourneyMockupState.get(session);
    if (!state.isDurationChangesComplete()) {
      return new ModelAndView(new RedirectView(BASE_URL));
    }

    return new ModelAndView("lms/mockups/durationchanges/durationChangesSummary")
        .addObject("durationChangeSummaryViews", state.getDurationChanges())
        .addObject("backUrl", "/mockups/duration-changes")
        .addObject("pageTitle", "Review changes to term and phase durations");
  }

  @PostMapping("/summary")
  RedirectView submitSummary() {
    return new RedirectView("/lms/mockups/decision-journey");
  }

  private static DurationChangeRow toRow(MockTerm term, DurationChangesMockupForm form) {
    var changeType = term.hasEnded() || form.getChangeType().get(term.id()) == null
        ? "MAINTAIN"
        : form.getChangeType().get(term.id());

    var delta = switch (changeType) {
      case "REDUCE" -> MockupPeriods.parse(form.getReduceDuration().get(term.id()));
      case "EXTEND" -> MockupPeriods.parse(form.getExtendDuration().get(term.id()));
      default -> Period.ZERO;
    };

    var sign = "REDUCE".equals(changeType) ? -1 : 1;
    var newDuration = term.duration().plus(delta.multipliedBy(sign)).normalized();
    var newEndDate = term.endDate().plus(delta.multipliedBy(sign));
    var changeText = switch (changeType) {
      case "REDUCE" -> "Reduced by " + MockupPeriods.format(delta);
      case "EXTEND" -> "Extended by " + MockupPeriods.format(delta);
      default -> "Maintained";
    };

    return new DurationChangeRow(
        term.name(),
        changeType,
        MockupPeriods.format(delta),
        MockupPeriods.format(term.duration()),
        term.endDate().format(DATE_FORMAT),
        changeText,
        MockupPeriods.format(newDuration),
        newEndDate.format(DATE_FORMAT)
    );
  }

  record MockTerm(String id, String name, String kind, LocalDate endDate, Period duration) {

    boolean hasEnded() {
      return endDate.isBefore(LocalDate.now());
    }

    MockTermView toView() {
      return new MockTermView(
          id,
          name,
          hasEnded(),
          "This %s has already ended and cannot be changed".formatted(kind),
          endDate.format(DATE_FORMAT),
          MockupPeriods.format(duration)
      );
    }
  }

  public record MockTermView(
      String id,
      String displayName,
      boolean hasEnded,
      String endedMessage,
      String currentEndDate,
      String currentDuration
  ) {
  }
}
