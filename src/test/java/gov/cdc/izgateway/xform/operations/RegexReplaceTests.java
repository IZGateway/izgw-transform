package gov.cdc.izgateway.xform.operations;

import ca.uhn.hl7v2.HL7Exception;
import gov.cdc.izgateway.xform.context.ServiceContext;
import gov.cdc.izgateway.xform.enums.DataType;
import gov.cdc.izgateway.xform.exceptions.OperationException;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static gov.cdc.izgateway.xform.TestUtils.getRegexOperation;
import static org.junit.jupiter.api.Assertions.assertEquals;

class RegexReplaceTests {

    private static final String TEST_HL7 = "MSH|^~\\&|SendingSystem|SendingFacility|ReceivingSystem|ReceivingFacility|20240516120000||ADT^A08|MSGID12345|P|2.5.1";

    @Test
    void testRegexReplaceHeaderReplacesInPlace() throws OperationException, HL7Exception {
        ServiceContext context = new ServiceContext(UUID.randomUUID(), "", "", DataType.HL7V2, "", TEST_HL7);
        context.setResponseHeader("X-Test-Header", "abc123");

        RegexReplace regexReplace = getRegexOperation("header.X-Test-Header", "[0-9]+", "XYZ");
        regexReplace.execute(context);

        assertEquals("abcXYZ", context.getResponseHeader("X-Test-Header"));
    }

    @Test
    void testRegexReplaceHeaderWithNoCurrentValueStartsEmpty() throws OperationException, HL7Exception {
        ServiceContext context = new ServiceContext(UUID.randomUUID(), "", "", DataType.HL7V2, "", TEST_HL7);

        RegexReplace regexReplace = getRegexOperation("header.X-Test-Header", "^$", "default-value");
        regexReplace.execute(context);

        assertEquals("default-value", context.getResponseHeader("X-Test-Header"));
    }
}
