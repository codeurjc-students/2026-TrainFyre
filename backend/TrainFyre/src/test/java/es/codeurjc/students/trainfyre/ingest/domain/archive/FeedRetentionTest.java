package es.codeurjc.students.trainfyre.ingest.domain.archive;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static es.codeurjc.students.trainfyre.ingest.domain.archive.FeedKind.TIMETABLE;
import static es.codeurjc.students.trainfyre.ingest.domain.archive.FeedKind.TRIP_UPDATES;
import static es.codeurjc.students.trainfyre.ingest.domain.archive.FeedKind.VEHICLE_POSITIONS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FeedRetentionTest {

    private static final Instant NOW = Instant.parse("2026-12-27T12:00:00Z");
    private static final Duration A_SECOND = Duration.ofSeconds(1);
    private static final long MAX_SIZE = 100;

    private final FeedRetention retention = new FeedRetention(7, MAX_SIZE);

    private static ArchivedFeed feed(String provider, FeedKind kind, Duration age, long size) {
        return new ArchivedFeed(new FeedReading(new FeedSource(provider, kind), NOW.minus(age)), size);
    }

    private static ArchivedFeed renfe(FeedKind kind, Duration age) {
        return feed("renfe", kind, age, 1);
    }

    @ParameterizedTest(name = "{0} days, {1} bytes")
    @CsvSource({"0, 1", "-1, 1", "1, 0", "1, -1"})
    void shouldRejectLimitsThatAreNotPositive(int days, long maxSize) {
        assertThatThrownBy(() -> new FeedRetention(days, maxSize)).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(value = FeedKind.class, names = {"VEHICLE_POSITIONS", "TRIP_UPDATES"})
    void shouldDeleteThePositionsAndForecastsThatAreOlderThanTheDaysOfDetail(FeedKind kind) {
        ArchivedFeed old = renfe(kind, Duration.ofDays(7).plus(A_SECOND));
        ArchivedFeed justInTime = renfe(kind, Duration.ofDays(7));

        assertThat(retention.expired(List.of(old, justInTime), NOW)).containsExactly(old.reading());
    }

    @Test
    void shouldDeleteATimetableOneDayAfterTheDaysOfDetailSinceAnotherReplacedIt() {
        ArchivedFeed replacedLongAgo = renfe(TIMETABLE, Duration.ofDays(40));
        ArchivedFeed replacedJustInTime = renfe(TIMETABLE, Duration.ofDays(8).plus(A_SECOND));
        ArchivedFeed second = renfe(TIMETABLE, Duration.ofDays(8));
        ArchivedFeed current = renfe(TIMETABLE, Duration.ofDays(1));

        assertThat(retention.expired(List.of(current, second, replacedJustInTime, replacedLongAgo), NOW))
                .containsExactly(replacedLongAgo.reading());
    }

    @Test
    void shouldNeverDeleteTheCurrentTimetableOfAProviderHoweverOldOrBigItIs() {
        ArchivedFeed renfe = feed("renfe", TIMETABLE, Duration.ofDays(400), MAX_SIZE);
        ArchivedFeed metro = feed("metro-madrid", TIMETABLE, Duration.ofDays(300), MAX_SIZE);

        assertThat(retention.expired(List.of(renfe, metro), NOW)).isEmpty();
    }

    @Test
    void shouldDeleteTheOldestReadingsUntilTheRestFitInTheMaximumSize() {
        ArchivedFeed current = feed("renfe", TIMETABLE, Duration.ofDays(6), 40);
        ArchivedFeed oldest = feed("renfe", VEHICLE_POSITIONS, Duration.ofDays(5), 30);
        ArchivedFeed second = feed("renfe", TRIP_UPDATES, Duration.ofDays(4), 30);
        ArchivedFeed third = feed("renfe", VEHICLE_POSITIONS, Duration.ofDays(3), 30);
        ArchivedFeed newest = feed("renfe", TRIP_UPDATES, Duration.ofDays(2), 30);

        assertThat(retention.expired(List.of(newest, third, second, oldest, current), NOW))
                .containsExactly(oldest.reading(), second.reading());
    }

    @Test
    void shouldAlsoDeleteBySizeATimetableThatWasReplaced() {
        ArchivedFeed replaced = feed("renfe", TIMETABLE, Duration.ofDays(3), 60);
        ArchivedFeed current = feed("renfe", TIMETABLE, Duration.ofDays(1), 60);

        assertThat(retention.expired(List.of(current, replaced), NOW)).containsExactly(replaced.reading());
    }

    @Test
    void shouldNotDeleteBySizeWhatFitsOnceTheOldReadingsAreGone() {
        ArchivedFeed replacedYesterday = feed("renfe", TIMETABLE, Duration.ofDays(30), 50);
        ArchivedFeed oldPositions = feed("renfe", VEHICLE_POSITIONS, Duration.ofDays(8), 90);
        ArchivedFeed current = feed("renfe", TIMETABLE, Duration.ofDays(1), 50);

        assertThat(retention.expired(List.of(replacedYesterday, oldPositions, current), NOW))
                .containsExactly(oldPositions.reading());
    }

    @Test
    void shouldDeleteNothingWhenThereIsNothing() {
        assertThat(retention.expired(List.of(), NOW)).isEmpty();
    }
}
