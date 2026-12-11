package gov.cdc.izgateway.xform.services;

import gov.cdc.izgateway.xform.model.HttpHeaderAllowlist;
import gov.cdc.izgateway.xform.repository.RepositoryFactory;
import gov.cdc.izgateway.xform.repository.XformRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HttpHeaderAllowlistServiceTest {

    @Mock
    private XformRepository<HttpHeaderAllowlist> repository;

    @Mock
    private RepositoryFactory repositoryFactory;

    private HttpHeaderAllowlistService service;

    @BeforeEach
    void setUp() {
        when(repositoryFactory.httpHeaderAllowlistRepository()).thenReturn(repository);
        service = new HttpHeaderAllowlistService(repositoryFactory);
    }

    private HttpHeaderAllowlist entry(String headerName, boolean readable, boolean writable, boolean active) {
        HttpHeaderAllowlist entry = new HttpHeaderAllowlist();
        entry.setId(UUID.randomUUID());
        entry.setHeaderName(headerName);
        entry.setReadable(readable);
        entry.setWritable(writable);
        entry.setActive(active);
        return entry;
    }

    @Test
    void isReadable_matchesCaseInsensitively() {
        when(repository.getEntitySet())
                .thenReturn(new LinkedHashSet<>(Set.of(entry("X-EHX-Provider-Id", true, false, true))));

        assertTrue(service.isReadable("x-ehx-provider-id"));
    }

    @Test
    void isWritable_matchesCaseInsensitively() {
        when(repository.getEntitySet())
                .thenReturn(new LinkedHashSet<>(Set.of(entry("X-EHX-Provider-Id", false, true, true))));

        assertTrue(service.isWritable("X-EHX-PROVIDER-ID"));
    }

    @Test
    void isReadable_falseWhenFlagNotSet() {
        when(repository.getEntitySet())
                .thenReturn(new LinkedHashSet<>(Set.of(entry("X-EHX-Provider-Id", false, true, true))));

        assertFalse(service.isReadable("X-EHX-Provider-Id"));
    }

    @Test
    void isReadable_falseWhenInactive() {
        when(repository.getEntitySet())
                .thenReturn(new LinkedHashSet<>(Set.of(entry("X-EHX-Provider-Id", true, true, false))));

        assertFalse(service.isReadable("X-EHX-Provider-Id"));
    }

    @Test
    void isReadable_falseWhenNoMatchingEntry() {
        when(repository.getEntitySet()).thenReturn(new LinkedHashSet<>(Set.of()));

        assertFalse(service.isReadable("X-Unknown-Header"));
    }
}
