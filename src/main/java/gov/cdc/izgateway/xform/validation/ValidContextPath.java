package gov.cdc.izgateway.xform.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Validation annotation for a data path that checks that a path in the {@code context.} namespace
 * addresses a supported field of {@link gov.cdc.izgateway.xform.context.ContextField}.
 * Other paths, and null, are valid.
 */
@Documented
@Constraint(validatedBy = ContextPathValidator.class)
@Target({ElementType.FIELD})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidContextPath {
    /**
     * Message to display when validation fails.
     * @return validation error message
     */
    String message() default "Unsupported context path";
    /**
     * Validation groups that this constraint belongs to.
     * @return the validation groups
     */
    Class<?>[] groups() default {};
    /**
     * Payload that clients can attach to this constraint.
     * @return the payload types
     */
    Class<? extends Payload>[] payload() default {};
}
