package es.codeurjc.students.trainfyre.security.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ClientAddressTest {

    @ParameterizedTest(name = "{0} and {1}: {2}")
    @CsvSource({
            "203.0.113.7, 203.0.113.7, true",
            "203.0.113.7, 203.0.113.8, false",
            "203.0.113.7, ::ffff:203.0.113.7, true",
            "2001:db8:1:2::1, 2001:db8:1:2:ffff::9, true",
            "2001:db8:1:2::1, 2001:db8:1:3::1, false",
    })
    void shouldTellTheNetworksOfTheCustomersApart(String one, String another, boolean same) {
        assertThat(ClientAddress.of(one).equals(ClientAddress.of(another))).isEqualTo(same);
    }

    @ParameterizedTest
    @ValueSource(strings = {"203.0.113.7", "2001:db8:1:2::1"})
    void shouldIdentifyWhoAsksByAPublicAddress(String address) {
        assertThat(ClientAddress.of(address).identifiable()).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"127.0.0.1", "::1", "10.0.0.1", "172.18.0.1", "192.168.1.20", "169.254.1.1", "fe80::1", "fd12:3456::1"})
    void shouldNotIdentifyWhoAsksByAnAddressThatIsNotPublic(String address) {
        assertThat(ClientAddress.of(address).identifiable()).isFalse();
    }

    @Test
    void shouldRejectWhatIsNotAnAddress() {
        assertThatThrownBy(() -> ClientAddress.of("trainfyre.live")).isInstanceOf(IllegalArgumentException.class);
    }
}
