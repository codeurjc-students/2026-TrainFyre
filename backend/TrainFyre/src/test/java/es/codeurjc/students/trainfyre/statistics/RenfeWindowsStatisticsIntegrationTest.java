package es.codeurjc.students.trainfyre.statistics;

import com.google.transit.realtime.GtfsRealtime.Alert;
import com.google.transit.realtime.GtfsRealtime.EntitySelector;
import com.google.transit.realtime.GtfsRealtime.TimeRange;
import com.google.transit.realtime.GtfsRealtime.TranslatedString;
import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportIncidenceUseCase;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.renfe.RenfeAlertMapping;
import es.codeurjc.students.trainfyre.network.application.port.in.UpsertTransportMapUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.command.UpsertTransportMapCommand;
import es.codeurjc.students.trainfyre.network.domain.DataSource;
import es.codeurjc.students.trainfyre.network.domain.Line;
import es.codeurjc.students.trainfyre.network.domain.LineName;
import es.codeurjc.students.trainfyre.network.domain.LineType;
import es.codeurjc.students.trainfyre.network.domain.MapMetadata;
import es.codeurjc.students.trainfyre.statistics.application.port.in.GetStatisticUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.RunStatisticsCycleUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.RunStatisticsCycleCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetStatisticQuery;
import es.codeurjc.students.trainfyre.statistics.application.port.out.TrackedMapPort;
import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceMetrics;
import es.codeurjc.students.trainfyre.statistics.domain.MapTarget;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** From the feed to the statistics: a Renfe notice of several days is read while its days go by. */
@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@Import(RenfeWindowsStatisticsIntegrationTest.DatabaseConfiguration.class)
class RenfeWindowsStatisticsIntegrationTest {

    private static final String NUCLEUS = "10";
    private static final Instant NEXT_MONDAY = Instant.parse("2026-03-23T09:00:00Z");
    private static final Alert THREE_DAYS_CUT = Alert.newBuilder()
            .setDescriptionText(TranslatedString.newBuilder().addTranslation(TranslatedString.Translation.newBuilder()
                    .setLanguage("es")
                    .setText("Por obras, del 17 al 19 de marzo de 05:00 a 08:00h, los trenes no prestarán servicio entre Atocha y Sol.")))
            .addActivePeriod(TimeRange.newBuilder().setStart(Instant.parse("2026-03-10T10:00:00Z").getEpochSecond()))
            .addInformedEntity(EntitySelector.newBuilder().setRouteId("10T0007C3"))
            .build();

    @Autowired
    private UpsertTransportMapUseCase upsertTransportMapUseCase;
    @Autowired
    private ReportIncidenceUseCase reportIncidenceUseCase;
    @Autowired
    private RunStatisticsCycleUseCase runStatisticsCycleUseCase;
    @Autowired
    private GetStatisticUseCase getStatisticUseCase;
    @Autowired
    private TrackedMapPort trackedMapPort;

    @Test
    void shouldCountACutOfThreeDaysInTheStatisticsOfEachDay() {
        upsertTransportMapUseCase.execute(new UpsertTransportMapCommand(
                new MapMetadata(new DataSource(RenfeAlertMapping.PROVIDER_ID, NUCLEUS), "Cercanías Madrid", ZoneId.of("Europe/Madrid"), "ES", null),
                List.of(Line.createLine("C3", new LineName("C3", "Cercanías C3"), LineType.RAIL, null)), NEXT_MONDAY));

        List.of("2026-03-16T12:00:00Z", "2026-03-17T06:00:00Z", "2026-03-17T12:00:00Z", "2026-03-18T12:00:00Z", "2026-03-19T12:00:00Z")
                .forEach(this::readTheFeedAt);
        runStatisticsCycleUseCase.execute(new RunStatisticsCycleCommand(NEXT_MONDAY));

        assertThat(List.of(17, 18, 19)).allSatisfy(day -> {
            assertThat(metricsOf(day).incidenceCount()).isEqualTo(1);
            assertThat(metricsOf(day).totalDuration()).isEqualTo(Duration.ofHours(3));
        });
        assertThat(List.of(16, 20)).allSatisfy(day -> assertThat(metricsOf(day)).isEqualTo(IncidenceMetrics.empty()));
    }

    private void readTheFeedAt(String now) {
        new RenfeAlertMapping(Clock.fixed(Instant.parse(now), ZoneOffset.UTC), RenfeAlertMapping.DEFAULT_FEED_URL)
                .toReports("AVISO_1", THREE_DAYS_CUT)
                .forEach(reportIncidenceUseCase::execute);
    }

    private IncidenceMetrics metricsOf(int day) {
        UUID mapId = trackedMapPort.findActiveBySource(RenfeAlertMapping.PROVIDER_ID, NUCLEUS).orElseThrow().mapId();

        return getStatisticUseCase.execute(new GetStatisticQuery(
                new StatisticKey(new MapTarget(mapId), Granularity.DAY, LocalDate.of(2026, 3, day)))).metrics();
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
