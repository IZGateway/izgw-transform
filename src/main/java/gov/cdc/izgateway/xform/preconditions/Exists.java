package gov.cdc.izgateway.xform.preconditions;

import gov.cdc.izgateway.xform.annotations.CaptureXformAdvice;
import gov.cdc.izgateway.xform.context.ContextField;
import gov.cdc.izgateway.xform.context.ServiceContext;
import gov.cdc.izgateway.xform.enums.DataType;
import gov.cdc.izgateway.xform.logging.advice.Advisable;
import gov.cdc.izgateway.xform.logging.advice.Transformable;
import gov.cdc.izgateway.xform.validation.ValidContextPath;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import java.util.UUID;

/**
 * A precondition that is true if a value exists at a data path.
 */
@Slf4j
@Getter
@Setter
public class Exists implements Precondition, Advisable, Transformable {
    @NotNull(message = "required and cannot be empty")
    private UUID id;
    @NotNull(message = "required and cannot be empty")
    @ValidContextPath
    private String dataPath;

    /**
     * Creates an empty precondition.
     */
    protected Exists() {
    }

    /**
     * Creates a precondition with the same id and data path as another one.
     *
     * @param exists the precondition to copy
     */
    protected Exists(Exists exists) {
        this.id = exists.id;
        this.dataPath = exists.getDataPath();
    }

    /**
     * Creates a precondition for a data path.
     *
     * @param dataPath the path of the value to check
     */
    protected Exists(String dataPath) {
        this.dataPath = dataPath;
    }

    @Override
    @CaptureXformAdvice
    public boolean evaluate(ServiceContext context) {
        if (log.isTraceEnabled()) {
            log.trace("Precondition: {} / dataPath: '{}'",
                    this.getClass().getSimpleName(),
                    this.getDataPath());
        }

        if (this.dataPath.startsWith("state.")) {
            String stateKey = this.dataPath.split("\\.")[1];
            return context.getState().containsKey(stateKey);
        } else if (ContextField.isContextPath(this.dataPath)) {
            return StringUtils.isNotEmpty(ContextField.readValue(this.dataPath, context));
        } else if (context.getDataType().equals(DataType.HL7V2)) {
            return new Hl7v2Exists(this).evaluate(context);
        }

        return false;
    }

    @Override
    public String getName() {
        return this.getClass().getSimpleName();
    }

    @Override
    public boolean hasTransformed() {
        return true;
    }
}
