package uk.co.nstauthority.licensingmanagementservice.authorisation.rules.application;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Requires {applicationType}, {applicationDetailId} and {furtherInformationRequestId} path variables.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD})
public @interface InvokingUserCanRespondToFurtherInformationRequest {
}
