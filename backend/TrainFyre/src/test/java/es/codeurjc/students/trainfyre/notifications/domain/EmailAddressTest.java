package es.codeurjc.students.trainfyre.notifications.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EmailAddressTest {

    private static final int MAX_LENGTH = 254;

    @Test
    void shouldRejectNullValue() {
        assertThatThrownBy(() -> new EmailAddress(null)).isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest(name = "[{index}] \"{0}\"")
    @ValueSource(strings = {"", " ", "\t\n"})
    void shouldRejectBlankValue(String blank) {
        assertThatThrownBy(() -> new EmailAddress(blank)).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest(name = "[{index}] \"{0}\"")
    @ValueSource(strings = {
            "plainaddress", "@example.com", "user@", "user@@example.com", "user@exa@mple.com",
            "user@example", "user@example.c", "user@.example.com", "user@example..com", "user@example.com.",
            ".user@example.com", "user.@example.com", "us..er@example.com", "us er@example.com",
            "user@exam ple.com", "user@example.com\r\nBcc: victim@example.com", "user@exam_ple.com", "user@example.c0m"
    })
    void shouldRejectValueThatIsNotAnEmailAddress(String invalid) {
        assertThatThrownBy(() -> new EmailAddress(invalid)).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @ValueSource(strings = {
            "user@example.com", "first.last@example.com", "user+alerts@example.com", "user_name-1@mail.example.co.uk",
            "u@ex-ample.es", "123@example.org"
    })
    void shouldAcceptValidEmailAddress(String valid) {
        assertThat(new EmailAddress(valid).value()).isEqualTo(valid);
    }

    @ParameterizedTest(name = "\"{0}\" -> {1}")
    @CsvSource(delimiter = '|', value = {
            "'  user@example.com  ' | user@example.com",
            "User@Example.COM       | user@example.com",
            "' First.Last@GMAIL.com'| first.last@gmail.com"
    })
    void shouldStoreTheAddressTrimmedAndInLowerCase(String raw, String normalised) {
        assertThat(new EmailAddress(raw).value()).isEqualTo(normalised);
    }

    @Test
    void shouldBeEqualToAnotherAddressThatOnlyDiffersInCaseOrSurroundingSpaces() {
        assertThat(new EmailAddress(" User@Example.com")).isEqualTo(new EmailAddress("user@example.com"));
    }

    @ParameterizedTest(name = "length={0}")
    @MethodSource("addressesUpToTheMaximumLength")
    void shouldAcceptAddressUpToTheMaximumLength(String address) {
        assertThat(new EmailAddress(address).value()).hasSizeLessThanOrEqualTo(MAX_LENGTH);
    }

    @Test
    void shouldRejectAddressLongerThanTheMaximumLength() {
        String tooLong = addressOfLength(MAX_LENGTH + 1);

        assertThatThrownBy(() -> new EmailAddress(tooLong)).isInstanceOf(IllegalArgumentException.class);
    }

    static Stream<String> addressesUpToTheMaximumLength() {
        return Stream.of(addressOfLength(MAX_LENGTH - 1), addressOfLength(MAX_LENGTH));
    }

    private static String addressOfLength(int length) {
        String domain = "@example.com";
        return "a".repeat(length - domain.length()) + domain;
    }
}
