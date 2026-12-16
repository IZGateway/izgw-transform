# CLAUDE.md

This is the single instruction file for AI coding agents (Claude Code and GitHub Copilot) in this repository. `.github/copilot-instructions.md` is an exact copy, kept for Copilot clients that do not read `CLAUDE.md`. Edit only the root `CLAUDE.md` (never the copy), then run `cp CLAUDE.md .github/copilot-instructions.md`. A CI check fails the pull request if the two differ.

`izgw-transform` (artifact `gov.cdc.izgateway:xform`) is the IZ Gateway Transformation Service. It is a Java 21 / Maven Spring Boot app that receives HL7 V2 immunization messages over SOAP (and FHIR queries over REST), runs configurable per-organization transformation pipelines on them, and forwards them to the IZ Gateway Hub or an IIS. It is built on Spring Boot 4 / Spring Framework 7, Apache Camel 4, HAPI V2 (`hapi-structures-v251`), `izgw-core` and `v2tofhir`. Framework versions come from the `izgw-bom` parent; `pom.xml` has the current versions.

## Rules

- **Git:** work on a feature branch off `develop`, named after the Jira ticket (e.g. `IGDD-3686`). Commit messages look like `IGDD-3686: Update izgw-core SNAPSHOT version`. Don't add `Co-Authored-By` trailers (`openspec/config.yaml`). Commit only when asked. Never push to `develop`; changes reach it through PRs.
- **Releases** run only through the **Release - Standard** / **Release - Hotfix** GitHub Actions (`release.yml`, `hotfix.yml` → `_release_common.yml`). They refuse to run while the `izgw-bom` parent is a SNAPSHOT. They write `RELEASE_NOTES.md`, so don't edit it by hand.
- **Dependencies:** prefer versions managed by `izgw-bom`. A version this project owns goes in a `<properties>` entry, not an inline `<version>`, so the nightly Security Updates workflow can bump it (patch and minor only). `automation-exclusions.txt` lists artifacts that workflow must not touch (`gov.cdc.izgw:*`, BC-FIPS).
- **`dependency-suppression.xml`:** don't add an entry without a justification (CVE, why it doesn't apply, ticket).
- **FIPS only:** crypto goes through Bouncy Castle FIPS (`Application.initialize()` installs it with `approved_only=true`). Keystores are BCFKS with provider `BCFIPS`. Don't use JKS/PKCS12 or plain JCE providers.
- **Test data must be synthetic.** Never commit real PHI in `testing/`, `docs/quickstart/`, or test resources.
- **Logging:** use Lombok `@Slf4j`. The main code has no `System.out`.
- **OpenSpec:** This repo requires the OpenSpec CLI **2.0.0 or later**. The `openspec-*` skills drive the workflow. OpenSpec installs them globally on each machine (for Claude Code, in `~/.claude/skills/`), and this repo does not contain them. Use them only when asked. Before any OpenSpec work, run `openspec --version`. If the command is missing, the version is below 2.0.0, or the `openspec-*` skills are not available, stop and tell the user to upgrade (`npm install -g @fission-ai/openspec@latest`, then `openspec update` in this repo). Before changing behavior covered by `openspec/specs/` (FHIR immunization query, patient `$match`, searchset filtering, capability statement, API docs), read that spec and keep the code consistent with it. The tech-stack versions in `openspec/config.yaml` are out of date; `pom.xml` and `izgw-bom` are the source of truth.

## Commands

```bash
mvn clean package                                  # compile + unit tests + fat jar (no Docker)
mvn clean install -DskipDependencyCheck=true       # also builds the izgw-transform Docker image (install phase); needs Docker
mvn test                                           # all tests
mvn test -Dtest=Hl7V2SetTests                      # single test class
mvn test -Dtest='FhirControllerTests#methodName'   # single test method
mvn site -DskipTests -DskipDependencyCheck=true    # reports into target/site; run as a separate invocation after a build, without clean
mvn org.owasp:dependency-check-maven:check         # OWASP check, fails on CVSS >= 7
```

