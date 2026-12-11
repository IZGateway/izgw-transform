package gov.cdc.izgateway.xform.repository.file;

import com.fasterxml.jackson.core.type.TypeReference;
import gov.cdc.izgateway.xform.model.HttpHeaderAllowlist;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.util.LinkedHashSet;

@Repository
public class HttpHeaderAllowlistRepository extends GenericFileRepository<HttpHeaderAllowlist> {

    @Value("${xform.configurations.http-header-allowlist}")
    protected void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    @Override
    protected TypeReference<LinkedHashSet<HttpHeaderAllowlist>> getTypeReference() {
        return new TypeReference<>() {};
    }
}
