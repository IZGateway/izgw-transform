package gov.cdc.izgateway.xform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.math.BigInteger;
import java.net.Socket;
import java.net.SocketException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.security.KeyPair;
import java.security.KeyStore;
import java.security.Principal;
import java.security.PrivateKey;
import java.security.SecureRandom;
import java.security.Security;
import java.security.cert.X509Certificate;
import java.util.Arrays;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLEngine;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509ExtendedKeyManager;
import javax.net.ssl.X509TrustManager;

import org.bouncycastle.crypto.CryptoServicesRegistrar;
import org.bouncycastle.crypto.EntropySourceProvider;
import org.bouncycastle.crypto.fips.FipsDRBG;
import org.bouncycastle.crypto.util.BasicEntropySourceProvider;
import org.bouncycastle.jcajce.provider.BouncyCastleFipsProvider;
import org.bouncycastle.jsse.provider.BouncyCastleJsseProvider;
import org.bouncycastle.tls.TlsFatalAlertReceived;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * IGDD-3686: the HTTPS listener loads its stores from the named SSL bundle {@code xform-server}
 * and serves a rotated keystore or truststore without a restart.
 * <p>
 * The tests look only at the TLS handshake (raw {@link SSLSocket}, one new connection per check),
 * so that HTTP status codes and Xform access control do not affect the result. All key material
 * is created for this run in a new temporary directory. The server key alias is deliberately not
 * {@code tomcat}, and {@code key.alias} is not set, as in production.
 * <p>
 * The tests run in a fixed order, because the rotation tests change the files on disk.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@ExtendWith(OutputCaptureExtension.class)
class TlsCertHotReloadTests {
    static final char[] PASSWORD = "password".toCharArray();
    static final String SERVER_ALIAS = "xform-test-server";
    static final String TLS12 = "TLSv1.2";
    static final String TLS13 = "TLSv1.3";
    static final int HANDSHAKE_TIMEOUT_MS = 5_000;
    static final int TLS_RECORD_HANDSHAKE = 22;
    static final byte[] PROBE_REQUEST =
            "GET /rest/health HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\n\r\n".getBytes(StandardCharsets.US_ASCII);
    static final String RELOAD_LOG = "Reloaded SSL bundle";
    /** More than three reload intervals (PT1S). */
    static final long UNCHANGED_WAIT_MS = 3_500L;
    static final long RELOAD_TIMEOUT_MS = 15_000L;
    static final long POLL_MS = 250L;

    static long lastMtime;
    static X509Certificate currentServerCert;

    static File sslDir;
    static File keystoreFile;
    static File truststoreFile;
    static KeyPair serverKeyPair;
    static X509Certificate initialServerCert;
    static KeyPair clientKeyPair;
    static X509Certificate clientCert;

    static {
        // Same FIPS setup as Application.initialize(). It must run before @DynamicPropertySource
        // creates key material and before the Spring context starts Tomcat.
        // If a different test class in this JVM already did the setup, do not do it again:
        // new SecureRandom() with BCFIPS already first would seed the new DRBG from BCFIPS itself.
        if (Security.getProvider("BCFIPS") == null) {
            CryptoServicesRegistrar.setSecureRandom(secureRandom());
            Security.insertProviderAt(new BouncyCastleFipsProvider(), 1);
        }
        if (Security.getProvider("BCJSSE") == null) {
            Security.insertProviderAt(new BouncyCastleJsseProvider(), 2);
        }
        System.setProperty("org.bouncycastle.fips.approved_only", "true");
        System.setProperty("jsse.enableSNIExtension", "true");
    }

    @LocalServerPort
    int port;

