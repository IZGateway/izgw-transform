# Design

## Context

See `proposal.md` (Why) for the motivation. See `specs/server-tls-certificate-reload/spec.md` for the required behavior.

Current state of the Xform Service:

- `Application` has `@ComponentScan` on `gov.cdc.izgateway.security` and three other izgw-core packages. `application.yml` sets `spring.main.lazy-initialization: true`. Thus, Spring creates a bean from izgw-core only when something needs it, or when the bean has `@Lazy(false)`.
- The HTTPS listener uses the legacy properties `server.ssl.key-store*` and `server.ssl.trust-store*`. The env vars `XFORM_CRYPTO_STORE_KEY_TOMCAT_SERVER_FILE`, `XFORM_CRYPTO_STORE_TRUST_TOMCAT_SERVER_FILE`, `SSL_SHARE`, and `COMMON_PASS` feed these properties.
- `Application.reloadConnectorCustomizer` sets the Tomcat SSL implementation to izgw-core `SSLImplementation` and keeps a static reference to the protocol handler. `Application.reloadSsl()` uses that reference, but nothing calls it. `ApplicationConnectorCustomizerTests` tests `customizeConnector`. izgw-core `ClientTlsSupport` also registers a `TomcatConnectorCustomizer` bean (`sslImplementationConnectorCustomizer`) that sets the same `SSLImplementation`. `tomcatServletWebServerFactory` collects both customizers, so the Xform customizer only repeats the core one.
- `SSLImplementation` has one job: it wraps the trust managers in `RevocationTrustManager` for OCSP. `RevocationTrustManager` does no check when `RevocationChecker.getInstance()` is null. In the Xform Service it is always null, because Spring never creates `RevocationChecker`.
- `Application` has no `@EnableScheduling`. izgw-core does not enable scheduling.

Facts about izgw-core (local checkout at 3.10.0-SNAPSHOT, compared with the 3.11.0-SNAPSHOT jar in `~/.m2`):

- The class lists are the same, except for one test-support class (`soap.MockMessageText`). The 3.10 source is a valid reference for 3.11.
- `ServerSslBundleReloader` (a `@Component` in `gov.cdc.izgateway.security`) does nothing unless `server.ssl.bundle` names a bundle. When the bundle store files have a newer modification time, it rebuilds the stores from the `spring.ssl.bundle.jks.<name>.*` properties. It keeps the current key, options, and protocol. Then it calls `SslBundleRegistry.updateBundle`. If the reload fails, it logs an error and does not record the new modification time. Thus, the next call tries again.
- `RevocationChecker` has `@Lazy(false)` and needs an `ICertificateStatusService` bean. `CertificatePrincipalProviderImpl` and `RevocationTrustManager` use only the static `RevocationChecker.getInstance()`. No bean injects `RevocationChecker`.
- `TrustController` has `@Lazy(false)` and injects `ServerSslBundleReloader`. It gives `GET /rest/trust?reload=true` (role `ADMIN`), which calls `reloadIfChanged()` at once.

The izgw-hub change for IGDD-3582 (commit `b86d0d0e6`) is the model. That change used a named bundle, `reload-on-update: false`, protocols and ciphers in the bundle `options`, a scheduler class with `@Scheduled`, and `@EnableScheduling`. It also removed `reloadSsl`, `customizeConnector`, and the `SSLImplementation` override.

The parent `izgw-bom` 1.20.0-SNAPSHOT uses Spring Boot 4.2.0.

## Goals / Non-Goals

**Goals:**

- Start the Spring context with izgw-core 3.11.0-SNAPSHOT, with the same request-time security behavior as with 3.8.0.
- Use the izgw-core reload code with no copy or fork of it in this repository.
- Prove in a test that the scheduler, not only a manual call, reloads a rotated keystore.

**Non-Goals:**

- OCSP revocation checks for inbound client certificates. See `proposal.md`, "Revocation behavior".
- Changes to `client.ssl.*` or the outbound reload logic in `ClientTlsSupport`. Outbound reload already exists: `ClientTlsSupport` checks each client store file on a fixed schedule and on each `getSSLContext()` call, and `HubMessageSender` uses it. Tests of outbound rotation against real Hub or IIS connections are out of scope for this change.
- Spring Boot `reload-on-update`. It uses `WatchService` (inotify), which does not see changes that a different host writes on AWS EFS.
- A change in izgw-core. A later izgw-core ticket can make `RevocationChecker` conditional on an `ICertificateStatusService` bean. This design does not need that.
- A change to the `client-auth: want` mode.

