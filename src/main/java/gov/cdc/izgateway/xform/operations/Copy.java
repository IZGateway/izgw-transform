package gov.cdc.izgateway.xform.operations;

import ca.uhn.hl7v2.HL7Exception;
import ca.uhn.hl7v2.util.Terser;
import gov.cdc.izgateway.xform.constants.XformConstants;
import gov.cdc.izgateway.xform.context.ServiceContext;
import gov.cdc.izgateway.xform.enums.DataType;
import gov.cdc.izgateway.xform.exceptions.OperationException;
import gov.cdc.izgateway.xform.validation.HeaderAccessMode;
import gov.cdc.izgateway.xform.validation.ValidHeaderPath;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/**
 * An operation that copies the value of a source field to a destination field.
 */
@Getter
@Setter
public class Copy extends BaseOperation implements Operation {

    @NotBlank(message = "required and cannot be empty")
    private String sourceField;
    @NotBlank(message = "required and cannot be empty")
    @ValidHeaderPath(mode = HeaderAccessMode.WRITABLE)
    private String destinationField;

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(Copy.class);

    /**
     * Creates an empty copy operation.
     */
    public Copy() {
    }

    /**
     * Creates a copy operation with the same id, order and fields as another one.
     *
     * @param copy the operation to copy
     */
    protected Copy(Copy copy) {
        super(copy.getId(), copy.getOrder());
        this.sourceField = copy.sourceField;
        this.destinationField = copy.destinationField;
    }

    @Override
    public void execute(ServiceContext context) throws OperationException {
        if (log.isTraceEnabled()) {
            log.trace("Copy Operation: {} / Copy {} TO {}", this.getClass().getSimpleName(), this.sourceField, this.destinationField);
        }

        if (this.destinationField.startsWith(XformConstants.HEADER_PATH_PREFIX)) {
            if (this.sourceField.startsWith(XformConstants.HEADER_PATH_PREFIX)) {
                throw new OperationException("Copying from a header source is not supported");
            }
            String headerName = this.destinationField.substring(XformConstants.HEADER_PATH_PREFIX.length());
            context.setResponseHeader(headerName, resolveHl7v2SourceValue(context));
        } else if (context.getDataType().equals(DataType.HL7V2)) {
            Hl7v2Copy copy = new Hl7v2Copy(this);
            copy.execute(context);
        }

    }

    private String resolveHl7v2SourceValue(ServiceContext context) throws OperationException {
        try {
            Terser terser = new Terser(context.getCurrentMessage());
            return terser.get(this.sourceField);
        } catch (HL7Exception hl7Exception) {
            log.error("Error while reading source field: {}", this.sourceField, hl7Exception);
            throw new OperationException(hl7Exception.getMessage(), hl7Exception.getCause());
        }
    }

}
