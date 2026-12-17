package gov.cdc.izgateway.xform.context;

import ca.uhn.hl7v2.HL7Exception;
import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import gov.cdc.izgateway.xform.enums.DataType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ContextFieldTests {

    @Test
    void testFromPathFindsSupportedFields() {
        assertEquals(ContextField.FACILITY_ID, ContextField.fromPath("context.FacilityID").orElseThrow());
        assertEquals(ContextField.DESTINATION_ID, ContextField.fromPath("context.DestinationId").orElseThrow());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "context.DoesNotExist",
            "context.Pasword",
            "context.Username",
            "context.Password",
            "context.destinationid",
            "context.",
            "/MSH-4-1",
            "state.key"
    })
    void testFromPathRejectsUnsupportedPaths(String dataPath) {
        assertTrue(ContextField.fromPath(dataPath).isEmpty());
    }

    @Test
    void testFromPathHandlesNull() {
        assertTrue(ContextField.fromPath(null).isEmpty());
        assertFalse(ContextField.isContextPath(null));
    }

    @Test
    void testIsContextPath() {
        assertTrue(ContextField.isContextPath("context.DestinationId"));
        assertTrue(ContextField.isContextPath("context.Unknown"));
        assertFalse(ContextField.isContextPath("/MSH-4-1"));
        assertFalse(ContextField.isContextPath("state.key"));
    }

    @Test
    void testWriteCapability() {
        assertTrue(ContextField.FACILITY_ID.isWritable());
        assertFalse(ContextField.DESTINATION_ID.isWritable());
    }

    @Test
    void testReadValueReadsServiceContext() throws HL7Exception {
        ServiceContext context = context("FACILITY");
        context.setDestinationId("nv");

        assertEquals("FACILITY", ContextField.readValue("context.FacilityID", context));
        assertEquals("nv", ContextField.readValue("context.DestinationId", context));
    }

    @ParameterizedTest
    @ValueSource(strings = {"context.Password", "context.Username", "context.DoesNotExist", "context.facilityid"})
    void testReadValueTreatsUnsupportedPathAsAbsent(String dataPath) throws HL7Exception {
        ServiceContext context = context("FACILITY");
        context.setDestinationId("nv");

        assertNull(ContextField.readValue(dataPath, context));
    }

    /** Preconditions run per message, so an unsupported stored path must not log a warning on every read. */
    @Test
    void testUnsupportedPathIsWarnedOncePerPath() throws HL7Exception {
        Logger logger = (Logger) LoggerFactory.getLogger(ContextField.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        try {
            ContextField.resetWarnedPaths();
            ServiceContext context = context("FACILITY");

            for (int i = 0; i < 5; i++) {
                ContextField.readValue("context.Passsword", context);
                ContextField.readValue("context.Usrname", context);
                ContextField.readValue("context.DestinationId", context);
            }

            List<ILoggingEvent> warnings = appender.list.stream()
                    .filter(e -> e.getLevel() == Level.WARN).toList();
            assertEquals(2, warnings.size());
            assertTrue(warnings.get(0).getFormattedMessage().contains("context.Passsword"));
            assertTrue(warnings.get(1).getFormattedMessage().contains("context.Usrname"));
        } finally {
            logger.detachAppender(appender);
        }
    }

    @Test
    void testUnsupportedPathMessageListsSupportedPaths() {
        String message = ContextField.unsupportedPathMessage("context.Password");

        assertTrue(message.contains("context.Password"));
        assertTrue(message.contains("context.FacilityID"));
        assertTrue(message.contains("context.DestinationId"));
    }

    private static ServiceContext context(String facilityId) throws HL7Exception {
        return new ServiceContext(UUID.randomUUID(), "", "", DataType.HL7V2, facilityId,
                "MSH|^~\\&|MSH.3.1|MSH.4.1|MSH.5.1|MSH.6.1|20240521111445|MSH.8.1|VXU^V04|MSH.10.1|D|2.5.1\r"
                        + "PID|1||PID.3.1^^^PID.3.4.1&PID.3.4.2&HL7||PID.5.1.1\r");
    }
}