## Decisions

### D1. Exclude `RevocationChecker` from the component scan

Add an `excludeFilters` entry of type `FilterType.ASSIGNABLE_TYPE` for `RevocationChecker` to the `@ComponentScan` on `Application`.

Why: With 3.8.0, Spring never created this bean. The exclusion keeps that state and changes no request-time behavior. No bean injects `RevocationChecker`, so the exclusion does not move the failure to a different bean.

Alternatives considered:

- *Add a no-op `ICertificateStatusService` bean.* Rejected. Spring then creates `RevocationChecker` and sets its static instance. This turns on OCSP checks and outbound calls to OCSP responders for every mTLS client. That is a security behavior change that the ticket does not ask for.
- *Narrow the scan to named classes in `gov.cdc.izgateway.security`.* Rejected. The list is long and changes with each izgw-core release. One exclusion is easier to maintain.
- *Make `RevocationChecker` conditional in izgw-core.* Deferred. It needs a cross-repo release first. It is a good follow-up, but not necessary here.

### D2. Use a named SSL bundle for the server stores

In `application.yml`:

- Add `spring.ssl.bundle.jks.xform-server` with `keystore` and `truststore` blocks. Each block has `location`, `password`, `provider: BCFIPS`, and `type: bcfks`. The locations and the password use the same placeholders as today (`${XFORM_CRYPTO_STORE_KEY_TOMCAT_SERVER_FILE:${security.ssl-path}/awsdev_keystore.bcfks}` and the others).
- Set `reload-on-update: false` on the bundle, with a short comment about EFS and inotify.
- Move `enabled-protocols` and `ciphers` from `server.ssl` to the bundle `options`. Spring Boot reads protocols and ciphers only from the bundle when `server.ssl.bundle` is set.
- Set `server.ssl.bundle: xform-server`. Remove `server.ssl.key-store*`, `server.ssl.trust-store*`, `server.ssl.enabled-protocols`, and `server.ssl.ciphers`. Keep `server.ssl.enabled` and `server.ssl.client-auth: want`.
- Do not set `key.alias`. Today the legacy configuration also has no alias, so key selection stays the same as today. The test (D6) uses a key alias that is not `tomcat` and does not set `key.alias`. Thus, the test proves that a reload selects the correct key without an alias. If the test fails on this point, add an optional `key.alias` property with an empty default.

Why: `ServerSslBundleReloader` works only with a named JKS-style bundle. The env var names stay the same, so deployments need no change. That meets the spec requirement "Server TLS stores come from the existing deployment settings".

FIPS: `JksSslStoreBundle` calls `KeyStore.getInstance(type, provider)` with `bcfks` and `BCFIPS`. The izgw-hub change uses the same path with `approved_only=true`. The stores stay BCFKS.

The bundle name `xform-server` is only a label. `ServerSslBundleReloader` reads it from `server.ssl.bundle`.

### D3. Add `@EnableScheduling` and a scheduler class

- Add `@EnableScheduling` to `Application`.
- Add `gov.cdc.izgateway.xform.security.ServerSslBundleReloadScheduler`, based on the izgw-hub class. It is a `@Component` that gets `ServerSslBundleReloader` by constructor. It has one `@Scheduled` method with `fixedDelayString = "${server.ssl.bundle-reload.interval:PT10S}"` and `initialDelayString = "${server.ssl.bundle-reload.initial-delay:PT10S}"`. The method calls `reloadIfChanged()` and catches and logs all exceptions, so that the scheduler thread never stops.

Why the scheduler runs with global lazy initialization: Spring Boot `TaskSchedulingAutoConfiguration` adds `ScheduledBeanLazyInitializationExcludeFilter` when scheduling is enabled. This filter excludes beans with `@Scheduled` methods from lazy initialization. It is present in `spring-boot-autoconfigure-4.2.0.jar`. Without `@EnableScheduling`, the filter is not present, and the scheduler bean is never created. The izgw-hub uses the same mechanism. The test (D6) depends on the scheduler, so it also proves this wiring.

The property names are the same as in izgw-hub. Spring maps the env vars `SERVER_SSL_BUNDLE_RELOAD_INTERVAL` and `SERVER_SSL_BUNDLE_RELOAD_INITIAL_DELAY` to them.

Alternatives considered:

