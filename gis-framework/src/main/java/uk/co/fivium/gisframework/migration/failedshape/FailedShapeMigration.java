package uk.co.fivium.gisframework.migration.failedshape;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.List;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.envers.Audited;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "gis_framework_failed_shape_migrations")
@Audited
public class FailedShapeMigration {

  @Id
  private Integer siId;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(columnDefinition = "jsonb")
  private List<String> errors;

  private Instant failedAt;

  public FailedShapeMigration() {
  }

  public Integer getSiId() {
    return siId;
  }

  public void setSiId(Integer siId) {
    this.siId = siId;
  }

  public List<String> getErrors() {
    return errors;
  }

  public void setErrors(List<String> errors) {
    this.errors = errors;
  }

  public Instant getFailedAt() {
    return failedAt;
  }

  public void setFailedAt(Instant failedAt) {
    this.failedAt = failedAt;
  }
}
