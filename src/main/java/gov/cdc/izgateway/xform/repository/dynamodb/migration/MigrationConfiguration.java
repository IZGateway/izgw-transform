package gov.cdc.izgateway.xform.repository.dynamodb.migration;

import gov.cdc.izgateway.xform.model.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Configuration properties for entity migration.
 * Maps entity types to their configuration file paths.
 */
@Component
@ConfigurationProperties(prefix = "xform.configurations")
@Getter
@Setter
public class MigrationConfiguration {

    private String organizations;
    private String pipelines;
    private String solutions;
    private String mappings;
    private String accessControl;
    private String operationPreconditionFields;
    private String users;
    private String groupRoleMapping;
    private String httpHeaderAllowlist;

    /**
     * Creates the configuration.
     */
    public MigrationConfiguration() {
        // Spring binds the properties.
    }

    /**
     * Gets a map of entity classes to their configuration file paths.
     * Add new entity types here as they get DynamoDB support.
     * @return a map of entity classes to their configuration file paths
     */
    public Map<Class<? extends BaseModel>, String> getEntityConfigurations() {
        return Map.of(
                Organization.class, organizations,
                AccessControl.class, accessControl,
                Pipeline.class, pipelines,
                GroupRoleMapping.class, groupRoleMapping,
                Mapping.class, mappings,
                OperationPreconditionField.class, operationPreconditionFields,
                Solution.class, solutions,
                User.class, users,
                HttpHeaderAllowlist.class, httpHeaderAllowlist
        );
    }
}
