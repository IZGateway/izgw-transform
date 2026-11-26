# Proposal

## Why

The Xform Service cannot use izgw-core versions after 3.8.0. With izgw-core 3.11.0-SNAPSHOT, the Spring context does not start. The error is `No qualifying bean of type 'ICertificateStatusService<ICertificateStatus>'` for the bean `revocationChecker` (IGDD-3686). Since izgw-core 3.9.0, `RevocationChecker` has `@Lazy(false)`. The Xform Service scans `gov.cdc.izgateway.security` but has no `ICertificateStatusService` bean. In 3.8.0, `spring.main.lazy-initialization: true` hid this fault.

The service must stay current with izgw-core to get its fixes. One fix is the `ArrayIndexOutOfBoundsException` in `TransactionData.isKnownTestPatient` (IGDD-3610). The update also lets the service use TLS certificate hot-reload (IGDD-3582). With hot-reload, the HTTPS listener serves a rotated server keystore without a restart. The Hub already uses this feature. Today, a certificate rotation in Xform requires a restart of the ECS task.

## What Changes

- Update the `izgw-core` dependency in `pom.xml` from 3.8.0 to 3.11.0-SNAPSHOT. Remove the comment "Please leave at 3.8.0 until IGDD-3686 implemented".
- Exclude `gov.cdc.izgateway.security.ocsp.RevocationChecker` from the component scan in `Application`. This change keeps the current revocation behavior (see "Revocation behavior" below).
- Move the server keystore and truststore configuration from the legacy `server.ssl.key-store*` and `server.ssl.trust-store*` properties to a named SSL bundle (`spring.ssl.bundle.jks.<name>`). Set `server.ssl.bundle` to that name. Move `enabled-protocols` and `ciphers` into the bundle `options`, because Tomcat ignores the `server.ssl.*` values when a bundle is in use.
- Keep the environment variables `XFORM_CRYPTO_STORE_KEY_TOMCAT_SERVER_FILE`, `XFORM_CRYPTO_STORE_TRUST_TOMCAT_SERVER_FILE`, `COMMON_PASS`, and `SSL_SHARE`. Existing deployments do not need changes to the environment.
- Add a scheduled component that calls izgw-core `ServerSslBundleReloader.reloadIfChanged()` at a configurable interval. The model is `ServerSslBundleReloadScheduler` in izgw-hub.
- Remove the legacy reload path that the Hub removed in IGDD-3582: `Application.reloadSsl()`, the static `protocol` field, and the `reloadConnectorCustomizer` bean with its `SSLImplementation` override. Nothing in `src` calls `reloadSsl()`. The design will confirm whether the `SSLImplementation` override is still necessary.
- Add a test that rotates the server keystore on disk and shows that a new TLS handshake gets the new certificate without a restart. The model is `TlsCertHotReloadTests` in izgw-hub.

### Revocation behavior (non-goal)

The `RevocationChecker` javadoc states that a null checker makes the server skip OCSP checks with no error. In 3.8.0, Spring never created the bean in the Xform Service. Thus, the service does no OCSP revocation checks for client certificates today. If we exclude the bean, this behavior stays the same. If we add an `ICertificateStatusService` bean, OCSP checks start for all inbound mTLS clients. That is a new security feature with its own storage and network requirements. It is out of scope for this change. A separate ticket can add it.

## Capabilities

### New Capabilities

- `server-tls-certificate-reload`: The HTTPS listener loads its server keystore and truststore from a named SSL bundle. The listener detects changes to those files on disk and serves the new certificate on new connections without a restart.

### Modified Capabilities

None. The izgw-core update and the startup fix do not change spec-level behavior.

## Impact

- **Code:** `pom.xml`, `Application.java` (component scan, removal of the legacy reload code), a new scheduler class, and new test classes. The test classes include a keystore factory for the test, as in izgw-hub `TlsTestKeystoreFactory`.
- **Configuration:** `src/main/resources/application.yml` (`server.ssl`, new `spring.ssl.bundle.jks.*`, new `server.ssl.bundle-reload.interval` and `server.ssl.bundle-reload.initial-delay` properties). Update `docs/CONFIGURATION_REFERENCE.md` with the new properties. `docs/QUICK_START.md` does not change, because the environment variables and the local run command stay the same.
- **Dependencies:** izgw-core 3.11.0-SNAPSHOT. Before release, change it to a released izgw-core version. The parent `izgw-bom` 1.20.0-SNAPSHOT uses Spring Boot 4.2.0. The SSL bundle work must use the Spring Boot 4 APIs.
- **Message paths:** No change. Inbound SOAP/HL7 v2 (`IISHubService`, `IISService`) and FHIR paths, and outbound `izghub` and `iis` paths, work as before. Only the server certificate that the HTTPS listener presents can change at runtime.
- **Outbound client TLS:** No change. `client.ssl.*` and `ClientTlsSupport` keep their own reload logic.
- **Configuration model and storage:** No change to `Organization`, `Pipeline`, `Solution`, `Operation`, `Precondition`, or the other entities. The file and DynamoDB repositories do not change. `SPRING_DATABASE=migrate` is not affected.
- **Downstream Hub and IIS consumers:** No change. Existing organization transformation configurations do not change.
- **Risks:**
  - Spring stops at the first bean that it cannot create. More startup errors can appear after the `RevocationChecker` fix. For example, `TrustController` and `AccessController` in the scanned `gov.cdc.izgateway.security` package also have `@Lazy(false)`.
  - The global `spring.main.lazy-initialization: true` can stop a `@Scheduled` component from running. The design must make sure that the scheduler starts.
  - Tomcat reload can fail with no error if the key alias is not set. The Hub had this problem in IGDD-3582. The design must make sure that the bundle selects the correct key.
  - The local `../izgw-core` checkout is at 3.10.0-SNAPSHOT, not 3.11.0-SNAPSHOT. The design must check the 3.11.0-SNAPSHOT jar for any difference.