    @DynamicPropertySource
    static void registerSslProperties(DynamicPropertyRegistry registry) throws Exception {
        sslDir = Files.createTempDirectory("xform-tls-hot-reload-").toFile();
        sslDir.deleteOnExit();
        keystoreFile = new File(sslDir, "server_keystore.bcfks");
        keystoreFile.deleteOnExit();
        truststoreFile = new File(sslDir, "server_truststore.bcfks");
        truststoreFile.deleteOnExit();

        serverKeyPair = TlsTestKeystoreFactory.generateKeyPair();
        initialServerCert = TlsTestKeystoreFactory.selfSign(serverKeyPair, TlsTestKeystoreFactory.dn("localhost"), 30);
        TlsTestKeystoreFactory.writeKeyStore(
                TlsTestKeystoreFactory.newKeyStore(SERVER_ALIAS, serverKeyPair, initialServerCert, PASSWORD),
                keystoreFile, PASSWORD);

        clientKeyPair = TlsTestKeystoreFactory.generateKeyPair();
        clientCert = TlsTestKeystoreFactory.selfSign(
                clientKeyPair, TlsTestKeystoreFactory.dn("tls-hot-reload.testing.izgateway.org"), 30);
        KeyStore trust = TlsTestKeystoreFactory.newKeyStore();
        TlsTestKeystoreFactory.addTrustedCert(trust, "client", clientCert);
        TlsTestKeystoreFactory.writeKeyStore(trust, truststoreFile, PASSWORD);
        currentServerCert = initialServerCert;
        lastMtime = Math.max(keystoreFile.lastModified(), truststoreFile.lastModified());

        String password = new String(PASSWORD);
        // Bare absolute paths (no "file:" prefix), the same form that production uses.
        registry.add("spring.ssl.bundle.jks.xform-server.keystore.location", keystoreFile::getAbsolutePath);
        registry.add("spring.ssl.bundle.jks.xform-server.keystore.password", () -> password);
        registry.add("spring.ssl.bundle.jks.xform-server.truststore.location", truststoreFile::getAbsolutePath);
        registry.add("spring.ssl.bundle.jks.xform-server.truststore.password", () -> password);
        // No local admin connector: a fixed port can collide with a different test context.
        registry.add("server.local-port", () -> "0");
        registry.add("server.ssl.bundle-reload.interval", () -> "PT1S");
        registry.add("server.ssl.bundle-reload.initial-delay", () -> "PT1S");
    }

    @Test
    @Order(10)
    void presentsInitialCertificateAtStartup() throws Exception {
        assertEquals(initialServerCert.getSerialNumber(), serverCertificate().getSerialNumber());
    }

    @Test
    @Order(20)
    void rejectsTls11Client() throws Exception {
        assertServerRejectsTls11();
    }

    @Test
    @Order(30)
    void rejectsCipherSuiteOutsideConfiguredList() throws Exception {
        SSLContext ctx = clientContext(clientKeyPair, clientCert);
        String notConfigured = "TLS_ECDHE_RSA_WITH_AES_128_CBC_SHA256";
        assumeTrue(supportsCipher(ctx, notConfigured), "Client JSSE provider cannot offer " + notConfigured);
        IOException e = assertThrows(IOException.class,
                () -> handshake(ctx, new String[] { TLS12 }, new String[] { notConfigured }));
        assertServerSentAlert(e);
        // Control: a configured TLSv1.2 cipher suite connects.
        handshake(ctx, new String[] { TLS12 }, new String[] { "TLS_ECDHE_RSA_WITH_AES_128_GCM_SHA256" }).close();
    }

    @Test
    @Order(40)
    void acceptsTls13WithConfiguredCipher() throws Exception {
        SSLContext ctx = clientContext(clientKeyPair, clientCert);
        try (SSLSocket socket = handshake(ctx, new String[] { TLS13 }, new String[] { "TLS_AES_256_GCM_SHA384" })) {
            assertEquals(TLS13, socket.getSession().getProtocol());
            assertEquals("TLS_AES_256_GCM_SHA384", socket.getSession().getCipherSuite());
        }
    }

    @Test
    @Order(45)
    void unchangedFilesDoNotCauseReload(CapturedOutput output) throws Exception {
        int before = output.getAll().length();
        Thread.sleep(UNCHANGED_WAIT_MS);
        assertFalse(output.getAll().substring(before).contains(RELOAD_LOG),
                "The service reloaded the SSL bundle with no file change");
        assertEquals(initialServerCert.getSerialNumber(), serverCertificate().getSerialNumber());
    }

    @Test
    @Order(50)
    void rotatedKeystoreIsServedWithoutRestart(CapturedOutput output) throws Exception {
        X509Certificate rotated = TlsTestKeystoreFactory.selfSign(serverKeyPair, TlsTestKeystoreFactory.dn("localhost"), 30);
        replaceFile(keystoreFile, serverKeyStoreBytes(rotated));
        // No call to /rest/trust or to the reloader: only the scheduler can make this pass.
        awaitServerSerial(rotated);
        assertTrue(output.getAll().contains(RELOAD_LOG + " xform-server"));
        currentServerCert = rotated;
    }

