package com.davidparry.factory.testsupport;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;

/**
 * An emulator's self-signed certificate added to the JVM's default trust store, next to the JDK's
 * own CAs, so a client that only takes the default trust store, such as the Cosmos DB SDK, verifies
 * the emulator the way it verifies Azure. Call {@link #trust} before such a client is built.
 */
public final class TrustedCertificates {

    private static final char[] PASSWORD = "changeit".toCharArray();

    private static KeyStore store;

    private static Path file;

    private TrustedCertificates() {
    }

    /** Trusts every certificate in the PEM text from now on, under the alias and a counter. */
    public static synchronized void trust(String alias, String pem) {
        try {
            KeyStore trusted = store();
            int n = 0;
            for (Certificate certificate : CertificateFactory.getInstance("X.509")
                    .generateCertificates(new ByteArrayInputStream(pem.getBytes(StandardCharsets.US_ASCII)))) {
                trusted.setCertificateEntry(alias + "-" + n++, certificate);
            }
            if (n == 0) {
                throw new IllegalArgumentException("No certificate in the PEM text for " + alias);
            }
            try (OutputStream out = Files.newOutputStream(file)) {
                trusted.store(out, PASSWORD);
            }
        }
        catch (IOException ex) {
            throw new UncheckedIOException("Could not write the trust store for " + alias, ex);
        }
        catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Could not trust the certificate of " + alias, ex);
        }
        System.setProperty("javax.net.ssl.trustStore", file.toString());
        System.setProperty("javax.net.ssl.trustStorePassword", new String(PASSWORD));
        System.setProperty("javax.net.ssl.trustStoreType", "PKCS12");
    }

    private static KeyStore store() throws IOException, GeneralSecurityException {
        if (store == null) {
            Path jdk = Path.of(System.getProperty("java.home"), "lib", "security", "cacerts");
            store = KeyStore.getInstance(jdk.toFile(), PASSWORD);
            file = Files.createTempFile("factory-trust", ".p12");
            file.toFile().deleteOnExit();
        }
        return store;
    }
}
