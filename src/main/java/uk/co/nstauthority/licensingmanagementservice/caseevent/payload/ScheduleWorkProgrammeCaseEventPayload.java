package uk.co.nstauthority.licensingmanagementservice.caseevent.payload;

import com.fasterxml.jackson.annotation.JsonSubTypes;

@JsonSubTypes({
    @JsonSubTypes.Type(value = DspUploadedPayload.class, name = "dsp-uploaded"),
    @JsonSubTypes.Type(value = DspCorrectedPayload.class, name = "dsp-corrected"),
    @JsonSubTypes.Type(value = DspAddendumUploadedPayload.class, name = "dsp-addendum-uploaded"),
    @JsonSubTypes.Type(value = DspAddendumCorrectedPayload.class, name = "dsp-addendum-corrected")
})
public sealed interface ScheduleWorkProgrammeCaseEventPayload extends CaseEventPayload permits
    DspUploadedPayload,
    DspCorrectedPayload,
    DspAddendumUploadedPayload,
    DspAddendumCorrectedPayload {
}
