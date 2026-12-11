package gov.cdc.izgateway.xform.operations;

import gov.cdc.izgateway.xform.constants.XformConstants;
import gov.cdc.izgateway.xform.context.ServiceContext;
import gov.cdc.izgateway.xform.enums.DataType;
import gov.cdc.izgateway.xform.exceptions.OperationException;
import gov.cdc.izgateway.xform.validation.HeaderAccessMode;
import gov.cdc.izgateway.xform.validation.ValidHeaderPath;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Set extends BaseOperation implements Operation {

    @NotBlank(message = "required and cannot be empty")
    @ValidHeaderPath(mode = HeaderAccessMode.WRITABLE)
    private String destinationField;
    @NotBlank(message = "required and cannot be empty")
    private String setValue;

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(Set.class);

    public Set() {}

    protected Set(Set set) {
        super(set.getId(), set.getOrder());
        this.destinationField = set.destinationField;
        this.setValue = set.setValue;
    }


    @Override
    public void execute(ServiceContext context) throws OperationException {
        if (log.isTraceEnabled()) {
            log.trace("SET Operation: {} / SET {} TO {}", this.getClass().getSimpleName(), this.destinationField, this.setValue);
        }

        if (this.destinationField.startsWith(XformConstants.HEADER_PATH_PREFIX)) {
            String headerName = this.destinationField.substring(XformConstants.HEADER_PATH_PREFIX.length());
            context.setResponseHeader(headerName, this.setValue);
        } else if (context.getDataType().equals(DataType.HL7V2)) {
            Hl7v2Set hl7Set = new Hl7v2Set(this);
            hl7Set.execute(context);
        }
    }
}
