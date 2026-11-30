# Tasks

## 1. izgw-core update and startup fix

- [x] 1.1 In `pom.xml`, set `izgw-core` to `3.11.0-SNAPSHOT` and remove the comment "Please leave at 3.8.0 until IGDD-3686 implemented". Verify that `mvn -q dependency:tree -Dincludes=gov.cdc.izgw:izgw-core -DskipDependencyCheck=true` shows `3.11.0-SNAPSHOT`.
- [x] 1.2 In `Application`, add an `excludeFilters` entry (`FilterType.ASSIGNABLE_TYPE`, `RevocationChecker.class`) to the `@ComponentScan`, with a short comment that refers to IGDD-3686 and the OCSP non-goal (design D1). Verify that `mvn test -Dtest=XformApplicationTests -DskipDependencyCheck=true` passes.
- [x] 1.3 If task 1.2 shows a different bean that Spring cannot create, add the error and the chosen fix to `design.md` (Risks), then apply the fix. Verify that `XformApplicationTests` passes. If no new error occurs, mark this task done with no change.

## 2. Removal of the legacy SSL reload path

- [x] 2.1 In `Application`, remove the static `protocol` field, `reloadSsl()`, the `reloadConnectorCustomizer` bean, `customizeConnector()`, and the unused imports (`SSLImplementation`, `ProtocolHandler`, `AbstractHttp11Protocol`). Keep `tomcatServletWebServerFactory` and the local admin connector (design D4). Verify that `grep -rn -E 'reloadSsl|customizeConnector|SSLImplementation' src/main` finds nothing.
- [x] 2.2 Delete `src/test/java/gov/cdc/izgateway/xform/ApplicationConnectorCustomizerTests.java`. Verify that `mvn test -DskipDependencyCheck=true` compiles and that `XformApplicationTests` passes.

## 3. Named SSL bundle for the server stores

- [x] 3.1 In `src/main/resources/application.yml`, add `spring.ssl.bundle.jks.xform-server` as design D2 describes: `reload-on-update: false` with a comment about EFS, `options.enabled-protocols` and `options.ciphers` moved from `server.ssl`, and `keystore` and `truststore` blocks with the current placeholders, `provider: BCFIPS`, and `type: bcfks`. Do not set `key.alias`. Verify that the placeholders are the same as the ones that this task removes in task 3.2.
- [x] 3.2 In `application.yml`, set `server.ssl.bundle: xform-server`. Remove `server.ssl.key-store*`, `server.ssl.trust-store*`, `server.ssl.enabled-protocols`, and `server.ssl.ciphers`. Keep `server.ssl.enabled` and `server.ssl.client-auth: want`. Verify that `XformApplicationTests` passes.
- [x] 3.3 Add `src/test/java/gov/cdc/izgateway/xform/TlsTestKeystoreFactory.java`, adapted from izgw-hub `TlsTestKeystoreFactory`. It must create a BC-FIPS key pair and a self-signed certificate, build a BCFKS store, add a trusted certificate, and write the store to a file. Add `TlsTestKeystoreFactoryTests` (plain JUnit 5). Verify that `mvn test -Dtest=TlsTestKeystoreFactoryTests -DskipDependencyCheck=true` passes.
- [x] 3.4 Add `src/test/java/gov/cdc/izgateway/xform/TlsCertHotReloadTests.java` as a `@SpringBootTest(webEnvironment = RANDOM_PORT)` with the FIPS setup from `XformApplicationTests`. Add a `@DynamicPropertySource` method that writes the first keystore and truststore to a new temporary directory. The server key alias must not be `tomcat`. The method sets `spring.ssl.bundle.jks.xform-server.*`, `server.local-port=0`, and a 1-second reload interval and initial delay (design D6). Add a helper that opens a fresh TLS connection (new `SSLContext`, `Connection: close`) and returns the server certificate. Add startup tests:
  - The server presents the first certificate.
  - A TLSv1.1-only client fails.
  - A client that offers only a cipher suite outside the configured list fails.
  - A TLSv1.3 client with `TLS_AES_256_GCM_SHA384` connects.

  Verify that `mvn test -Dtest=TlsCertHotReloadTests -DskipDependencyCheck=true` passes.
