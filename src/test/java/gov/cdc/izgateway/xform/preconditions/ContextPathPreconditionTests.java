package gov.cdc.izgateway.xform.preconditions;

import ca.uhn.hl7v2.HL7Exception;
import gov.cdc.izgateway.xform.context.ServiceContext;
import gov.cdc.izgateway.xform.enums.DataFlowDirection;
import gov.cdc.izgateway.xform.enums.DataType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests that every precondition type reads {@code context.*} paths through the
 * {@link gov.cdc.izgateway.xform.context.ContextField} registry.
 */
class ContextPathPreconditionTests {

    private static final String DESTINATION_PATH = "context.DestinationId";
    private static final String FACILITY_PATH = "context.FacilityID";
    private static final String NV = "nv";
    private static final String TN = "tn";

    @ParameterizedTest
    @EnumSource(DataFlowDirection.class)
    void testEqualsDestination(DataFlowDirection direction) throws HL7Exception {
        ServiceContext context = context(NV, direction);

        assertTrue(equals(DESTINATION_PATH, NV).evaluate(context));
        assertFalse(equals(DESTINATION_PATH, TN).evaluate(context));
    }

    @ParameterizedTest
    @EnumSource(DataFlowDirection.class)
    void testNotEqualsDestination(DataFlowDirection direction) throws HL7Exception {
        ServiceContext context = context(NV, direction);

        assertFalse(notEquals(DESTINATION_PATH, NV).evaluate(context));
        assertTrue(notEquals(DESTINATION_PATH, TN).evaluate(context));
    }

    @ParameterizedTest
    @EnumSource(DataFlowDirection.class)
    void testExistsDestination(DataFlowDirection direction) throws HL7Exception {
        assertTrue(exists(DESTINATION_PATH).evaluate(context(NV, direction)));
        assertFalse(exists(DESTINATION_PATH).evaluate(context(null, direction)));
        assertFalse(exists(DESTINATION_PATH).evaluate(context("", direction)));
    }

    @ParameterizedTest
    @EnumSource(DataFlowDirection.class)
    void testNotExistsDestination(DataFlowDirection direction) throws HL7Exception {
        assertFalse(notExists(DESTINATION_PATH).evaluate(context(NV, direction)));
        assertTrue(notExists(DESTINATION_PATH).evaluate(context(null, direction)));
        assertTrue(notExists(DESTINATION_PATH).evaluate(context("", direction)));
    }

    @ParameterizedTest
    @EnumSource(DataFlowDirection.class)
    void testRegexMatchDestination(DataFlowDirection direction) throws HL7Exception {
        ServiceContext context = context(NV, direction);

        assertTrue(regexMatch(DESTINATION_PATH, "nv|tn").evaluate(context));
        assertFalse(regexMatch(DESTINATION_PATH, "tn").evaluate(context));
        assertFalse(regexMatch(DESTINATION_PATH, ".+").evaluate(context(null, direction)));
    }

    /** Like {@code state.*}, an unset context value is matched as an empty string. */
    @ParameterizedTest
    @EnumSource(DataFlowDirection.class)
    void testRegexMatchTreatsUnsetContextValueAsEmpty(DataFlowDirection direction) throws HL7Exception {
        assertTrue(regexMatch(DESTINATION_PATH, "^$").evaluate(context(null, direction)));
        assertTrue(regexMatch(DESTINATION_PATH, "^$").evaluate(context("", direction)));
        assertTrue(regexMatch(DESTINATION_PATH, ".*").evaluate(context(null, direction)));
        assertFalse(regexMatch(DESTINATION_PATH, "^$").evaluate(context(NV, direction)));

        ServiceContext context = context(NV, direction);
        context.setFacilityId(null);
        assertTrue(regexMatch(FACILITY_PATH, "^$").evaluate(context));
    }

    @Test
    void testNullDestinationDoesNotThrow() throws HL7Exception {
        ServiceContext context = context(null, DataFlowDirection.REQUEST);

        assertFalse(equals(DESTINATION_PATH, NV).evaluate(context));
        assertTrue(notEquals(DESTINATION_PATH, NV).evaluate(context));
    }

