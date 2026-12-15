package gov.cdc.izgateway.xform.validation;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import gov.cdc.izgateway.xform.model.SolutionOperation;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests that save-time validation rejects unsupported {@code context.*} precondition paths.
 * Preconditions are validated by cascade from pipelines (pipes) and solutions (solution operations);
 * a solution operation is used here because it needs no Spring services to validate.
 */
class ContextPathValidatorTests {

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    @ParameterizedTest
    @CsvSource({
            "equals, context.DestinationId",
            "not_equals, context.DestinationId",
            "exists, context.DestinationId",
            "not_exists, context.DestinationId",
            "regex_match, context.DestinationId",
            "equals, context.FacilityID",
            "regex_match, context.FacilityID",
            "equals, /MSH-4-1",
            "exists, state.someKey"
    })
    void testSupportedPathsAreValid(String method, String dataPath) throws Exception {
        assertTrue(validate(method, dataPath).isEmpty());
    }

    @ParameterizedTest
    @CsvSource({
            "equals, context.DoesNotExist",
            "not_equals, context.Pasword",
            "exists, context.Username",
            "not_exists, context.Password",
            "regex_match, context.destinationid",
            "equals, context.${1+1}"
    })
    void testUnsupportedContextPathsAreRejected(String method, String dataPath) throws Exception {
        Set<ConstraintViolation<SolutionOperation>> violations = validate(method, dataPath);

        assertEquals(1, violations.size());
        ConstraintViolation<SolutionOperation> violation = violations.iterator().next();
        assertEquals("preconditions[0].dataPath", violation.getPropertyPath().toString());
        assertTrue(violation.getMessage().contains("Unsupported context path '" + dataPath + "'"),
                violation.getMessage());
        assertTrue(violation.getMessage().contains("context.DestinationId"), violation.getMessage());
    }

    private static Set<ConstraintViolation<SolutionOperation>> validate(String method, String dataPath) throws Exception {
        String json = """
                {
                  "preconditions": [ {
                    "method": "%s",
                    "id": "8b1e5f0c-1a52-4c43-9f43-2f0f6d5b4a10",
                    "dataPath": "%s",
                    "comparisonValue": "nv",
                    "regex": "nv"
                  } ],
                  "operationList": []
                }
                """.formatted(method, dataPath);
        SolutionOperation solutionOperation = MAPPER.readValue(json, SolutionOperation.class);
        return validator.validate(solutionOperation);
    }
}
