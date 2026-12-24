package com.ass.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ass.exceptions.InvalidBrandingException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class PlayerAddressTest {

    @ParameterizedTest
    @CsvSource({
        "192.168.1.20, http://192.168.1.20",
        "' http://192.168.1.20/ ', http://192.168.1.20",
        "192.168.1.20:8081, http://192.168.1.20:8081",
        "HTTPS://Play.Example.COM, https://play.example.com",
        "arcade-pc, http://arcade-pc",
        "http://[fd00::20]:8081, http://[fd00::20]:8081"
    })
    void theAddressIsReducedToSchemeHostAndPort(String typed, String expected) {
        assertThat(PlayerAddress.normalize(typed)).isEqualTo(expected);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void nothingTypedIsNoAddress(String typed) {
        assertThat(PlayerAddress.normalize(typed)).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"localhost", "http://localhost:8081", "LOCALHOST", "127.0.0.1", "0.0.0.0", "http://[::1]"})
    void anAddressThatMeansThisDeviceIsRefused(String typed) {
        assertThatThrownBy(() -> PlayerAddress.normalize(typed))
                .isInstanceOf(InvalidBrandingException.class)
                .hasMessageContaining("is the phone itself");
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "ftp://192.168.1.20",
                "javascript://alert",
                "http://",
                "two words",
                "http://192.168.1.20/board",
                "http://192.168.1.20?x=1",
                "http://192.168.1.20#x",
                "http://me:secret@192.168.1.20",
                "192.168.1.20:0",
                "192.168.1.20:70000"
            })
    void anythingElseIsRefused(String typed) {
        assertThatThrownBy(() -> PlayerAddress.normalize(typed))
                .isInstanceOf(InvalidBrandingException.class)
                .hasMessage("Write the address like http://192.168.1.20, without anything after it");
    }

    @ParameterizedTest
    @ValueSource(ints = 200)
    void anAddressTooLongToStoreIsRefused(int length) {
        assertThatThrownBy(() -> PlayerAddress.normalize("a".repeat(length)))
                .isInstanceOf(InvalidBrandingException.class);
    }
}
