# IZ Gateway Transformation Service 0.25.0

Released 2026-12-07.

- ci: install newman (same change as PR #298) (5ee0d2790)
- chore: Update dependency suppression for swagger (be40adc2d)
- chore: Update izgw-bom and v2tofhir to release versions (2c524a75a)
- chore: Bump izgw-bom and v2tofhir to next snapshots (94af57323)
- chore: bump version to 0.25.0-SNAPSHOT (f2fffc6d3)

# IZ Gateway Transformation Service 0.24.0

Released 2026-11-03.

- IGDD-3562 Suppress marker names in JSON logs ([#292](https://github.com/IZGateway/izgw-transform/pull/292))
- fix: Add AIRA too patient given name for FHIR  test because of C&K ([#291](https://github.com/IZGateway/izgw-transform/pull/291))

# IZ Gateway Transformation Service 0.23.0

Released 2026-09-30.

- IGDD-2353: Migrate izgw-transform to Spring Boot 4 / Framework 7 / Tomcat 11 ([#290](https://github.com/IZGateway/izgw-transform/pull/290))

# IZ Gateway Transformation Service 0.22.1

Released 2026-09-09.

- chore: Bump izgw-core, izgw-bom, and v2tofhir dependencies for release ([#289](https://github.com/IZGateway/izgw-transform/pull/289))
- Postman - add organization override for FHIR tests ([#288](https://github.com/IZGateway/izgw-transform/pull/288))
- chore(deps): bump actions/setup-java from 5 to 6 ([#286](https://github.com/IZGateway/izgw-transform/pull/286))
- Add tests for ImmunizationRecommendation ([#284](https://github.com/IZGateway/izgw-transform/pull/284))

# IZ Gateway Transformation Service 0.22.0

Released 2026-08-26.

- chore: bump izgw-bom, izgw-core, and v2tofhir to latest releases ([#285](https://github.com/IZGateway/izgw-transform/pull/285))
- IGDD-3285 - FHIR searchset: label joins as include, return only what the caller asked for ([#283](https://github.com/IZGateway/izgw-transform/pull/283))
- chore: Update OpenSpec skills to 1.8.0 ([#282](https://github.com/IZGateway/izgw-transform/pull/282))

# IZ Gateway Transformation Service 0.21.0

Released 2026-08-04.

- chore: Update dependencies to released versions (izgw-bom, izgw-core,v2tofhir) in preparation for release ([#280](https://github.com/IZGateway/izgw-transform/pull/280))
- IGDD-3172 - FHIR CapabilityStatement at /fhir/{destinationId}/metadata ([#279](https://github.com/IZGateway/izgw-transform/pull/279))
- fix: Add COMPUTERNAME env set in release so that the /build.txt shows ([#274](https://github.com/IZGateway/izgw-transform/pull/274))

# IZ Gateway Transformation Service 0.20.1

Released 2026-07-10.

- fix: restore logging broken by logback 1.5.37 <if> removal ([#273](https://github.com/IZGateway/izgw-transform/pull/273))

# IZ Gateway Transformation Service 0.20.0

Released 2026-07-07.

- chore: Bump izgw-bom, izgw-core, and v2tofhir ([#272](https://github.com/IZGateway/izgw-transform/pull/272))
- chore(deps): bump actions/checkout from 6 to 7 ([#269](https://github.com/IZGateway/izgw-transform/pull/269))
- IGDD-3057 - allow subject alias for patient in FHIR Immunization queries ([#270](https://github.com/IZGateway/izgw-transform/pull/270))
- ci: pin Docker actions to commit SHAs for supply-chain security ([#268](https://github.com/IZGateway/izgw-transform/pull/268))

# IZ Gateway Transformation Service 0.19.1

Released 2026-06-17.

- chore: Bump izgw-bom (0f0555afe)
- chore: Bump izgw-bom (81725a673)
- chore: prepare release 0.19.1 (497fb4a09)
- docs: update RELEASE_NOTES.md for release 0.19.1 (a98b8a83d)
- chore: Don't prepbump release version in pom.xml (41489996b)
- chore: Hotfix release 0.19.1 (2ba5054bf)

# IZ Gateway Transformation Service 0.19.0

Released 2026-06-03.

- fix: Path for Owasp scan in release process ([#267](https://github.com/IZGateway/izgw-transform/pull/267))
- fix: add latest tag back into maven.yml for docker images ([#266](https://github.com/IZGateway/izgw-transform/pull/266))
- chore: Update dependencies to non-SNAPSHOT to prepare for release ([#265](https://github.com/IZGateway/izgw-transform/pull/265))
- IGDD-2976 - Swagger UI auto detect ([#264](https://github.com/IZGateway/izgw-transform/pull/264))
- IGDD-2398 - feat(ci): Setup release automation GitHub Workflows for Xform Service ([#253](https://github.com/IZGateway/izgw-transform/pull/253))
- openspec: Setup in Xform Service ([#263](https://github.com/IZGateway/izgw-transform/pull/263))
- ci: upgrade GitHub Actions to Node.js 24 and add Dependabot config ([#257](https://github.com/IZGateway/izgw-transform/pull/257))
- Sync 0.18.2 hot fix release back to develop ([#261](https://github.com/IZGateway/izgw-transform/pull/261))
- Sync release notes for 0.18.0 to develop ([#248](https://github.com/IZGateway/izgw-transform/pull/248))

# IZ Gateway Transformation Service 0.18.2

- Dependency updates and Docker Base Image update

# IZ Gateway Transformation Service 0.18.1

- IGDD-2881 CVE-2026-4890 - dnsmasq
- IGDD-2883 CVE-2026-2291 - dnsmasq
- IGDD-2884 CVE-2026-4892 - dnsmasq
- IGDD-2894 CVE-2025-14819 - curl
- IGDD-2895 CVE-2026-3783 - curl
- IGDD-2896 CVE-2025-14017 - curl
- IGDD-2897 CVE-2026-1965 - curl
- IGDD-2898 CVE-2025-14524 - curl
- IGDD-2900 CVE-2026-3784 - curl
- IGDD-2906 CVE-2026-43512 - org.apache.tomcat.embed:tomcat-embed-core
- IGDD-2907 CVE-2026-42498 - org.apache.tomcat.embed:tomcat-embed-core
- IGDD-2908 CVE-2026-41284 - org.apache.tomcat.embed:tomcat-embed-core
- IGDD-2909 CVE-2026-43513 - org.apache.tomcat.embed:tomcat-embed-core
- IGDD-2910 CVE-2026-41293 - org.apache.tomcat.embed:tomcat-embed-core
- IGDD-2915 Multiple tomcat CVEs
- IGDD-2926 CVE-2026-43514 - org.apache.tomcat.embed:tomcat-embed-core
- IGDD-2927 CVE-2026-43515 - org.apache.tomcat.embed:tomcat-embed-core

# IZ Gateway Transformation Service 0.18.0

- IGDD-2394 IZG Core: set up release automation
- IGDD-2693 Research automated dependency update failure in izgw-bom
- IGDD-2530 Update precondition logging to provide more details
- IGDD-2100 Fix build warnings during compilation phase due to Lombok expectations
- IGDD-2839 Specify swagger version 

# IZ Gateway Transformation Service 0.17.2

- Dependency updates and base Docker image update

# IZ Gateway Transformation Service 0.17.1

- Dependency updates and base Docker image update

# IZ Gateway Transformation Service 0.17.0

- IGDD-2629 ca.uhn.hapi.fhir:org.hl7.fhir.convertors version bump
- IGDD-2635 org.springframework.security:spring-security-web version bump
- IGDD-2660 bind version bump in base image
- IGDD-2661 libpng version bump in base image

# IZ Gateway Transformation Service 0.16.0

- IGDD-1952 - Add postman test to verify Environment on health check
- IGDD-2015 - Make check of username from JWT case-insensitive
- IGDD-2420 - Address missing comments causing javadoc failures
- IGDD-2572 - Bump verison of com.fasterxml.jackson.core:jackson-core

# IZ Gateway Transformation Service 0.15.0

- IGDD-2413 IZG Hub logging issue when credentials are incorrect.
- IGDD-2487 CVE-2025-69420 - openssl/openssl, openssl/openssl and 2 more
- IGDD-2505 CVE-2026-21932 - openjdk21

# IZ Gateway Transformation Service 0.14.1

- Maintenance release to create build from latest IZG Base Image
- IGDD-2462 - izgw-bom bump to 1.2.0 (bump logback)

# IZ Gateway Transformation Service 0.14.0
IGDD-1664 - Xform: Refactor AccessControlService
IGDD-1665 - Xform: Refactor EndpointStatusRepository and EndpointStatus
IGDD-2025 - Xform Service - Solution data integrity re: pipelines
IGDD-2068 - Xform Service - Address performance of IISHubServicer and IISService endpoints
IGDD-2076 - Xform Service - Remove XFORM_ALLOW_DELETE_VIA_API flag
IGDD-2094 - In V2 to FHIR, Provenance resources contain duplicate quotations
IGDD-2105 - CI/CD pipeline updated based on results of tech-debt sprint for IZ Gateway Core
IGDD-2106 - CI/CD pipeline updated based on tech-debt spring for IZ Gateway Transformation Service
IGDD-2107 - CI/CD pipeline will produce code quality report(s) for IZ Gateway V2 to FHIR Library
IGDD-2127 - Xform Service - Logs reset (HTTP DELETE to /rest/logs) no longer works
IGDD-2294 - XFORM: Integrate izgw-bom to XFORM Service
IGDD-2416 - Netty version bump

# IZ Gateway Transformation Service 0.13.1
Maintenance release to deploy updated Docker image with IZG Base Image updates
IGDD-2311 - CVE-2025-64118 - tar packaged with npm in base image
IGDD-2372 - Multiple CVEs - libpng
IGDD-2374 - Multiple CVE - golang.org/x/crypto
IGDD-2375 - CVE-2025-64756 - glob, glob
IGDD-2376 - CVE-2025-49014 - jq

# IZ Gateway Transformation Service 0.13.0
IGDD-2298 Update tomcat, bc-fips, and logback-core versions

# IZ Gateway Transformation Service 0.12.0
IGDD-2226 Update GitHub Action to properly tag image pushed to APHL during release
IGDD-2216 Update IZG Hub and Xform Service Docker containers to shutdown if there is a failure of any services
IGDD-2052 Updated secret setting code to base64 decode the secret

# IZ Gateway Transformation Service 0.11.0
IGDD-2181 Update Github Actions to push Docker Images to new APHL environment
IGDD-2184 Update versions of netty, spring-core, and bc-fips

# IZ Gateway Transformation Service 0.10.0
- IGDD-2171 Bump spring version for tomcat cve. Update for next release version
- IGDD-2171 Update GSON and Camel to later versions
- IGDD-2157 Update GitHub Action to deploy in multiple regions
- IGDD-2046 Adding initialization capability for creating self-signed certs and re-initializing DynamoDB

# IZ Gateway Transformation Service 0.9.1
* IGDD-2155 Rebuild using latest base image to resolve CVE-2025-50106 and CVE-2025-30749

# IZ Gateway Transformation Service 0.9.0
* IGDD-2045 LogController now extends LogControllerBase from izgw-core, reduce duplicate code
* IGDD-2063 Add Dependency Checker to GitHub Action
* IGDD-2085 Update bcfips to 2.1.0
* IGDD-2043 Update so that calls to /api/v1/operations and /api/v1/preconditions endpoints properly log details on the user making the call
* IGDD-2016 Make Organizations in the Transformation Service “Organization Aware” like other objects, meaning that a user will only have access to read or update Organizations assigned to their user
* IGDD-2024 Operation execution in Solution now respects order

# IZ Gateway Transformation Service 0.8.1
* IGDD-2092 Bump Spring Framework version to 3.4.7

# IZ Gateway Transformation Service 0.8.0
* IGDD-1991 - API calls to CREATE objects generates and saves UUIDv4 for ID instead of accepted ID submitted by @austinmoody in #144
* Hotfix 0.7.1 rebase by @austinmoody in #148
* IGDD-1407 testing the transformation by @keithboone in #149
* IGDD-1889 update FHIR to V2 based on pilot testing by @keithboone in #150
* IGDD-1407 testing the transformation by @keithboone in #152
* IGDD-1891 - Add DynamoDB storage and migration by @austinmoody in #155
* IGDD-2031 - bcfips update by @austinmoody in #156

# IZ Gateway Transformation Service 0.7.1
* IGDD-2010 - Adding new endpoint /healthy and allowing new role of 'any' to allow public access for infrastructure health checks (https://github.com/IZGateway/izgw-transform/pull/142)
* IGDD-2009 - Adding new class to access server trust store for infrastructure certificate validatation (https://github.com/IZGateway/izgw-core/pull/31)

# IZ Gateway Transformation Service 0.7.0
* IGDD-1958 - Remove unused and unnecessary precondition-fields.json configuration file by (#126)
* IGDD-1955 - Add Group/Role Mapping API endpoings (#127)
* IGDD-1954 / IGDD-1953 - Access Control and User API (#130)
* IGDD-1930 add $convert operation for testing v2to fhir (#131)
* IGDD-1971 Verify roles when creating or updating group mappings (#133)
* IGDD-1889 Update fhir to v2 query based on pilot testing feedback (#134)
* IGDD-1994 access control for objects that are associated with organizations (#135)
* IGDD-1933 - Postman updates for Okta JWT integration (#136)
* IGDD-1863 - hapi update in v2tofhir, part of v2tofhir library included in Xform Service (IZGateway/v2tofhir#6)

# IZ Gateway Transformation Service 0.6.1
* Update pom.xml to remove specifying Spring versions for different dependencies now that 3.4.4 starter covers scenarios.
* Update pom.xml to remove individual dependencies that are already being pulled in by parent.
* Update pom.xml to bump up openapi version to be compatible with Spring 6.4.4 change.
* Update Postman tests to add check for Swagger.
* Bump up to hotfix version 0.6.1. Add configuration to make updating Camel versions easier.
* Bump up camel version.

# IZ Gateway Transformation Service 0.6.0
* Connectathon fixes by @keithboone in #114
* Adding user and access control for Keith. by @pcahillai in #116
* IGDD-1945 Bumping spring boot version to 3.4.3 to address the CVE. by @pcahillai in #118
* FHIR changes based on demo environment needs by @pcahillai in #120

# IZ Gateway Transformation Service 0.5.0
* Fixing test script typo for Release 0.4.0 by @pcahillai in #108
* IGDD-1906 - Update TS_TC_08 Postman tests so that AIRA is in the names. by @austinmoody in #111
* IGDD-1655 solution api verification by @austinmoody in #112
* IGDD-1654 pipeline api verification by @austinmoody in #113
* Merging Release 0.5.0 branch into main by @pcahillai in #117

# IZ Gateway Transformation Service 0.4.0
* IGDD-1775 documentation for selfhosted by @pcahillai in #95
* IGDD-1718 - Update GitHub action for new Xform Service ECS Cluster by @austinmoody in #96
* IGDD-1711 add authorization improvements including JWT support. by @pcahillai in #97
* Add user for Xform Console to default configuration. by @austinmoody in #98
* IGDD-1725 Adding logging for API calls. by @pcahillai in #100
* IGDD-1864 Adding read (for single record via ID), create, update, delete for ma… by @pcahillai in #101
* IGDD-1778 FHIR tests for postman by @pcahillai in #102
* Connectathon fixes by @keithboone in #104
* IGDD-1417 - Changes for updated JWT validation in izgw-core 2.1.8 by @austinmoody in #105
* IGDD-1868 Xform Service - Added improvements to run locally with docker by @pcahillai in #103
* Update pom.xml to remediate CVE-2024-12798, CVE-2024-38820, CVE-2024-12801 by @austinmoody in #106
* Update maven.yml to not push latest tag to APHL by @austinmoody in #107
* Merging Release 0.4.0 branch to main by @pcahillai in #109

# IZ Gateway Transformation Service 0.4.0
* IGDD-1697 pipeline improvements by @pcahillai in #62
* Changing version logic. by @pcahillai in #63
* Removing notes from the readme that are not needed any longer. by @pcahillai in #64
* IGDD-1531 - API additions for preconditions by @austinmoody in #67
* IGDD-1535 enable fhir query by @keithboone in #68
* IGDD-1706 - Xform CVE remediation by @austinmoody in #73
* Update push.yml to use proper GitHub credentials in Maven settings.xml by @austinmoody in #74
* Changing the workflow file to align with team standards by @pcahillai in #76
* IGDD-1716_Update_Docker_Missing_Elastic_Env_Var by @austinmoody in #77
* IGDD-1651 - update docker documentation for keystore by @austinmoody in #78
* IGDD-1717- Rename base configuration entities by @austinmoody in #79
* IGDD-1661 Add_ID_To_Operations by @austinmoody in #80
* IGDD-1763 - Update available fields to work for Operations by @austinmoody in #81
* IGDD-1764 - Add Precondition Advice by @austinmoody in #88
* IGDD-1788 - Setup push of images to APHL on Release by @austinmoody in #89
* IGDD-1770 support for cdc wsdl by @pcahillai in #90
* IGDD-1621 - Standardize naming to Xform by @austinmoody in #91
* Creating a base class for HubController and IISController to reduce duplicate code. by @pcahillai in #92
* Editing the name of test patients so they do not result in Unknown t… by @pcahillai in #93
* Merging Release 0.3.0 branch into main by @pcahillai in #94