- **GitHub Packages:** the `izgw-bom` parent, `izgw-core` and `v2tofhir` come from GitHub Packages. `~/.m2/settings.xml` needs a `read:packages` token for the server ids `github-bom`, `github-core` and `v2tofhir` (these match `pom.xml` and CI). `docs/MAVEN_GITHUB_PACKAGES.md` still shows the old ids `github`/`v2tofhir`. If the parent can't be resolved, the build can't start; stop and tell the user.
- `mvnw` is present but there is no `.mvn/wrapper/` directory, so use a local `mvn`. CI uses Maven 3.9.0 and Temurin 21, and runs `mvn -B -U clean install` (`-U` picks up newer SNAPSHOTs).
- **OWASP:** `dependency-check-maven:check` is bound to `verify`, so `install` runs it unless you pass `-DskipDependencyCheck=true`. It is very slow without an NVD API key. CI skips it in the build and runs the Dependency-Check GitHub Action against the jar instead.
- **Tests need no setup beyond the build.** Surefire sets `SSL_SHARE=target`, `XFORM_INIT=true`, `COMMON_PASS` (from the `xform.testing.common.pass` property) and the keystore paths. With `XFORM_INIT=true`, `CertificateBootstrapService` (registered in `META-INF/spring.factories`) generates self-signed BCFKS stores and a client cert in `target/` before Spring starts.
- Surefire uses its default includes: classes ending in `Test` and in `Tests` both run (both names are used here). `XformApplicationTests` and `TlsCertHotReloadTests` start the full Spring context; the operation/precondition tests are plain JUnit 5.
- **Checkstyle** (`ai-checkstyle.xml`) runs at `validate`. Every rule is severity `warning` and `ai-checkstyle-suppressions.xml` suppresses all of `src/main/java`, so it doesn't fail the build as configured (`openspec/config.yaml` says it does; it doesn't).
- **Javadoc:** the site's javadoc report has `failOnError=true`, so broken javadoc fails `mvn site`.

### Running locally

Build with `mvn clean package`, then follow `docs/QUICK_START.md`. The app needs both javaagents from `docker/data/lib/` (AspectJ load-time weaving), `-DSSL_SHARE=./target` (the stores the test run generated), `-DXFORM_CONFIGURATIONS_DIRECTORY=./docs/quickstart/configuration`, and `-DCOMMON_PASS` set to the test password. It serves HTTPS on port 444 (`XFORM_SERVER_PORT`). Callers identify themselves with a client certificate; locally, use `target/self_signed_unit_tests.crt`/`.key`. Swagger UI is at `/swagger/ui.html`. To transform a SOAP request without forwarding it, send the header `x-loopback: true`. Docker: `docs/QUICK_START_DOCKER.md`, `docs/RUNNING_IN_DOCKER.md`, `docker-compose.yml`. All configuration properties and env vars: `docs/CONFIGURATION_REFERENCE.md`.

## Architecture

Packages are under `gov.cdc.izgateway.xform`. `Application`'s `@ComponentScan` also pulls in `izgw-core` packages (`soap.net`, `configuration`, `security`, `service.impl`). It excludes `RevocationChecker` on purpose (see the comment there).

**SOAP request flow:**
1. `endpoints/hub/HubController` (`/IISHubService`, Hub WSDL) or `IISController` (`/IISService`, CDC IIS WSDL) builds an `IZGXformContext`. It wraps a `ServiceContext` that holds the organization (looked up from the client certificate CN), the inbound/outbound endpoint, the direction, and the parsed request/response messages.
2. The controller sends the context to a Camel `direct:` route defined in `camel/routers/XformRouter` (URIs are in `camel/constants/EndpointUris`). Each route is: `DataXformService` (request) → producer → `DataXformService` (response).
3. The producers are custom Camel components: `camel/producers/hub` (`izghub:`, sends through `HubMessageSender` over mTLS) and `camel/producers/iis` (`iis:`). They store the response and set the direction to `RESPONSE`.
4. With `x-loopback: true`, the route `direct:izghubLoopbackPipeline` only transforms and returns the result.

