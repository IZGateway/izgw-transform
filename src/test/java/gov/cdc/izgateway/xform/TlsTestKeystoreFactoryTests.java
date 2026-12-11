package gov.cdc.izgateway.xform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.FileInputStream;
import java.security.KeyPair;
import java.security.KeyStore;
import java.security.cert.X509Certificate;
import java.util.Collections;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Tests {@link TlsTestKeystoreFactory} without a Spring context, so that a fault in the key
 * material shows here and not as a TLS handshake error in {@code TlsCertHotReloadTests}.
 */
class TlsTestKeystoreFactoryTests {
    private static final char[] PASSWORD = "password".toCharArray();
    private static final String SERVER_ALIAS = "xform-test-server";

    @Test
    void writtenKeyStoreReadsBackWithKeyAndTrustedCert(@TempDir File dir) throws Exception {
        KeyPair serverPair = TlsTestKeystoreFactory.generateKeyPair();
        X509Certificate serverCert = TlsTestKeystoreFactory.selfSign(
                serverPair, TlsTestKeystoreFactory.dn("localhost"), 30);
        KeyPair clientPair = TlsTestKeystoreFactory.generateKeyPair();
        X509Certificate clientCert = TlsTestKeystoreFactory.selfSign(
                clientPair, TlsTestKeystoreFactory.dn("client.testing.izgateway.org"), 30);

        KeyStore ks = TlsTestKeystoreFactory.newKeyStore(SERVER_ALIAS, serverPair, serverCert, PASSWORD);
        TlsTestKeystoreFactory.addTrustedCert(ks, "client", clientCert);
        File file = new File(dir, "server.bcfks");
        TlsTestKeystoreFactory.writeKeyStore(ks, file, PASSWORD);

        KeyStore read = KeyStore.getInstance(TlsTestKeystoreFactory.BCFKS, TlsTestKeystoreFactory.BCFIPS);
        try (FileInputStream in = new FileInputStream(file)) {
            read.load(in, PASSWORD);
        }
        assertEquals(2, Collections.list(read.aliases()).size());
        assertTrue(read.isKeyEntry(SERVER_ALIAS));
        assertNotNull(read.getKey(SERVER_ALIAS, PASSWORD));
        assertEquals(serverCert.getSerialNumber(),
                ((X509Certificate) read.getCertificate(SERVER_ALIAS)).getSerialNumber());
        assertTrue(read.isCertificateEntry("client"));
    }

    @Test
    void rotatedCertificateHasSameSubjectAndNewSerial() throws Exception {
        X509Certificate first = TlsTestKeystoreFactory.selfSign(
                TlsTestKeystoreFactory.generateKeyPair(), TlsTestKeystoreFactory.dn("localhost"), 30);
        X509Certificate second = TlsTestKeystoreFactory.selfSign(
                TlsTestKeystoreFactory.generateKeyPair(), TlsTestKeystoreFactory.dn("localhost"), 30);

        assertEquals(first.getSubjectX500Principal(), second.getSubjectX500Principal());
        assertNotEquals(first.getSerialNumber(), second.getSerialNumber());
    }
}