- [x] 3.5 In `docs/CONFIGURATION_REFERENCE.md`, change the property names for `XFORM_CRYPTO_STORE_KEY_TOMCAT_SERVER_FILE` and `XFORM_CRYPTO_STORE_TRUST_TOMCAT_SERVER_FILE` from `server.ssl.key-store` and `server.ssl.trust-store` to `spring.ssl.bundle.jks.xform-server.keystore.location` and `spring.ssl.bundle.jks.xform-server.truststore.location`. Update the matching detail sections. Verify that each property name in the document is present in `application.yml`.

## 4. Scheduled reload of the server stores

- [x] 4.1 Add `@EnableScheduling` to `Application` (design D3). Verify that `XformApplicationTests` passes.
- [x] 4.2 Add `gov.cdc.izgateway.xform.security.ServerSslBundleReloadScheduler`, adapted from the izgw-hub class. It gets `ServerSslBundleReloader` by constructor and has one `@Scheduled` method with `fixedDelayString = "${server.ssl.bundle-reload.interval:PT10S}"` and `initialDelayString = "${server.ssl.bundle-reload.initial-delay:PT10S}"`. The method catches and logs all exceptions. Add `ServerSslBundleReloadSchedulerTests` (JUnit 5 with a Mockito mock) to show that the method calls `reloadIfChanged()` and does not throw when that call throws. Verify that `mvn test -Dtest=ServerSslBundleReloadSchedulerTests -DskipDependencyCheck=true` passes.
- [x] 4.3 In `TlsCertHotReloadTests`, add the keystore rotation test. Write a keystore with a new certificate (same alias), move the file modification time forward, and poll fresh connections for up to 15 seconds until the new serial number is present. Do not call `/rest/trust` or the reloader directly, so the test proves that the scheduler runs. If the reload selects no key or the wrong key, add an optional `key.alias` property with an empty default (design D2 fallback) and set it in the test. Verify that the test passes.
- [x] 4.4 In `TlsCertHotReloadTests`, add the truststore rotation test. A client certificate from a new authority must fail the handshake first. After that authority is added to the truststore file, the client must connect within 15 seconds. Verify that the test passes.
- [x] 4.5 In `TlsCertHotReloadTests`, add the failed reload test. Write bytes that are not a keystore, then check for several intervals that the server presents the current certificate and that the context stays up. Then write a valid keystore with a new certificate and check that the server presents it within 15 seconds. Verify that the test passes.
- [x] 4.6 In `TlsCertHotReloadTests`, add the policy after reload test: after a reload, a TLSv1.1-only client fails and a TLSv1.3 client connects. Add the no-change test: with no file change for at least three intervals, the server presents the same certificate, and the captured output (`OutputCaptureExtension`) has no `Reloaded SSL bundle` line. Verify that the tests pass.
- [x] 4.7 In `TlsCertHotReloadTests`, after a rotation, send a SOAP `submitSingleMessage` with header `x-loopback: true` and the test client certificate. Check that the response has the same transformed message as a call before the rotation. If the call needs new access-control or pipeline configuration that the test cannot supply, remove this test and add a sentence to `design.md` (D6) that the Newman tests in CI cover message processing after a reload. Verify that the test passes, or that the `design.md` sentence is present.
- [x] 4.8 In `docs/CONFIGURATION_REFERENCE.md`, add `SERVER_SSL_BUNDLE_RELOAD_INTERVAL` (`server.ssl.bundle-reload.interval`, default `PT10S`) and `SERVER_SSL_BUNDLE_RELOAD_INITIAL_DELAY` (`server.ssl.bundle-reload.initial-delay`, default `PT10S`). Add a short section on certificate rotation: write the new store to the same path, preferably as a temporary file that you rename over the old file. Do not keep the original file timestamps (do not use `cp -p`, `rsync -a`, or `tar -x` without `-m`), because the service does not detect a file with an older modification time. Look for the log line `Reloaded SSL bundle xform-server`. Verify that the property names match the `@Scheduled` placeholders in `ServerSslBundleReloadScheduler`.

## 5. Integration checks

- [x] 5.1 Run `mvn clean package -DskipDependencyCheck=true`. Verify that Checkstyle reports 0 violations and that all tests pass, with `XformApplicationTests` and `TlsCertHotReloadTests` in the same surefire JVM.
- [x] 5.2 The OWASP dependency check is handled separately, outside this change. The findings (`bcpkix-fips` 2.1.9, `bctls-fips` 2.1.20, `opentelemetry-api` 1.68.0) are pinned in `izgw-bom` and occur with izgw-core 3.8.0 too. Verify that `mvn clean package -DskipDependencyCheck=true` passes.
