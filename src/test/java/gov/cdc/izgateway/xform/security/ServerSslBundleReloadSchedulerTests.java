package gov.cdc.izgateway.xform.security;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;

import gov.cdc.izgateway.security.ServerSslBundleReloader;

class ServerSslBundleReloadSchedulerTests {

    @Test
    void scheduledReloadCallsReloader() {
        ServerSslBundleReloader reloader = mock(ServerSslBundleReloader.class);
        new ServerSslBundleReloadScheduler(reloader).scheduledReload();
        verify(reloader).reloadIfChanged();
    }

    @Test
    void scheduledReloadDoesNotThrowWhenReloaderThrows() {
        ServerSslBundleReloader reloader = mock(ServerSslBundleReloader.class);
        doThrow(new IllegalStateException("test failure")).when(reloader).reloadIfChanged();
        ServerSslBundleReloadScheduler scheduler = new ServerSslBundleReloadScheduler(reloader);
        assertDoesNotThrow(scheduler::scheduledReload);
        verify(reloader).reloadIfChanged();
    }
}
