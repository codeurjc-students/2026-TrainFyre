package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticFixtures.zip;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ServiceCalendarTest {

    private static final String CALENDAR = "service_id,monday,tuesday,wednesday,thursday,friday,saturday,sunday,start_date,end_date\n"
            + "WORK,1,1,1,1,1,0,0,20261228,20270110\n"
            + "FESTIVE ,0,0,0,0,0,0,1,20261228,20270110\n";
    private static final String EXCEPTIONS = "service_id,date,exception_type\n"
            + "WORK,20270101,2\n"
            + "FESTIVE,20270101,1\n";

    private static ServiceCalendar read(Map<String, String> files) throws IOException {
        return ServiceCalendar.read(zip(files));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({
            "a day of the week of the service,     WORK,    2026-12-28, true",
            "another day of the week,              WORK,    2027-01-02, false",
            "the last day,                         FESTIVE, 2027-01-10, true",
            "before the first day,                 WORK,    2026-12-25, false",
            "after the last day,                   WORK,    2027-01-11, false",
            "a day that is removed,                WORK,    2027-01-01, false",
            "a day that is added,                  FESTIVE, 2027-01-01, true",
            "a service that is not in the files,   OTHER,   2026-12-28, false"
    })
    void shouldRunOnTheDaysOfTheWeekBetweenItsDatesWithTheExceptions(String scenario, String service, LocalDate day, boolean runs) throws IOException {
        ServiceCalendar calendar = read(Map.of("calendar.txt", CALENDAR, "calendar_dates.txt", EXCEPTIONS));

        assertThat(calendar.runsOn(service, day)).isEqualTo(runs);
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({
            "the last day of the week that it runs, WORK,          2027-01-08",
            "the last one of all the services,      WORK;FESTIVE,  2027-01-10",
            "an added day after its dates,          EXTRA,         2027-02-01",
            "the last day is removed,               SHORTENED,     2027-01-07"
    })
    void shouldEndOnTheLastDayThatAServiceWithTripsRuns(String scenario, String services, LocalDate last) throws IOException {
        ServiceCalendar calendar = read(Map.of(
                "calendar.txt", CALENDAR + "EXTRA,1,0,0,0,0,0,0,20261228,20270110\nSHORTENED,1,1,1,1,1,0,0,20261228,20270110\n",
                "calendar_dates.txt", EXCEPTIONS + "EXTRA,20270201,1\nSHORTENED,20270108,2\n"));

        assertThat(calendar.lastDayOf(Set.of(services.split(";")))).contains(last);
    }

    @Test
    void shouldHaveNoLastDayWhenNoServiceHasTrips() throws IOException {
        assertThat(read(Map.of("calendar.txt", CALENDAR)).lastDayOf(Set.of("OTHER"))).isEmpty();
    }

    @Test
    void shouldReadAFeedThatOnlyHasTheDaysOfTheWeek() throws IOException {
        assertThat(read(Map.of("calendar.txt", CALENDAR)).runsOn("WORK", LocalDate.of(2027, 1, 1))).isTrue();
    }

    @Test
    void shouldReadAFeedThatListsEveryDay() throws IOException {
        ServiceCalendar calendar = read(Map.of("calendar_dates.txt", EXCEPTIONS));

        assertThat(calendar.runsOn("FESTIVE", LocalDate.of(2027, 1, 1))).isTrue();
        assertThat(calendar.runsOn("FESTIVE", LocalDate.of(2027, 1, 3))).isFalse();
    }

    @Test
    void shouldIgnoreTheBlankLinesOfTheFiles() throws IOException {
        ServiceCalendar calendar = read(Map.of("calendar.txt", CALENDAR + "\n", "calendar_dates.txt", EXCEPTIONS + "\n"));

        assertThat(calendar.runsOn("WORK", LocalDate.of(2026, 12, 28))).isTrue();
    }

    static Stream<Arguments> incompleteFeeds() {
        return Stream.of(
                Arguments.of("no calendar", Map.of("routes.txt", "route_id\n")),
                Arguments.of("a calendar without dates", Map.of("calendar.txt", "service_id,monday\nWORK,1\n")),
                Arguments.of("exceptions without type", Map.of("calendar_dates.txt", "service_id,date\nWORK,20270101\n")),
                Arguments.of("a date that cannot be read", Map.of("calendar_dates.txt", "service_id,date,exception_type\nWORK,tomorrow,1\n")));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("incompleteFeeds")
    void shouldFailInsteadOfSayingThatThereIsNoService(String scenario, Map<String, String> files) {
        assertThatThrownBy(() -> read(files)).isInstanceOf(IOException.class);
    }
}
