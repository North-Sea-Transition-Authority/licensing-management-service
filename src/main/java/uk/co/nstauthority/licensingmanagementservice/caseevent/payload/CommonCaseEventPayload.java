package uk.co.nstauthority.licensingmanagementservice.caseevent.payload;

import com.fasterxml.jackson.annotation.JsonSubTypes;

@JsonSubTypes({
    @JsonSubTypes.Type(value = CaseNotePayload.class, name = "case-note"),
    @JsonSubTypes.Type(value = CaseAllocationPayload.class, name = "case-allocation"),
    @JsonSubTypes.Type(value = CaseUpdateRequestPayload.class, name = "case-update-request"),
    @JsonSubTypes.Type(value = CaseUpdateSubmittedPayload.class, name = "case-update-submitted"),
    @JsonSubTypes.Type(value = FurtherInformationRequestedPayload.class, name = "further-information-requested"),
    @JsonSubTypes.Type(value = FurtherInformationSubmittedPayload.class, name = "further-information-submitted"),
    @JsonSubTypes.Type(value = ApplicationWithdrawnPayload.class, name = "application-withdrawn")
})
public sealed interface CommonCaseEventPayload extends CaseEventPayload permits
    CaseNotePayload,
    CaseAllocationPayload,
    CaseUpdateRequestPayload,
    CaseUpdateSubmittedPayload,
    FurtherInformationRequestedPayload,
    FurtherInformationSubmittedPayload,
    ApplicationWithdrawnPayload {
}
