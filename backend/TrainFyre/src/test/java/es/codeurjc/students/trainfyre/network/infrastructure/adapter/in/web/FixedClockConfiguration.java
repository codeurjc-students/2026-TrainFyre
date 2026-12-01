package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

/**
 * Replaces the clock of the web tests with one that always reads {@link #NOW}. The instant is taken when the
 * class is loaded, so the tokens issued with this clock are still valid for the real decoder.
 */
@TestConfiguration
class FixedClockConfiguration {

    static final Instant NOW = Instant.now();

    @Bean
    @Primary
    Clock fixedClock() {
        return Clock.fixed(NOW, ZoneOffset.UTC);
    }
}
