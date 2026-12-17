package gov.cdc.izgateway.xform.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

/**
 * Validates that a data path field, when it addresses an HTTP header
 * (a "header.&lt;Name&gt;" path), names a header that is active in the
 * {@code HttpHeaderAllowlist} for the given {@link HeaderAccessMode}.
 * Paths that do not start with "header." are always valid under this
 * constraint; they are addressing HL7v2/state/context fields validated
 * elsewhere.
 */
@Target({ElementType.FIELD})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = HeaderPathValidator.class)
@Documented
public @interface ValidHeaderPath {
    HeaderAccessMode mode();
    String message() default "Header is not in the allowlist for the required access";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