    @Test
    void testFacilityIdWorksWithEveryPreconditionType() throws HL7Exception {
        ServiceContext context = context(NV, DataFlowDirection.REQUEST);
        context.setFacilityId("IZG");

        assertTrue(equals(FACILITY_PATH, "IZG").evaluate(context));
        assertTrue(notEquals(FACILITY_PATH, "OTHER").evaluate(context));
        assertTrue(exists(FACILITY_PATH).evaluate(context));
        assertFalse(notExists(FACILITY_PATH).evaluate(context));
        assertTrue(regexMatch(FACILITY_PATH, "IZ.").evaluate(context));
    }

    @Test
    void testNullFacilityIdDoesNotThrow() throws HL7Exception {
        ServiceContext context = context(NV, DataFlowDirection.REQUEST);
        context.setFacilityId(null);

        assertFalse(equals(FACILITY_PATH, "IZG").evaluate(context));
        assertTrue(notEquals(FACILITY_PATH, "IZG").evaluate(context));
    }

    /**
     * A stored configuration can contain an unsupported context path (saving one is rejected, but older
     * configurations in the file store or DynamoDB are not re-validated). It must not fail the message: it reads
     * as an absent value, which gives the results such a path had before context paths were validated.
     */
    @ParameterizedTest
    @ValueSource(strings = {"context.DoesNotExist", "context.Pasword", "context.Username", "context.Password",
            "context.facilityId"})
    void testUnsupportedContextPathReadsAsAbsentAtRuntime(String dataPath) throws HL7Exception {
        ServiceContext context = context(NV, DataFlowDirection.REQUEST);
        context.setFacilityId("IZG");

        assertFalse(equals(dataPath, NV).evaluate(context));
        assertTrue(notEquals(dataPath, NV).evaluate(context));
        assertFalse(exists(dataPath).evaluate(context));
        assertTrue(notExists(dataPath).evaluate(context));
        assertFalse(regexMatch(dataPath, ".*").evaluate(context));
    }

    @Test
    void testBranchingByDestination() throws HL7Exception {
        Precondition nvBranch = equals(DESTINATION_PATH, NV);
        Precondition tnBranch = equals(DESTINATION_PATH, TN);

        ServiceContext nvContext = context(NV, DataFlowDirection.REQUEST);
        ServiceContext tnContext = context(TN, DataFlowDirection.REQUEST);

        assertTrue(nvBranch.evaluate(nvContext));
        assertFalse(tnBranch.evaluate(nvContext));
        assertFalse(nvBranch.evaluate(tnContext));
        assertTrue(tnBranch.evaluate(tnContext));
    }

    private static ServiceContext context(String destinationId, DataFlowDirection direction) throws HL7Exception {
        ServiceContext context = new ServiceContext(UUID.randomUUID(), "", "", DataType.HL7V2, "", testMessage());
        context.setDestinationId(destinationId);
        context.setResponseMessage(context.getRequestMessage());
        context.setCurrentDirection(direction);
        return context;
    }

    private static Equals equals(String dataPath, String value) {
        Equals precondition = new Equals();
        precondition.setId(UUID.randomUUID());
        precondition.setDataPath(dataPath);
        precondition.setComparisonValue(value);
        return precondition;
    }

    private static NotEquals notEquals(String dataPath, String value) {
        NotEquals precondition = new NotEquals();
        precondition.setId(UUID.randomUUID());
        precondition.setDataPath(dataPath);
        precondition.setComparisonValue(value);
        return precondition;
    }

    private static Exists exists(String dataPath) {
        Exists precondition = new Exists();
        precondition.setId(UUID.randomUUID());
        precondition.setDataPath(dataPath);
        return precondition;
    }

    private static NotExists notExists(String dataPath) {
        NotExists precondition = new NotExists();
        precondition.setId(UUID.randomUUID());
        precondition.setDataPath(dataPath);
        return precondition;
    }

    private static RegexMatch regexMatch(String dataPath, String regex) {
        return new RegexMatch(UUID.randomUUID(), dataPath, regex);
    }

    private static String testMessage() {
        return "MSH|^~\\&|MSH.3.1|MSH.4.1|MSH.5.1|MSH.6.1|20240521111445|MSH.8.1|VXU^V04|MSH.10.1|D|2.5.1\r"
                + "PID|1||PID.3.1^^^PID.3.4.1&PID.3.4.2&HL7||PID.5.1.1\r";
    }
}
