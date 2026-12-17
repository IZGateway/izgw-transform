package gov.cdc.izgateway.xform.validation;

import gov.cdc.izgateway.xform.context.ContextField;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * Validator for the {@link ValidContextPath} annotation. A data path that starts with
 * {@code context.} is valid only if it addresses a field of {@link ContextField}.
 */
public class ContextPathValidator implements ConstraintValidator<ValidContextPath, String> {

    /**
     * Creates the validator.
     */
    public ContextPathValidator() {
        // Created by the validation provider.
    }

    @Override
    public boolean isValid(String dataPath, ConstraintValidatorContext context) {
        if (!ContextField.isContextPath(dataPath) || ContextField.fromPath(dataPath).isPresent()) {
            return true;
        }
        context.disableDefaultConstraintViolation();
        // Escape the path so that EL and message parameter characters in user input are not interpreted.
        String message = ContextField.unsupportedPathMessage(escape(dataPath));
        context.buildConstraintViolationWithTemplate(message).addConstraintViolation();
        return false;
    }

    private static String escape(String value) {
        return value.replace("\\", "\\\\").replace("{", "\\{").replace("}", "\\}").replace("$", "\\$");
    }
}
