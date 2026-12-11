package gov.cdc.izgateway.xform.validation;

import gov.cdc.izgateway.xform.services.HttpHeaderAllowlistService;
import jakarta.validation.ConstraintValidatorContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HeaderPathValidatorTest {

    @Mock
    private HttpHeaderAllowlistService httpHeaderAllowlistService;

    private HeaderPathValidator readableValidator;
    private HeaderPathValidator writableValidator;

    @BeforeEach
    void setUp() {
        readableValidator = new HeaderPathValidator(httpHeaderAllowlistService);
        readableValidator.initialize(annotation(HeaderAccessMode.READABLE));

        writableValidator = new HeaderPathValidator(httpHeaderAllowlistService);
        writableValidator.initialize(annotation(HeaderAccessMode.WRITABLE));
    }

    private ValidHeaderPath annotation(HeaderAccessMode mode) {
        return new ValidHeaderPath() {
            @Override
            public HeaderAccessMode mode() {
                return mode;
            }

            @Override
            public String message() {
                return "Header is not in the allowlist for the required access";
            }

            @Override
            public Class<?>[] groups() {
                return new Class<?>[0];
            }

            @Override
            public Class<? extends jakarta.validation.Payload>[] payload() {
                return new Class[0];
            }

            @Override
            public Class<? extends java.lang.annotation.Annotation> annotationType() {
                return ValidHeaderPath.class;
            }
        };
    }

    @Test
    void nonHeaderPath_alwaysValid() {
        ConstraintValidatorContext context = Mockito.mock(ConstraintValidatorContext.class);
        assertTrue(readableValidator.isValid("context.FacilityID", context));
        assertTrue(readableValidator.isValid("state.SOME_KEY", context));
        assertTrue(readableValidator.isValid("/MSH-4-1", context));
    }

    @Test
    void headerPath_validWhenReadable() {
        when(httpHeaderAllowlistService.isReadable("X-Test-Header")).thenReturn(true);
        ConstraintValidatorContext context = Mockito.mock(ConstraintValidatorContext.class);

        assertTrue(readableValidator.isValid("header.X-Test-Header", context));
    }

    @Test
    void headerPath_invalidWhenNotReadable() {
        when(httpHeaderAllowlistService.isReadable("X-Test-Header")).thenReturn(false);
        ConstraintValidatorContext context = mockContextForViolation();

        assertFalse(readableValidator.isValid("header.X-Test-Header", context));
    }

    @Test
    void headerPath_validWhenWritable() {
        when(httpHeaderAllowlistService.isWritable("X-Test-Header")).thenReturn(true);
        ConstraintValidatorContext context = Mockito.mock(ConstraintValidatorContext.class);

        assertTrue(writableValidator.isValid("header.X-Test-Header", context));
    }

    @Test
    void headerPath_invalidWhenNotWritable() {
        when(httpHeaderAllowlistService.isWritable("X-Test-Header")).thenReturn(false);
        ConstraintValidatorContext context = mockContextForViolation();

        assertFalse(writableValidator.isValid("header.X-Test-Header", context));
    }

    private ConstraintValidatorContext mockContextForViolation() {
        return Mockito.mock(ConstraintValidatorContext.class, Mockito.RETURNS_DEEP_STUBS);
    }
}
