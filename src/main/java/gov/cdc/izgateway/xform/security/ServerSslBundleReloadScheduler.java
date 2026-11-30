package gov.cdc.izgateway.xform.security;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import gov.cdc.izgateway.security.ServerSslBundleReloader;
import lombok.extern.slf4j.Slf4j;

/**
 * Periodically checks whether the HTTPS listener's SSL bundle ({@code server.ssl.bundle}) must be
 * reloaded from disk (IGDD-3686). The check-and-reload logic is izgw-core's
 * {@link ServerSslBundleReloader}. This class only owns the schedule, as in izgw-hub (IGDD-3582).
 * <p>
 * Scheduling is enabled by {@code @EnableScheduling} on {@code Application}. That also excludes
 * this bean from {@code spring.main.lazy-initialization}, so Spring creates it at startup.
 */
@Component
@Slf4j
public class ServerSslBundleReloadScheduler {

    private final ServerSslBundleReloader reloader;

    /**
     * Create the scheduler.
     * @param reloader The izgw-core reloader for the HTTPS listener's SSL bundle
     */
    public ServerSslBundleReloadScheduler(ServerSslBundleReloader reloader) {
        this.reloader = reloader;
    }

    /**
     * Reload the SSL bundle if its keystore or truststore file changed. A failure is logged and
     * never escapes, so that the scheduler thread continues to run.
     */
    @Scheduled(
            fixedDelayString = "${server.ssl.bundle-reload.interval:PT10S}",
            initialDelayString = "${server.ssl.bundle-reload.initial-delay:PT10S}")
    public void scheduledReload() {
        try {
            reloader.reloadIfChanged();
        } catch (Exception e) { // NOSONAR a scheduled job must not let a failure escape its thread
            log.error("Error checking for SSL bundle reload", e);
        }
    }
}
