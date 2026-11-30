# Spec Delta

## Purpose

Lets operators rotate the server certificate and the trusted client certificate authorities of the Xform Service HTTPS listener without a restart of the service.

## ADDED Requirements

### Requirement: Server TLS stores come from the existing deployment settings
The HTTPS listener SHALL load its server keystore and truststore from the locations and password given by the existing environment variables `XFORM_CRYPTO_STORE_KEY_TOMCAT_SERVER_FILE`, `XFORM_CRYPTO_STORE_TRUST_TOMCAT_SERVER_FILE`, `SSL_SHARE`, and `COMMON_PASS`. Existing deployments MUST NOT need new or renamed environment variables.

#### Scenario: Deployment with the current environment variables
- **GIVEN** a deployment that sets only the environment variables that version 0.24 of the service uses
- **WHEN** the service starts
- **THEN** the HTTPS listener presents the certificate from the keystore at `XFORM_CRYPTO_STORE_KEY_TOMCAT_SERVER_FILE`
- **AND** the listener trusts the client certificate authorities in the truststore at `XFORM_CRYPTO_STORE_TRUST_TOMCAT_SERVER_FILE`

#### Scenario: Default store locations
- **GIVEN** a deployment that sets `SSL_SHARE` but does not set the two `XFORM_CRYPTO_STORE_*_TOMCAT_SERVER_FILE` variables
- **WHEN** the service starts
- **THEN** the HTTPS listener loads both stores from `${SSL_SHARE}/awsdev_keystore.bcfks`

### Requirement: Rotated server keystore is served without a restart
When the server keystore file changes on disk, the HTTPS listener SHALL present the new certificate on new TLS connections without a restart. The change MUST take effect within one reload interval plus the time of one reload.

#### Scenario: Keystore file replaced with a new certificate
- **GIVEN** the service is running and presents certificate A
- **WHEN** an operator replaces the server keystore file with a keystore that holds certificate B
- **AND** one reload interval passes
- **THEN** a new TLS handshake with the HTTPS listener receives certificate B
- **AND** the service process did not restart

#### Scenario: Keystore on a network file system
- **GIVEN** the server keystore is on a network file system, and a different host writes the new file
- **WHEN** the file modification time changes
- **THEN** the HTTPS listener presents the new certificate within one reload interval

### Requirement: Rotated server truststore is used without a restart
When the server truststore file changes on disk, the HTTPS listener SHALL use the new set of trusted client certificate authorities for new TLS connections without a restart.

#### Scenario: New client certificate authority added
- **GIVEN** the service is running, and client certificates from authority C are not trusted
- **WHEN** an operator replaces the server truststore file with a truststore that also holds authority C
- **AND** one reload interval passes
- **THEN** a new mTLS handshake with a client certificate from authority C succeeds

### Requirement: TLS policy stays the same after a reload
After a reload, the HTTPS listener SHALL apply the same TLS policy as at startup. The policy includes the enabled protocols (TLSv1.2 and TLSv1.3), the cipher suite list, the client authentication mode, the key selected for the server certificate, and FIPS-approved BCFKS stores.

#### Scenario: Protocols and ciphers after a reload
- **GIVEN** the HTTPS listener reloaded a rotated keystore
- **WHEN** a client offers only TLSv1.1
- **THEN** the handshake fails, as it did before the reload
- **AND** a client that offers TLSv1.3 with `TLS_AES_256_GCM_SHA384` connects

#### Scenario: Protocols and ciphers at startup
- **GIVEN** the service starts with the default configuration
- **WHEN** a client offers only TLSv1.1, or only a cipher suite that is not in the configured list
- **THEN** the handshake fails

### Requirement: Unchanged files do not cause a reload
The service SHALL NOT reload the server TLS stores when neither the keystore file nor the truststore file changed since the last load.

#### Scenario: No change on disk
- **GIVEN** the service is running, and the store files did not change since startup
- **WHEN** several reload intervals pass
- **THEN** the service does not log a reload of the server TLS stores
- **AND** the HTTPS listener presents the same certificate as at startup

### Requirement: A failed reload keeps the current certificate
If the service cannot load a changed store file, it SHALL continue to serve TLS with the previous stores, log an error, and stay up. The service SHALL try again when the file changes again.

#### Scenario: Corrupt or partly written keystore
- **GIVEN** the service is running and presents certificate A
- **WHEN** the server keystore file is replaced with content that is not a valid BCFKS keystore, or that the configured password cannot open
- **THEN** the service logs an error for the failed reload
- **AND** new TLS handshakes continue to receive certificate A
- **AND** the service continues to process messages

#### Scenario: Recovery after a failed reload
- **GIVEN** a reload failed because of a corrupt keystore file
- **WHEN** an operator replaces the file with a valid keystore that holds certificate B
- **AND** one reload interval passes
- **THEN** new TLS handshakes receive certificate B

### Requirement: Reload interval is configurable
The service SHALL check the server TLS store files for changes at a fixed interval after an initial delay. Both values SHALL be configurable. If they are not set, both SHALL be 10 seconds.

#### Scenario: Default interval
- **GIVEN** the reload interval and initial delay are not configured
- **WHEN** the service starts
- **THEN** the service checks the store files every 10 seconds, starting 10 seconds after startup

#### Scenario: Custom interval
- **GIVEN** an operator sets the reload interval to 60 seconds
- **WHEN** the keystore file changes
- **THEN** the HTTPS listener presents the new certificate within approximately 60 seconds

### Requirement: Certificate reload does not change message processing
A reload of the server TLS stores SHALL NOT change the SOAP/HL7 v2 (`IISHubService`, `IISService`) or FHIR message contracts, the outbound calls to the Hub or IIS, or the processing of existing organization transformation configurations.

#### Scenario: Message processed after a reload
- **GIVEN** the HTTPS listener reloaded a rotated keystore
- **WHEN** an authorized client sends an HL7 v2 SOAP message with header `x-loopback: true`
- **THEN** the service returns the same transformed message that it returned before the reload
