package gov.cdc.izgateway.xform.endpoints.hub;

import gov.cdc.izgateway.security.AccessControlRegistry;
import gov.cdc.izgateway.service.IMessageHeaderService;
import gov.cdc.izgateway.soap.message.SubmitSingleMessageRequest;
import gov.cdc.izgateway.xform.context.ContextField;
import gov.cdc.izgateway.xform.context.IZGXformContext;
import gov.cdc.izgateway.xform.enums.DataFlowDirection;
import gov.cdc.izgateway.xform.services.AccessControlService;
import gov.cdc.izgateway.xform.services.OrganizationService;
import org.apache.camel.ProducerTemplate;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;

/**
 * Tests that the SOAP controllers copy the HubHeader destination ID onto the service context,
 * so that preconditions can read it as {@code context.DestinationId}.
 */
class DestinationIdCaptureTests {

    private static final String HL7 =
            "MSH|^~\\&|MSH.3.1|MSH.4.1|MSH.5.1|MSH.6.1|20240521111445|MSH.8.1|VXU^V04|MSH.10.1|D|2.5.1\r"
                    + "PID|1||PID.3.1^^^PID.3.4.1&PID.3.4.2&HL7||PID.5.1.1\r";

    @Test
    void testHubControllerCapturesDestinationId() throws Exception {
        IZGXformContext context = hubController().createXformContext(UUID.randomUUID(), request("nv"));

        assertEquals("nv", context.getServiceContext().getDestinationId());
        assertEquals("nv", ContextField.readValue("context.DestinationId", context.getServiceContext()));
        assertEquals("FACILITY", context.getServiceContext().getFacilityId());
    }

    @Test
    void testDestinationIdIsAvailableInResponseDirection() throws Exception {
        IZGXformContext context = hubController().createXformContext(UUID.randomUUID(), request("tn"));
        context.getServiceContext().setCurrentDirection(DataFlowDirection.RESPONSE);

        assertEquals("tn", ContextField.readValue("context.DestinationId", context.getServiceContext()));
    }

    @Test
    void testIisControllerCapturesDestinationId() throws Exception {
        IZGXformContext context = iisController().createXformContext(UUID.randomUUID(), request("nv"));

        assertEquals("nv", context.getServiceContext().getDestinationId());
    }

    @Test
    void testMissingDestinationIdIsNull() throws Exception {
        IZGXformContext context = hubController().createXformContext(UUID.randomUUID(), request(null));

        assertNull(context.getServiceContext().getDestinationId());
    }

    private static SubmitSingleMessageRequest request(String destinationId) {
        SubmitSingleMessageRequest request = new SubmitSingleMessageRequest();
        request.setFacilityID("FACILITY");
        request.setHl7Message(HL7);
        request.getHubHeader().setDestinationId(destinationId);
        return request;
    }

    private static HubController hubController() {
        return new HubController(mock(IMessageHeaderService.class), mock(AccessControlRegistry.class),
                mock(ProducerTemplate.class), mock(OrganizationService.class), mock(AccessControlService.class));
    }

    private static IISController iisController() {
        return new IISController(mock(IMessageHeaderService.class), mock(AccessControlRegistry.class),
                mock(ProducerTemplate.class), mock(OrganizationService.class), mock(AccessControlService.class));
    }
}