    @Test
    @Order(60)
    void rotatedTruststoreIsUsedWithoutRestart() throws Exception {
        KeyPair newClientPair = TlsTestKeystoreFactory.generateKeyPair();
        X509Certificate newClientCert = TlsTestKeystoreFactory.selfSign(
                newClientPair, TlsTestKeystoreFactory.dn("new-authority.testing.izgateway.org"), 30);
        SSLContext newClient = clientContext(newClientPair, newClientCert);

        IOException rejected = assertThrows(IOException.class, () -> handshake(newClient, null, null));
        assertServerSentAlert(rejected);

        KeyStore trust = TlsTestKeystoreFactory.newKeyStore();
        TlsTestKeystoreFactory.addTrustedCert(trust, "client", clientCert);
        TlsTestKeystoreFactory.addTrustedCert(trust, "new-authority", newClientCert);
        replaceFile(truststoreFile, storeBytes(trust));

        awaitHandshake(newClient);
        // In TLSv1.2 the server lists the subjects of its truststore as acceptable CAs.
        handshake(newClient, new String[] { TLS12 }, null).close();
        assertTrue(Arrays.stream(FixedKeyManager.lastIssuers)
                        .anyMatch(p -> p.getName().contains("new-authority.testing.izgateway.org")),
                "The server does not list the new authority: " + Arrays.toString(FixedKeyManager.lastIssuers));
        // The trusted test client still connects, and the server certificate did not change.
        assertEquals(currentServerCert.getSerialNumber(), serverCertificate().getSerialNumber());
    }

    @Test
    @Order(70)
    void failedReloadKeepsCurrentCertificateAndRecovers(CapturedOutput output) throws Exception {
        replaceFile(keystoreFile, "this is not a BCFKS keystore".getBytes(StandardCharsets.US_ASCII));
        Thread.sleep(UNCHANGED_WAIT_MS);
        assertEquals(currentServerCert.getSerialNumber(), serverCertificate().getSerialNumber(),
                "A failed reload changed the certificate that the server presents");
        assertTrue(output.getAll().contains("Failed to reload SSL bundle xform-server"));

        X509Certificate recovered = TlsTestKeystoreFactory.selfSign(serverKeyPair, TlsTestKeystoreFactory.dn("localhost"), 30);
        replaceFile(keystoreFile, serverKeyStoreBytes(recovered));
        awaitServerSerial(recovered);
        currentServerCert = recovered;
    }

    @Test
    @Order(80)
    void tlsPolicyIsUnchangedAfterReload() throws Exception {
        assertNotEquals(initialServerCert.getSerialNumber(), currentServerCert.getSerialNumber(),
                "This test must run after a reload");
        assertServerRejectsTls11();
        acceptsTls13WithConfiguredCipher();
    }

    /** Write the content to a temporary file, rename it over the target, and move the mtime forward. */
    static void replaceFile(File target, byte[] content) throws IOException {
        File tmp = new File(target.getParentFile(), target.getName() + ".tmp");
        Files.write(tmp.toPath(), content);
        Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        // The reloader reacts only to an mtime newer than the newest one that it saw. Some file
        // systems store mtime in whole seconds, so move it forward explicitly.
        lastMtime = Math.max(System.currentTimeMillis(), lastMtime + 2_000L);
        assertTrue(target.setLastModified(lastMtime), "Cannot set the mtime of " + target);
    }

    static byte[] serverKeyStoreBytes(X509Certificate cert) throws Exception {
        return storeBytes(TlsTestKeystoreFactory.newKeyStore(SERVER_ALIAS, serverKeyPair, cert, PASSWORD));
    }

