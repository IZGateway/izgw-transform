package gov.cdc.izgateway.xform.operations;

import ca.uhn.hl7v2.HL7Exception;
import gov.cdc.izgateway.xform.context.ServiceContext;
import gov.cdc.izgateway.xform.enums.DataType;
import gov.cdc.izgateway.xform.exceptions.OperationException;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static gov.cdc.izgateway.xform.TestUtils.getCopyOperation;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CopyTests {

    private static final String TEST_HL7 = "MSH|^~\\&|SendingSystem|SendingFacility|ReceivingSystem|ReceivingFacility|20240516120000||ADT^A08|MSGID12345|P|2.5.1";

    @Test
    void testCopyHl7v2SourceToHeaderDestination() throws OperationException, HL7Exception {
        ServiceContext context = new ServiceContext(UUID.randomUUID(), "", "", DataType.HL7V2, "", TEST_HL7);

        Copy copy = getCopyOperation("/MSH-4-1", "header.X-Test-Header");
        copy.execute(context);

        assertEquals("SendingFacility", context.getResponseHeader("X-Test-Header"));
    }

    @Test
    void testCopyHeaderSourceToHeaderDestinationNotSupported() throws HL7Exception {
        ServiceContext context = new ServiceContext(UUID.randomUUID(), "", "", DataType.HL7V2, "", TEST_HL7);
        context.populateRequestHeaders(java.util.Map.of("X-Source-Header", java.util.List.of("value")));

        Copy copy = getCopyOperation("header.X-Source-Header", "header.X-Dest-Header");

        assertThrows(OperationException.class, () -> copy.execute(context));
    }
}
