package gov.cdc.izgateway.xform.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;

import java.util.UUID;

@Getter
@Setter
@DynamoDbBean
public class HttpHeaderAllowlist extends BaseModel {
    private UUID id;

    @NotBlank(message = "Header name is required")
    private String headerName;

    @NotNull(message = "Readable flag is required")
    private Boolean readable;

    @NotNull(message = "Writable flag is required")
    private Boolean writable;

    @NotNull(message = "Active status is required")
    private Boolean active;
}