**Pipelines:** `PipelineRunnerService` finds the `Pipeline` by organization + inbound + outbound endpoint (`configuration/XformConfig`). For each `Pipe`, if all the pipe's preconditions pass, it runs the pipe's `Solution`: `requestOperations` or `responseOperations`, each a `SolutionOperation` with its own preconditions. **On the response, pipes run in reverse order.**

**Operations and preconditions** are polymorphic JSON. The `method` property is the discriminator, registered with `@JsonSubTypes` in `operations/Operation.java` and `preconditions/Precondition.java`. A new type that isn't registered there won't deserialize from configuration. The registered classes (`Copy`, `Set`, `Mapper`, `RegexReplace`, `SaveState`, `Equals`, `Exists`, …) delegate to the `Hl7v2*` implementations.

**FHIR:** `endpoints/fhir/FhirController` (`/fhir/{destinationId}/…`: search, `Patient/$match`, `metadata`) turns a FHIR query into a V2 QBP (Z34/Z44) using `v2tofhir` `QBPUtils`. It calls `HubController` directly, then converts the RSP back to a FHIR `Bundle` with `v2tofhir` `MessageParser`. Design notes are in `docs/fhir/`.

**Configuration API:** `api/*ApiController` serves CRUD under `/api/v1/...` (organizations, pipelines, solutions, mappings, access-controls, users, group-role-mappings, …). Lists use cursor paging from `BaseApiController`. DELETE is controlled only by roles: each DELETE endpoint has `@RolesAllowed` (a `*_DELETER` role or `ADMIN`), and `GenericService.delete` also returns 403 if the caller can't access the item's organization. The old `xform.allow-delete-via-api` flag was removed (IGDD-2076) and nothing reads it, though `application.yml`, `docs/CONFIGURATION_REFERENCE.md` and `openspec/config.yaml` still mention it. Don't rely on it.

**Storage:** `SPRING_DATABASE` selects the backend:
- `file` (the default): JSON files under `XFORM_CONFIGURATIONS_DIRECTORY`, default `testing/configuration`.
- `dynamodb`.
- `migrate`: copies the file store into DynamoDB.

The implementations are `repository/file/*` and `repository/dynamodb/*` (plus `dynamodb/migration`). Model changes must work in both backends. See `docs/APPLICATION_CONFIGURATION_STORAGE.md`.

**Security:** mTLS client certificates are checked by `security/AccessControlValve`, and endpoints are guarded with `@RolesAllowed` using `security/Roles`. JWT is also supported (`jwt.provider`: shared-secret or JWK set URI). `ServerSslBundleReloadScheduler` reloads the server TLS bundle by polling file modification times.

**Observability:** `aspects/xformadvice` (`XformAdviceAspect`, `@CaptureXformAdvice`) is woven at load time (`META-INF/aop.xml`). Without the `aspectjweaver` and `spring-instrument` javaagents nothing is captured. `docker/fatjar-run.sh` and `docs/QUICK_START.md` hard-code those jar filenames.

**Shadowed `izgw-core` classes:** `src/main/java/gov/cdc/izgateway/soap/` redeclares `SoapMessage` and `SoapMessageWriter`, which also exist in `izgw-core`. The local copies take precedence. Check both when changing SOAP serialization.

**Docker:** the base image is `ghcr.io/izgateway/alpine-node-openssl-fips`, with OpenJDK 21 JRE, Filebeat/Metricbeat and `tini`. It exposes 444 (HTTPS), 9082 (`server.local-port`) and 8000 (debug). The BC-FIPS jars are copied from `docker/data/lib/bcfips/`; when `izgw-bom` changes a BC-FIPS version, update those jars too.

**CI** (`.github/workflows/maven.yml`, on PRs and pushes to `develop` plus a weekday schedule) runs the build, Dependency-Check, the site publish, an image push, a dev deploy and Newman tests (`testing/scripts/TS_Integration_Test.postman_collection.json`). Update that collection when an API changes.
