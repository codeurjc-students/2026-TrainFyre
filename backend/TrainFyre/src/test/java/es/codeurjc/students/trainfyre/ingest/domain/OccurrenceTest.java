package es.codeurjc.students.trainfyre.ingest.domain;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Duration;
import java.time.ZonedDateTime;



class OccurrenceTest {

    private ZonedDateTime timestamp = ZonedDateTime.parse("2026-01-01T10:00:00Z");
    private Duration duration = Duration.ofMinutes(30);

    @Test
    void shouldRejectNullTimestamp(){
        assertThrows(IllegalArgumentException.class, () ->{
           new Occurrence(null, duration);
        });
    }

    @Test
    void durationShouldBeZeroIfNull(){
        Occurrence occurrence = new Occurrence(timestamp, null);
        assertEquals(Duration.ZERO, occurrence.duration());
    }

    @Test
    void durationShouldNotBeNegative(){
        assertThrows(IllegalArgumentException.class, () -> {
            new Occurrence(timestamp, Duration.ofMinutes(-2));
        });
    }

    @Test
    void shouldReturnInstantaneusIfDurationIsZero(){
        Occurrence occurrence = new Occurrence(timestamp, Duration.ZERO);
        assertEquals(true, occurrence.isInstantaneous());
    }

    @Test
    void shouldReturnEndTime(){
        Occurrence occurrence = new Occurrence(timestamp, duration);
        assertEquals(timestamp.plus(duration), occurrence.endsAt());
    }

    @Test
    void shouldHaveAKnownEndUnlessItSaysOtherwise(){
        assertEquals(false, new Occurrence(timestamp, duration).openEnded());
        assertEquals(true, new Occurrence(timestamp, duration, true).openEnded());
    }
}