- *`@Lazy(false)` on the scheduler without `@EnableScheduling`.* Rejected. Without `@EnableScheduling`, Spring does not process `@Scheduled`.
- *Rely on `GET /rest/trust?reload=true` only.* Rejected. A manual call does not meet the spec. An operator must not need to call an endpoint after a rotation.

### D4. Remove the legacy SSL reload path

Remove these items from `Application`: the static `protocol` field, `reloadSsl()`, the `reloadConnectorCustomizer` bean, and `customizeConnector()`. Delete `ApplicationConnectorCustomizerTests`, because it tests only `customizeConnector`. Keep `tomcatServletWebServerFactory` and the local admin connector. They do not depend on the removed code.

Why: `reloadSsl()` has no callers. The bundle reload replaces it. The Xform `SSLImplementation` override repeats the izgw-core `sslImplementationConnectorCustomizer` bean. After the removal, the core bean still sets `SSLImplementation`, so the connector keeps `RevocationTrustManager`. That trust manager does nothing when `RevocationChecker` is not created (D1). The trust decision is the same as today. The izgw-hub removed the same code in IGDD-3582.

Alternative considered: *Keep the override for a later OCSP feature.* Rejected. The code has no effect today. The OCSP ticket can add the correct wiring for bundles.

### D5. Update izgw-core and the pom comment

Set `izgw-core` to `3.11.0-SNAPSHOT` in `pom.xml` and remove the comment "Please leave at 3.8.0 until IGDD-3686 implemented". The version stays in the service pom, because the service pom pins `izgw-core` today, not `izgw-bom`. Before a release, change it to a released izgw-core version.

### D6. Test plan

- **Startup:** `XformApplicationTests.contextLoads` must pass with the new izgw-core.
- **New `TlsTestKeystoreFactory` (test scope):** A copy of the izgw-hub class, adapted to this package. It creates a BC-FIPS key pair, makes a self-signed certificate, and writes a BCFKS store. Nothing is checked in, so no test certificate can expire.
- **New `TlsCertHotReloadTests`:** A `@SpringBootTest(webEnvironment = RANDOM_PORT)` test with the same FIPS setup as `XformApplicationTests`. A `@DynamicPropertySource` method does these steps:
  - It writes the first server keystore and the truststore to a new temporary directory.
  - It points `spring.ssl.bundle.jks.xform-server.*` at that directory.
  - It sets `server.local-port=0`. This setting removes the admin connector, so the test does not collide with a different test context on port 9082.
  - It sets `server.ssl.bundle-reload.interval=PT1S` and `server.ssl.bundle-reload.initial-delay=PT1S`.

  The test has these cases:
  1. **Keystore rotation:** Replace the keystore with a new certificate, and move the file modification time forward. Then open fresh TLS connections until the server presents the new serial number, with a limit of 15 seconds. Each connection sends `Connection: close` and uses a new `SSLContext`, so the client cannot reuse an old session.
  2. **Truststore rotation:** Make a client certificate from a new authority. Check that the handshake fails. Add the authority to the truststore, and check that a handshake succeeds within the time limit.
  3. **Failed reload:** Write bytes that are not a keystore, and check that the server continues to present the current certificate. Then write a valid keystore, and check that the server presents the new certificate.
  4. **TLS policy after a reload:** After a reload, check that a TLSv1.1-only client fails and a TLSv1.3 client connects.

  The test checks the certificate only during the TLS handshake. Thus, it does not depend on HTTP status codes or on Xform access control.
- **Message processing after a reload:** No automated test covers the spec scenario "Message processed after a reload". The Newman tests in CI cover message processing against the dev environment, but they do not rotate a certificate. In `TlsCertHotReloadTests`, an HTTP request after each reload shows only that the listener still answers HTTP. A loopback SOAP call (`x-loopback: true`) cannot run in a surefire test. In loopback mode, `HubController` takes the response message from the AspectJ `PipelineAdvice`. Surefire runs without the `aspectjweaver` javaagent, so the advice is null and the service returns HTTP 500. The test had access control and a pipeline from a copy of `docs/quickstart/configuration`, so access control was not the cause.
- **Checkstyle:** It checks only `src/main` (no `includeTestSourceDirectory`). The new scheduler class is short and has one method, so it stays within the complexity and length limits.

### Sequence: scheduled reload

The inbound and outbound message flow does not change: Controller → `XformRouter` → `DataXformService` → `PipelineRunnerService` → pipes, with loopback and reversed response pipes as before. The reload runs on a separate scheduler thread and affects only new TLS handshakes.

