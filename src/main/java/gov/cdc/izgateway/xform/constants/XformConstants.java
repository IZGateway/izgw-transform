package gov.cdc.izgateway.xform.constants;

/**
 * Constants for the transformation service.
 */
public final class XformConstants {

    private XformConstants() {
        throw new UnsupportedOperationException("Constants class and cannot be instantiated");
    }

    /**
     * Prefix of the data paths that select a field of the message context rather than of the message.
     * The supported paths are listed in {@link gov.cdc.izgateway.xform.context.ContextField}.
     */
    public static final String CONTEXT_PATH_PREFIX = "context.";

    /**
     * Precondition data path that selects the facility ID of the service context.
     */
    public static final String CONTEXT_FACILITY_ID_PATH = CONTEXT_PATH_PREFIX + "FacilityID";

    /**
     * Precondition data path that selects the destination ID of the service context.
     */
    public static final String CONTEXT_DESTINATION_ID_PATH = CONTEXT_PATH_PREFIX + "DestinationId";
}
