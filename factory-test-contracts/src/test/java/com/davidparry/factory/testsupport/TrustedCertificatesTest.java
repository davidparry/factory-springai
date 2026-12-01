package com.davidparry.factory.testsupport;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.cert.CertificateEncodingException;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class TrustedCertificatesTest {

    private static final List<String> TRUST_STORE = List.of("javax.net.ssl.trustStore",
            "javax.net.ssl.trustStorePassword", "javax.net.ssl.trustStoreType");

    private final Map<String, String> before = new HashMap<>();

    @BeforeEach
    void remember() {
        TRUST_STORE.forEach(name -> this.before.put(name, System.getProperty(name)));
    }

    @AfterEach
    void restore() {
        this.before.forEach((name, value) -> {
            if (value == null) {
                System.clearProperty(name);
            }
            else {
                System.setProperty(name, value);
            }
        });
    }

    @Test
    void aTrustedCertificateJoinsTheJdkAuthoritiesInTheDefaultTrustStore() throws Exception {
        KeyStore jdk = KeyStore.getInstance(Path.of(System.getProperty("java.home"), "lib", "security", "cacerts")
                .toFile(), "changeit".toCharArray());
        String authority = jdk.aliases().nextElement();
        Certificate certificate = jdk.getCertificate(authority);

        TrustedCertificates.trust("emulator", pem(certificate));

        KeyStore trusted = KeyStore.getInstance(Path.of(System.getProperty("javax.net.ssl.trustStore")).toFile(),
                System.getProperty("javax.net.ssl.trustStorePassword").toCharArray());
        assertThat(System.getProperty("javax.net.ssl.trustStoreType")).isEqualTo("PKCS12");
        assertThat(trusted.getCertificate("emulator-0")).isEqualTo(certificate);
        assertThat(trusted.containsAlias(authority)).as("the JDK's own authorities stay trusted").isTrue();
    }

    @Test
    void textWithoutACertificateIsRefused() {
        assertThatIllegalArgumentException().isThrownBy(() -> TrustedCertificates.trust("nothing", ""))
                .withMessage("No certificate in the PEM text for nothing");
    }

    private static String pem(Certificate certificate) throws CertificateEncodingException {
        return "-----BEGIN CERTIFICATE-----\n"
                + Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.US_ASCII))
                        .encodeToString(certificate.getEncoded())
                + "\n-----END CERTIFICATE-----\n";
    }
}