```
Scheduler thread                ServerSslBundleReloader        SslBundleRegistry / Tomcat
      |  every interval                    |                              |
      |-- reloadIfChanged() -------------->|                              |
      |                                    |-- stat keystore+truststore   |
      |                                    |   mtime <= last? -> return   |
      |                                    |-- load BCFKS stores (BCFIPS) |
      |                                    |   on error: log, keep old,   |
      |                                    |   retry next interval        |
      |                                    |-- updateBundle(name, new) -->|
      |                                    |                              |-- rebuild SSLContext
      |                                    |                              |   for the connector
      |<-----------------------------------|                              |
                                                                          |
Client --- new TLS handshake ------------------------------------------->| presents new cert
Client --- existing keep-alive connection ------------------------------>| keeps old session
       --- SOAP/FHIR request -> Controller -> XformRouter -> ... (unchanged, incl. x-loopback)
```

### Other constraints

- **AspectJ:** The scheduler has no `@CaptureXformAdvice` and no new advice. The `aspectjweaver` and `spring-instrument` javaagents do not change.
- **Repository backends:** The file and DynamoDB repositories do not change. `SPRING_DATABASE=migrate` is not affected.
- **Error handling:** A failed reload never stops the service (spec requirement "A failed reload keeps the current certificate"). The reloader catches `Exception` and `ServiceConfigurationError`. The scheduler catches all other exceptions.

## Risks / Trade-offs

- [More startup errors appear after D1] → Run `contextLoads` first, before the other tasks. `TrustController` and `AccessController` also have `@Lazy(false)`. With 3.8.0 they already started in Xform. With 3.11, `TrustController` also needs `ServerSslBundleReloader`, which needs `SslBundleRegistry` and `SslBundles`. Spring Boot always supplies these beans. If a new error appears, record it in this design before the fix.
- [Reload selects a different key, or no key, because `key.alias` is not set] → Test D6 case 1 uses an alias that is not `tomcat` and no `key.alias`. Fallback: an optional alias property.
- [Partly written keystore on EFS] → The reloader does not record the modification time after a failure, so it tries again at each interval. The failure logs an error at each interval until a valid file is present. This is acceptable, because operators need to see the problem. Recommend that operators write a temporary file and rename it over the old file.
- [Trust behavior changes after D4] → The trust manager does not change. The izgw-core `sslImplementationConnectorCustomizer` bean continues to set `SSLImplementation`, so the connector keeps `RevocationTrustManager` with no checker. `contextLoads` and the Newman tests in CI confirm it. If a later izgw-core release removes that bean, Tomcat uses the standard JSSE trust manager with the same truststore. That trust manager also does no OCSP checks.
- [A rotated file with an older modification time is not detected] → `ServerSslBundleReloader` compares `max(keystore mtime, truststore mtime)` with one recorded value, and it reloads only when that value increases. A new file that keeps an older timestamp is not detected. Examples are `cp -p`, `rsync -a`, `tar -x`, or a writer host with a slow clock. This includes a truststore that is older than the current keystore. A normal write sets the current time, so the normal rotation works. In the default configuration, the keystore and the truststore are the same file. The client store loader (`KeyStoreLoader.isOutOfDate()`) has the same limitation. Mitigation: the rotation docs (task 4.8) tell operators not to keep the original timestamps. A separate izgw-core ticket (IGDD-3898) will change detection to per-file inequality. This change does not fork the reloader.
- [izgw-core 3.11.0-SNAPSHOT is not a release] → The pom must point to a released version before a release branch. This is a release task, not a design problem.
- [The 10-second polling uses file-system calls on EFS] → Two `stat` calls each 10 seconds have a very small cost. The izgw-hub uses the same interval.

## Migration Plan

1. Deploy the new image. Deployments need no change to env vars, mounts, or store files.
2. To rotate a certificate, write the new keystore to the same path on EFS. The HTTPS listener presents it within about 10 seconds. The log shows `Reloaded SSL bundle xform-server after keystore/truststore change`.
3. Rollback: Deploy the previous image. The previous image needs a restart to load a rotated keystore, as before.

## Open Questions

- Does any production keystore hold more than one private key entry? If yes, Tomcat selects a key in the same way as today, because no alias is set now or after this change. Ask operations before the release. If the answer is yes, set the optional alias property from D2. This does not change the specs or the tasks.
