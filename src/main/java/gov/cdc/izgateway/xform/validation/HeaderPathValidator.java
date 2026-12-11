package gov.cdc.izgateway.xform.validation;

import gov.cdc.izgateway.xform.constants.XformConstants;
import gov.cdc.izgateway.xform.services.HttpHeaderAllowlistService;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class HeaderPathValidator implements ConstraintValidator<ValidHeaderPath, String> {

    private final HttpHeaderAllowlistService httpHeaderAllowlistService;
    private HeaderAccessMode mode;

    @Autowired
    public HeaderPathValidator(HttpHeaderAllowlistService httpHeaderAllowlistService) {
        this.httpHeaderAllowlistService = httpHeaderAllowlistService;
    }

    @Override
    public void initialize(ValidHeaderPath constraintAnnotation) {
        this.mode = constraintAnnotation.mode();
    }

    @Override
    public boolean isValid(String path, ConstraintValidatorContext context) {
        if (path == null || !path.startsWith(XformConstants.HEADER_PATH_PREFIX)) {
            // Not a header path - validated elsewhere (HL7v2/state/context paths).
            return true;
        }

        String headerName = path.substring(XformConstants.HEADER_PATH_PREFIX.length());
        boolean allowed = mode == HeaderAccessMode.WRITABLE
                ? httpHeaderAllowlistService.isWritable(headerName)
                : httpHeaderAllowlistService.isReadable(headerName);

        if (!allowed) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(
                    String.format("Header '%s' is not in the allowlist as %s", headerName, mode.name().toLowerCase()))
                    .addConstraintViolation();
        }

        return allowed;
    }
}
