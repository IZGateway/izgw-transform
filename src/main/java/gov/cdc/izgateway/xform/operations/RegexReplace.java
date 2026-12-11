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
import org.apache.commons.lang3.StringUtils;

/**
 * Replaces the text that matches a regular expression in a message field.
 */
@Getter
@Setter
public class RegexReplace extends BaseOperation implements Operation {

    @NotBlank(message = "required and cannot be empty")
    @ValidHeaderPath(mode = HeaderAccessMode.WRITABLE)
    private String field;
    @NotBlank(message = "required and cannot be empty")
    private String regex;
    @NotBlank(message = "required and cannot be empty")
    private String replacement;

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(RegexReplace.class);

    /**
     * Creates an empty operation.
     */
    public RegexReplace() {}

    /**
     * Creates an operation with the settings of another operation.
     * @param regexReplace the operation to copy the settings from
     */
    protected RegexReplace(RegexReplace regexReplace) {
        super(regexReplace.getId(), regexReplace.getOrder());
        this.field = regexReplace.field;
        this.regex = regexReplace.regex;
        this.replacement = regexReplace.replacement;
    }

    @Override
    public void execute(ServiceContext context) throws OperationException {

        if (log.isTraceEnabled()) {
            log.trace("Operation: {} on '{}' with regex '{}' and replacement '{}'", this.getClass().getSimpleName(), this.field, this.regex, this.replacement);
        }

        if (this.field.startsWith(XformConstants.HEADER_PATH_PREFIX)) {
            String headerName = this.field.substring(XformConstants.HEADER_PATH_PREFIX.length());
            String currentValue = StringUtils.defaultString(context.getResponseHeader(headerName));
            context.setResponseHeader(headerName, currentValue.replaceAll(this.regex, this.replacement));
        } else if (context.getDataType().equals(DataType.HL7V2)) {
            Hl7v2RegexReplace regexReplace = new Hl7v2RegexReplace(this);
            regexReplace.execute(context);
        }

    }
}
