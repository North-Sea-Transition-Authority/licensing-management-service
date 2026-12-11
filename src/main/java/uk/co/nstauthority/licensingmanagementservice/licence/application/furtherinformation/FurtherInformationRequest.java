package uk.co.nstauthority.licensingmanagementservice.licence.application.furtherinformation;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;
import org.hibernate.envers.Audited;

@Audited
@Entity
@Table(name = "further_information_requests")
public class FurtherInformationRequest {

  @Id
  @UuidGenerator
  private UUID id;

  private UUID applicationId;

  @Enumerated(EnumType.STRING)
  private FurtherInformationRequestStatus status;

  private Instant requestedInstant;

  private LocalDate deadlineDate;

  private String requestReason;

  private String response;

  private LocalDate responseDate;

  private Long responseWuaId;

  public UUID getId() {
    return id;
  }

  public void setId(UUID id) {
    this.id = id;
  }

  public UUID getApplicationId() {
    return applicationId;
  }

  public void setApplicationId(UUID applicationId) {
    this.applicationId = applicationId;
  }

  public FurtherInformationRequestStatus getStatus() {
    return status;
  }

  public void setStatus(FurtherInformationRequestStatus status) {
    this.status = status;
  }

  public Instant getRequestedInstant() {
    return requestedInstant;
  }

  public void setRequestedInstant(Instant requestedInstant) {
    this.requestedInstant = requestedInstant;
  }

  public LocalDate getDeadlineDate() {
    return deadlineDate;
  }

  public void setDeadlineDate(LocalDate deadlineDate) {
    this.deadlineDate = deadlineDate;
  }

  public String getRequestReason() {
    return requestReason;
  }

  public void setRequestReason(String requestReason) {
    this.requestReason = requestReason;
  }

  public String getResponse() {
    return response;
  }

  public void setResponse(String response) {
    this.response = response;
  }

  public LocalDate getResponseDate() {
    return responseDate;
  }

  public void setResponseDate(LocalDate responseDate) {
    this.responseDate = responseDate;
  }

  public Long getResponseWuaId() {
    return responseWuaId;
  }

  public void setResponseWuaId(Long responseWuaId) {
    this.responseWuaId = responseWuaId;
  }
}
