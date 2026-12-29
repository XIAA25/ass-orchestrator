package com.ass.picturesearch;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** With numbers instead of names, so that nothing is looked up on the internet. */
class PublicAddressCheckerTest {

    private final PublicAddressChecker publicAddressChecker = new PublicAddressChecker();

    @ParameterizedTest
    @ValueSource(
            strings = {
                "http://93.184.215.14/a.png",
                "https://93.184.215.14:8443/a.png",
                "http://100.128.0.1/a.png",
                "http://172.32.0.1/a.png",
                "http://[2606:2800:21f:cb07:6820:80da:af6b:8b2c]/a.png"
            })
    void theInternetIsPublic(String address) {
        assertThat(publicAddressChecker.isPublic(URI.create(address))).isTrue();
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "http://localhost:8080/api",
                "http://127.0.0.1/",
                "http://0.0.0.0/",
                "http://0.1.2.3/",
                "http://10.0.0.1/",
                "http://172.18.0.2:5432/",
                "http://192.168.1.1/",
                "http://169.254.169.254/",
                "http://100.64.0.1/",
                "http://224.0.0.1/",
                "http://[::1]/",
                "http://[::]/",
                "http://[fd00::1]/",
                "http://[fe80::1]/",
                "http://[::ffff:192.168.1.1]/"
            })
    void theArcadesOwnNetworkIsNot(String address) {
        assertThat(publicAddressChecker.isPublic(URI.create(address))).isFalse();
    }

    @ParameterizedTest
    @ValueSource(
            strings = {"file:///etc/passwd", "ftp://93.184.215.14/a.png", "data:image/png;base64,AAAA", "//a.png", ""})
    void anythingButAWebAddressIsNot(String address) {
        assertThat(publicAddressChecker.isPublic(URI.create(address))).isFalse();
    }
}
