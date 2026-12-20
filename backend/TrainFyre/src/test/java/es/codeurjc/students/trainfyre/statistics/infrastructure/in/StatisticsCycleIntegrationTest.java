package es.codeurjc.students.trainfyre.statistics.infrastructure.in;

import es.codeurjc.students.trainfyre.network.application.port.in.UpsertTransportMapUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.command.UpsertTransportMapCommand;
import es.codeurjc.students.trainfyre.network.domain.DataSource;
import es.codeurjc.students.trainfyre.network.domain.Line;
import es.codeurjc.students.trainfyre.network.domain.LineName;
import es.codeurjc.students.trainfyre.network.domain.LineType;
import es.codeurjc.students.trainfyre.network.domain.MapMetadata;
import es.codeurjc.students.trainfyre.statistics.application.port.in.CreateIncidenceUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.GetStatisticUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.RunStatisticsCycleUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.CreateIncidenceCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.RunStatisticsCycleCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetStatisticQuery;
import es.codeurjc.students.trainfyre.statistics.application.port.out.TrackedMapPort;
import es.codeurjc.students.trainfyre.statistics.domain.AffectedNetwork;
import es.codeurjc.students.trainfyre.statistics.domain.Cause;
import es.codeurjc.students.trainfyre.statistics.domain.Classification;
import es.codeurjc.students.trainfyre.statistics.domain.Description;
import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceMetrics;
import es.codeurjc.students.trainfyre.statistics.domain.LineTarget;
import es.codeurjc.students.trainfyre.statistics.domain.MapTarget;
import es.codeurjc.students.trainfyre.statistics.domain.Occurrence;
import es.codeurjc.students.trainfyre.statistics.domain.Severity;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticTarget;
import es.codeurjc.students.trainfyre.statistics.domain.TrackedMap;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The whole path with a real database: a map is stored in the network module, statistics learn about it through an
 * event, incidences are stored, and the cycle turns them into the statistics of the days and of the week.
 */
@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@Import(StatisticsCycleIntegrationTest.DatabaseConfiguration.class)
class StatisticsCycleIntegrationTest {

    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
    private static final Instant MONDAY = Instant.parse("2026-03-23T09:00:00Z");
    private static final LocalDate WEDNESDAY = LocalDate.of(2026, 3, 18);

    @Autowired
    private UpsertTransportMapUseCase upsertTransportMapUseCase;
    @Autowired
    private CreateIncidenceUseCase createIncidenceUseCase;
    @Autowired
    private RunStatisticsCycleUseCase runStatisticsCycleUseCase;
    @Autowired
    private GetStatisticUseCase getStatisticUseCase;
    @Autowired
    private TrackedMapPort trackedMapPort;

    @Test
    void shouldTurnTheIncidencesOfAMapIntoTheStatisticsOfItsDaysLinesAndWeek() {
        givenAMapWithTheLines("C1", "C2");
        givenAnIncidence(List.of("C1"), "2026-03-18T10:00:00+01:00", 60, Severity.HIGH, Cause.STRIKE);
        givenAnIncidence(List.of("C1", "C2"), "2026-03-18T22:00:00+01:00", 240, Severity.MODERATE, Cause.WEATHER);

        Integer stored = runStatisticsCycleUseCase.execute(new RunStatisticsCycleCommand(MONDAY));

        assertThat(stored).isEqualTo(7 * 3 + 3);
        IncidenceMetrics wednesday = metricsOf(mapTarget(), Granularity.DAY, WEDNESDAY);
        assertThat(wednesday.incidenceCount()).isEqualTo(2);
        assertThat(wednesday.countBySeverity()).containsEntry(Severity.HIGH, 1).containsEntry(Severity.MODERATE, 1);
        assertThat(wednesday.totalDuration()).isEqualTo(Duration.ofHours(3));
        IncidenceMetrics thursday = metricsOf(mapTarget(), Granularity.DAY, WEDNESDAY.plusDays(1));
        assertThat(thursday.incidenceCount()).isEqualTo(1);
        assertThat(thursday.totalDuration()).isEqualTo(Duration.ofHours(2));
        assertThat(metricsOf(mapTarget(), Granularity.DAY, WEDNESDAY.minusDays(1))).isEqualTo(IncidenceMetrics.empty());
        assertThat(metricsOf(lineTarget("C1"), Granularity.DAY, WEDNESDAY).incidenceCount()).isEqualTo(2);
        assertThat(metricsOf(lineTarget("C2"), Granularity.DAY, WEDNESDAY).incidenceCount()).isEqualTo(1);
        IncidenceMetrics week = metricsOf(mapTarget(), Granularity.WEEK, LocalDate.of(2026, 3, 16));
        assertThat(week.incidenceCount()).isEqualTo(3);
        assertThat(week.totalDuration()).isEqualTo(Duration.ofHours(5));
        assertThat(runStatisticsCycleUseCase.execute(new RunStatisticsCycleCommand(MONDAY))).isZero();
    }

    private void givenAMapWithTheLines(String... externalIds) {
        List<Line> lines = java.util.Arrays.stream(externalIds)
                .map(externalId -> Line.createLine(externalId, new LineName(externalId, "Cercanias " + externalId), LineType.RAIL, null))
                .toList();
        upsertTransportMapUseCase.execute(new UpsertTransportMapCommand(
                new MapMetadata(new DataSource("renfe", "madrid"), "Renfe Madrid", MADRID, "ES", null), lines, MONDAY));
    }

    private void givenAnIncidence(List<String> lines, String start, int minutes, Severity severity, Cause cause) {
        createIncidenceUseCase.execute(new CreateIncidenceCommand(
                new AffectedNetwork("renfe", "madrid", lines),
                new Occurrence(ZonedDateTime.parse(start), Duration.ofMinutes(minutes)),
                new Description("Incidence", "An incidence of the test"),
                new Classification(severity, cause)));
    }

    private StatisticTarget mapTarget() {
        return new MapTarget(tracked().mapId());
    }

    private StatisticTarget lineTarget(String lineExternalId) {
        TrackedMap map = tracked();
        return new LineTarget(map.mapId(), map.lineIdOf(lineExternalId).orElseThrow());
    }

    private TrackedMap tracked() {
        return trackedMapPort.findActiveBySource("renfe", "madrid").orElseThrow();
    }

    private IncidenceMetrics metricsOf(StatisticTarget target, Granularity granularity, LocalDate day) {
        return getStatisticUseCase.execute(new GetStatisticQuery(new StatisticKey(target, granularity, day))).metrics();
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class DatabaseConfiguration {

        @Bean
        @ServiceConnection
        PostgreSQLContainer postgres() {
            return new PostgreSQLContainer("postgres:18-alpine");
        }
    }
}
