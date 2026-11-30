package uk.co.nstauthority.licensingmanagementservice.caseevent.payload;

import com.fasterxml.jackson.annotation.JsonSubTypes;

@JsonSubTypes({
    @JsonSubTypes.Type(value = CaseNotePayload.class, name = "case-note"),
    @JsonSubTypes.Type(value = CaseAllocationPayload.class, name = "case-allocation"),
    @JsonSubTypes.Type(value = CaseUpdateRequestPayload.class, name = "case-update-request"),
    @JsonSubTypes.Type(value = CaseUpdateSubmittedPayload.class, name = "case-update-submitted")
})
public sealed interface CommonCaseEventPayload extends CaseEventPayload permits
    CaseNotePayload,
    CaseAllocationPayload,
    CaseUpdateRequestPayload,
    CaseUpdateSubmittedPayload {
}
