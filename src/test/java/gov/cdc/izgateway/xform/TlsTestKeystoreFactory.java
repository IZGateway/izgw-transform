package gov.cdc.izgateway.xform;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.math.BigInteger;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.KeyStore;
import java.security.Security;
import java.security.cert.Certificate;
import java.security.cert.X509Certificate;
import java.util.Date;
import java.util.concurrent.atomic.AtomicLong;

import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.asn1.x500.X500NameBuilder;
import org.bouncycastle.asn1.x500.style.BCStyle;
import org.bouncycastle.cert.X509v3CertificateBuilder;
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter;
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder;
import org.bouncycastle.jcajce.provider.BouncyCastleFipsProvider;
import org.bouncycastle.operator.ContentSigner;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;

/**
 * Creates self-signed certificates and BCFKS keystores for the TLS certificate hot-reload tests
 * (IGDD-3686). Adapted from izgw-hub's {@code TlsTestKeystoreFactory} (IGDD-3582).
 * <p>
 * Each run creates new key material, and nothing is checked in, so no test certificate can expire.
 * A self-signed certificate is its own authority: putting it in a truststore makes the server
 * trust that one client identity.
 */
final class TlsTestKeystoreFactory {
    static final String BCFIPS = "BCFIPS";
    static final String BCFKS = "BCFKS";

    private static final AtomicLong SERIAL = new AtomicLong(System.currentTimeMillis());

    static {
        if (Security.getProvider(BCFIPS) == null) {
            Security.addProvider(new BouncyCastleFipsProvider());
        }
    }

    private TlsTestKeystoreFactory() {
        // Utility class
    }

    static KeyPair generateKeyPair() throws GeneralSecurityException {
        KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA", BCFIPS);
        kpg.initialize(2048);
        return kpg.generateKeyPair();
    }

    /** Distinguished name for a test identity with the given common name. */
    static X500Name dn(String commonName) {
        return new X500NameBuilder(BCStyle.INSTANCE)
                .addRDN(BCStyle.CN, commonName)
                .addRDN(BCStyle.OU, "Testing")
                .addRDN(BCStyle.O, "IZ Gateway")
                .addRDN(BCStyle.C, "US")
                .build();
    }

    /** Create a self-signed certificate with a unique serial number. */
    static X509Certificate selfSign(KeyPair keyPair, X500Name dn, int validityDays) throws Exception {
        Date notBefore = new Date(System.currentTimeMillis() - 60_000L);
        Date notAfter = new Date(notBefore.getTime() + validityDays * 86_400_000L);
        BigInteger serial = BigInteger.valueOf(SERIAL.incrementAndGet());
        X509v3CertificateBuilder builder = new JcaX509v3CertificateBuilder(
                dn, serial, notBefore, notAfter, dn, keyPair.getPublic());
        ContentSigner signer = new JcaContentSignerBuilder("SHA256withRSA").setProvider(BCFIPS)
                .build(keyPair.getPrivate());
        return new JcaX509CertificateConverter().setProvider(BCFIPS).getCertificate(builder.build(signer));
    }

    /** Create an empty BCFKS keystore. */
    static KeyStore newKeyStore() throws GeneralSecurityException {
        KeyStore ks = KeyStore.getInstance(BCFKS, BCFIPS);
        try {
            ks.load(null, null);
        } catch (Exception e) {
            throw new GeneralSecurityException(e);
        }
        return ks;
    }

    /** Create a BCFKS keystore that holds one private key entry. */
    static KeyStore newKeyStore(String alias, KeyPair keyPair, X509Certificate cert, char[] password)
            throws GeneralSecurityException {
        KeyStore ks = newKeyStore();
        ks.setKeyEntry(alias, keyPair.getPrivate(), password, new Certificate[] { cert });
        return ks;
    }

    /** Add a trusted certificate entry to a keystore. */
    static void addTrustedCert(KeyStore ks, String alias, X509Certificate cert) throws GeneralSecurityException {
        ks.setCertificateEntry(alias, cert);
    }

    static void writeKeyStore(KeyStore ks, File file, char[] password) throws Exception {
        try (OutputStream out = new FileOutputStream(file)) {
            ks.store(out, password);
        }
    }
}
