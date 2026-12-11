package gov.cdc.izgateway.xform.repository.dynamodb;

import gov.cdc.izgateway.xform.model.HttpHeaderAllowlist;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;

public class HttpHeaderAllowlistRepository extends GenericDynamoDBRepository<HttpHeaderAllowlist> {

    public HttpHeaderAllowlistRepository(
            DynamoDbEnhancedClient dynamoDbClient,
            String tableName) {
        super(dynamoDbClient, tableName, HttpHeaderAllowlist.class, TableSchema.fromBean(HttpHeaderAllowlist.class));
    }
}
