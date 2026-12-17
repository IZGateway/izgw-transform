package gov.cdc.izgateway.xform.context;

import gov.cdc.izgateway.xform.constants.XformConstants;
import lombok.extern.slf4j.Slf4j;

import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Registry of the message context fields that pipeline data paths can address with the
 * {@value XformConstants#CONTEXT_PATH_PREFIX} prefix.
 * <p>
 * Only the fields listed here can be addressed. A field with no entry, such as the SOAP
 * username or password, cannot be read by a pipeline. Each entry also declares whether
 * the field may be written by operations; routing fields such as the destination ID are
 * read-only.
 */
@Slf4j
public enum ContextField {
    /** The SOAP FacilityID of the message. */
    FACILITY_ID(XformConstants.CONTEXT_FACILITY_ID_PATH, ServiceContext::getFacilityId, true),
    /** The destination ID from the SOAP HubHeader. Read-only: a pipeline cannot change where a message goes. */
    DESTINATION_ID(XformConstants.CONTEXT_DESTINATION_ID_PATH, ServiceContext::getDestinationId, false);

    /** Unsupported data paths that have already been logged, so each one is warned about only once. */
    private static final Set<String> WARNED_UNSUPPORTED_PATHS = ConcurrentHashMap.newKeySet();

    private final String path;
    private final Function<ServiceContext, String> reader;
    private final boolean writable;

    ContextField(String path, Function<ServiceContext, String> reader, boolean writable) {
        this.path = path;
        this.reader = reader;
        this.writable = writable;
    }

    /**
     * Gets the data path that addresses this field.
     *
     * @return the data path, for example {@code context.DestinationId}
     */
    public String getPath() {
        return path;
    }

    /**
     * Tells whether operations may write this field.
     *
     * @return true if the field may be written, false if it is read-only
     */
    public boolean isWritable() {
        return writable;
    }

    /**
     * Reads the value of this field from a service context.
     *
     * @param context the service context
     * @return the value of the field, or null if it is not set
     */
    public String read(ServiceContext context) {
        return reader.apply(context);
    }

    /**
     * Tells whether a data path is in the context namespace.
     *
     * @param dataPath the data path
     * @return true if the data path starts with {@value XformConstants#CONTEXT_PATH_PREFIX}
     */
    public static boolean isContextPath(String dataPath) {
        return dataPath != null && dataPath.startsWith(XformConstants.CONTEXT_PATH_PREFIX);
    }

    /**
     * Finds the field addressed by a data path. The match is exact and case-sensitive.
     *
     * @param dataPath the data path
     * @return the field, or empty if no supported field has this path
     */
    public static Optional<ContextField> fromPath(String dataPath) {
        return Arrays.stream(values()).filter(f -> f.path.equals(dataPath)).findFirst();
    }

    /**
     * Reads the field addressed by a data path for precondition evaluation.
     * <p>
     * An unsupported path reads as an absent value and logs a warning, rather than failing the message.
     * Saving a pipeline or solution with such a path is already rejected, but a configuration stored
     * before that check (in the file store or DynamoDB) can still contain one. Treating it as absent keeps
     * the behavior such a path had before context paths were validated: {@code equals}, {@code exists} and
     * {@code regex_match} are false, {@code not_equals} and {@code not_exists} are true.
     *
     * @param dataPath the data path, which must start with {@value XformConstants#CONTEXT_PATH_PREFIX}
     * @param context the service context
     * @return the value of the field, or null if it is not set or the path is not supported
     */
    public static String readValue(String dataPath, ServiceContext context) {
        Optional<ContextField> field = fromPath(dataPath);
        if (field.isEmpty()) {
            warnUnsupportedPath(dataPath);
            return null;
        }
        return field.get().read(context);
    }

    /**
     * Logs a warning that a stored precondition uses an unsupported context path.
     * <p>
     * Preconditions are evaluated for every message, so the warning is logged only the first time
     * each path is seen in this application run, to avoid flooding the log.
     *
     * @param dataPath the unsupported data path
     */
    public static void warnUnsupportedPath(String dataPath) {
        if (WARNED_UNSUPPORTED_PATHS.add(String.valueOf(dataPath))) {
            log.warn("{}. The precondition treats it as an absent value; fix the stored configuration. "
                    + "This warning is logged once per path.", unsupportedPathMessage(dataPath));
        }
    }

    /**
     * Forgets which unsupported paths have been logged. For tests only.
     */
    static void resetWarnedPaths() {
        WARNED_UNSUPPORTED_PATHS.clear();
    }

    /**
     * Builds the error message for a data path that does not address a supported context field.
     *
     * @param dataPath the data path
     * @return the message, which lists the supported paths
     */
    public static String unsupportedPathMessage(String dataPath) {
        return String.format("Unsupported context path '%s'. Supported context paths: %s",
                dataPath, supportedPaths());
    }

    /**
     * Lists the supported context data paths.
     *
     * @return the supported paths, separated by commas
     */
    public static String supportedPaths() {
        return Arrays.stream(values()).map(ContextField::getPath).collect(Collectors.joining(", "));
    }
}