    static byte[] storeBytes(KeyStore ks) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ks.store(out, PASSWORD);
        return out.toByteArray();
    }

    /** Open new connections until the server presents the expected certificate. */
    void awaitServerSerial(X509Certificate expected) throws Exception {
        long deadline = System.currentTimeMillis() + RELOAD_TIMEOUT_MS;
        BigInteger seen = null;
        while (System.currentTimeMillis() < deadline) {
            seen = serverCertificate().getSerialNumber();
            if (expected.getSerialNumber().equals(seen)) {
                return;
            }
            Thread.sleep(POLL_MS);
        }
        fail("Server still presents serial " + seen + ", not the rotated serial " + expected.getSerialNumber());
    }

    /** Try new handshakes with the client until one succeeds. */
    void awaitHandshake(SSLContext client) throws Exception {
        long deadline = System.currentTimeMillis() + RELOAD_TIMEOUT_MS;
        IOException last = null;
        while (System.currentTimeMillis() < deadline) {
            try (SSLSocket socket = handshake(client, null, null)) {
                return;
            } catch (IOException e) {
                last = e;
            }
            Thread.sleep(POLL_MS);
        }
        fail("Server did not accept the client after the truststore rotation: " + last);
    }

    /** Do a new handshake with the trusted test client and return the server leaf certificate. */
    X509Certificate serverCertificate() throws Exception {
        try (SSLSocket socket = handshake(clientContext(clientKeyPair, clientCert), null, null)) {
            return (X509Certificate) socket.getSession().getPeerCertificates()[0];
        }
    }

    /**
     * Open a new TLS connection to the HTTPS listener and complete the handshake.
     * @param ctx The client SSL context
     * @param protocols The protocols to offer, or null for the provider default
     * @param ciphers The cipher suites to offer, or null for the provider default
     * @return The connected socket. The caller must close it.
     */
    SSLSocket handshake(SSLContext ctx, String[] protocols, String[] ciphers) throws IOException {
        SSLSocket socket = (SSLSocket) ctx.getSocketFactory().createSocket("localhost", port);
        try {
            socket.setSoTimeout(HANDSHAKE_TIMEOUT_MS);
            if (protocols != null) {
                socket.setEnabledProtocols(protocols);
            }
            if (ciphers != null) {
                socket.setEnabledCipherSuites(ciphers);
            }
            socket.startHandshake();
            // With TLSv1.3 the server checks the client certificate after the client finishes
            // its side of the handshake. Only a read shows that alert, so send a request and
            // read the first byte of the response.
            OutputStream out = socket.getOutputStream();
            out.write(PROBE_REQUEST);
            out.flush();
            if (socket.getInputStream().read() < 0) {
                throw new SocketException("Server closed the connection after the handshake");
            }
            return socket;
        } catch (IOException | RuntimeException e) {
            socket.close();
            throw e;
        }
    }

    /**
     * Build a new client SSL context. The client trusts every server certificate (the tests read
     * the server certificate, they do not validate it) and always presents the given identity,
     * even when the server does not list its issuer as acceptable.
     */
    static SSLContext clientContext(KeyPair keyPair, X509Certificate cert) throws Exception {
        SSLContext ctx = SSLContext.getInstance("TLS", "BCJSSE");
        ctx.init(new X509ExtendedKeyManager[] { new FixedKeyManager(keyPair.getPrivate(), cert) },
                new TrustManager[] { new TrustAllManager() }, null);
        return ctx;
    }

    /**
     * Make sure that the server does not accept a TLSv1.1 ClientHello. The BC-FIPS JSSE client
     * refuses to send TLSv1.1 at all, so this sends a minimal TLSv1.1 ClientHello on a plain
     * socket and reads the first record of the response.
     */
    void assertServerRejectsTls11() throws IOException {
        // Control: the same raw ClientHello with TLSv1.2 and a configured cipher suite gets a
        // ServerHello. This proves that the raw ClientHello is well formed.
        assertEquals(TLS_RECORD_HANDSHAKE, rawHelloResponse(3, 0xC02F),
                "Server did not answer a raw TLSv1.2 ClientHello with a ServerHello");
        assertNotEquals(TLS_RECORD_HANDSHAKE, rawHelloResponse(2, 0xC013),
                "Server answered a TLSv1.1 ClientHello with a handshake record (ServerHello)");
    }

    /**
     * Send a raw ClientHello and return the type of the first record in the response.
     * @param minorVersion 2 for TLSv1.1, 3 for TLSv1.2
     * @param cipherSuite The one cipher suite to offer
     * @return The record type (22 = handshake, 21 = alert), or -1 if the server closed the connection
     */
    int rawHelloResponse(int minorVersion, int cipherSuite) throws IOException {
        try (Socket socket = new Socket("localhost", port)) {
            socket.setSoTimeout(HANDSHAKE_TIMEOUT_MS);
            OutputStream out = socket.getOutputStream();
            out.write(clientHello(minorVersion, cipherSuite));
            out.flush();
            try {
                return socket.getInputStream().read();
            } catch (SocketException e) {
                return -1; // Connection reset: the server refused the handshake
            }
        }
    }

    /**
     * Build a minimal ClientHello record with the supported_groups (secp256r1), ec_point_formats
     * and signature_algorithms (rsa_pkcs1_sha256, rsa_pss_rsae_sha256) extensions.
     */
    static byte[] clientHello(int minorVersion, int cipherSuite) {
        byte[] random = new byte[32];
        new SecureRandom().nextBytes(random);
        byte[] extensions = {
            0x00, 0x0a, 0x00, 0x04, 0x00, 0x02, 0x00, 0x17,             // supported_groups: secp256r1
            0x00, 0x0b, 0x00, 0x02, 0x01, 0x00,                         // ec_point_formats: uncompressed
            0x00, 0x0d, 0x00, 0x06, 0x00, 0x04, 0x04, 0x01, 0x08, 0x04  // signature_algorithms
        };
        ByteBuffer body = ByteBuffer.allocate(2 + 32 + 1 + 4 + 2 + 2 + extensions.length);
        body.put((byte) 3).put((byte) minorVersion);   // client_version
        body.put(random);
        body.put((byte) 0);                            // session_id length
        body.putShort((short) 2).putShort((short) cipherSuite);
        body.put((byte) 1).put((byte) 0);              // compression_methods: null
        body.putShort((short) extensions.length).put(extensions);
        int bodyLength = body.position();
        ByteBuffer record = ByteBuffer.allocate(5 + 4 + bodyLength);
        record.put((byte) TLS_RECORD_HANDSHAKE).put((byte) 3).put((byte) 1).putShort((short) (4 + bodyLength));
        record.put((byte) 1);                          // HandshakeType client_hello
        record.put((byte) 0).putShort((short) bodyLength);
        record.put(body.array(), 0, bodyLength);
        return record.array();
    }

    /** Make sure that the handshake failed because the server sent a fatal alert. */
    static void assertServerSentAlert(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof TlsFatalAlertReceived) {
                return;
            }
        }
        fail("Handshake failed on the client side, not because of a server alert: " + e);
    }

    static boolean supportsCipher(SSLContext ctx, String cipher) {
        return Arrays.asList(ctx.getSupportedSSLParameters().getCipherSuites()).contains(cipher);
    }

    static SecureRandom secureRandom() {
        EntropySourceProvider entSource = new BasicEntropySourceProvider(new SecureRandom(), true);
        FipsDRBG.Builder drgbBldr = FipsDRBG.SHA512_HMAC.fromEntropySource(entSource)
                .setSecurityStrength(256)
                .setEntropyBitsRequired(256);
        ByteBuffer buff = ByteBuffer.allocate(16);
        buff.putLong(System.nanoTime());
        buff.putLong(Thread.currentThread().getId());
        return drgbBldr.build(buff.array(), true);
    }

    /** Key manager that always presents one fixed client identity. */
    static final class FixedKeyManager extends X509ExtendedKeyManager {
        private static final String ALIAS = "client";
        /** The acceptable CA names that the server sent in its last CertificateRequest. */
        static volatile Principal[] lastIssuers = new Principal[0];
        private final PrivateKey key;
        private final X509Certificate cert;

        FixedKeyManager(PrivateKey key, X509Certificate cert) {
            this.key = key;
            this.cert = cert;
        }

        @Override
        public String[] getClientAliases(String keyType, Principal[] issuers) {
            return new String[] { ALIAS };
        }

        @Override
        public String chooseClientAlias(String[] keyType, Principal[] issuers, Socket socket) {
            lastIssuers = issuers == null ? new Principal[0] : issuers.clone();
            return ALIAS;
        }

        @Override
        public String chooseEngineClientAlias(String[] keyType, Principal[] issuers, SSLEngine engine) {
            return ALIAS;
        }

        @Override
        public String[] getServerAliases(String keyType, Principal[] issuers) {
            return new String[0];
        }

        @Override
        public String chooseServerAlias(String keyType, Principal[] issuers, Socket socket) {
            return null;
        }

        @Override
        public X509Certificate[] getCertificateChain(String alias) {
            return new X509Certificate[] { cert };
        }

        @Override
        public PrivateKey getPrivateKey(String alias) {
            return key;
        }
    }

    /** Trust manager for the test client that accepts every server certificate. */
    static final class TrustAllManager implements X509TrustManager {
        @Override
        public void checkClientTrusted(X509Certificate[] chain, String authType) {
            // Not used on the client side
        }

        @Override
        public void checkServerTrusted(X509Certificate[] chain, String authType) {
            // The tests read the server certificate. They do not validate it.
        }

        @Override
        public X509Certificate[] getAcceptedIssuers() {
            return new X509Certificate[0];
        }
    }
}
