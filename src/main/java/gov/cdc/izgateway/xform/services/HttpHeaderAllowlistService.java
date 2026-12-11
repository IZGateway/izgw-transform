package gov.cdc.izgateway.xform.services;

import gov.cdc.izgateway.xform.model.HttpHeaderAllowlist;
import gov.cdc.izgateway.xform.repository.RepositoryFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.function.Predicate;

@Service
public class HttpHeaderAllowlistService extends GenericService<HttpHeaderAllowlist> {
    @Autowired
    public HttpHeaderAllowlistService(RepositoryFactory repositoryFactory) {
        super(repositoryFactory.httpHeaderAllowlistRepository());
    }

    public boolean isReadable(String headerName) {
        return matches(headerName, HttpHeaderAllowlist::getReadable);
    }

    public boolean isWritable(String headerName) {
        return matches(headerName, HttpHeaderAllowlist::getWritable);
    }

    private boolean matches(String headerName, Predicate<HttpHeaderAllowlist> flag) {
        if (headerName == null) {
            return false;
        }
        return repo.getEntitySet().stream()
                .anyMatch(entry -> Boolean.TRUE.equals(entry.getActive())
                        && headerName.equalsIgnoreCase(entry.getHeaderName())
                        && flag.test(entry));
    }

    @Override
    protected boolean isDuplicate(HttpHeaderAllowlist entry) {
        return repo.getEntitySet().stream()
                .anyMatch(e -> e.getHeaderName().equalsIgnoreCase(entry.getHeaderName()));
    }
}
