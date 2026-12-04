package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.simulated;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportIncidenceUseCase;
import es.codeurjc.students.trainfyre.ingest.domain.AffectedNetwork;
import es.codeurjc.students.trainfyre.ingest.domain.Cause;
import es.codeurjc.students.trainfyre.ingest.domain.Classification;
import es.codeurjc.students.trainfyre.ingest.domain.Description;
import es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported;
import es.codeurjc.students.trainfyre.ingest.domain.Occurrence;
import es.codeurjc.students.trainfyre.ingest.domain.Severity;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Reports a few fictional incidences on the maps of the development seed, to see the ingestion working
 * without a real data source. Their external ids never change, so each poll updates them instead of creating
 * new ones. Every hour they start again, and while the hour goes by their duration grows with the clock.
 */
@Slf4j
@Component
@Profile("dev")
@PrimaryAdapter
@AllArgsConstructor
public class SimulatedIncidencePoller {

    private static final String PROVIDER = "seed";

    private static final List<Scenario> SCENARIOS = List.of(
            new Scenario("simulated-metro-l6", "1", List.of("106"), "Retrasos en la línea 6",
                    "Trenes con retrasos entre Nuevos Ministerios y Príncipe Pío.", Severity.MODERATE, Cause.TECHNICAL_PROBLEM),
            new Scenario("simulated-metro-l3", "1", List.of("103"), "Avería de señalización en la línea 3",
                    "Circulación lenta entre Sol y Legazpi.", Severity.HIGH, Cause.TECHNICAL_PROBLEM),
            new Scenario("simulated-bus-27", "2", List.of("201"), "Desvío de la línea 27 por obras",
                    "El autobús no pasa por la calle de Alcalá.", Severity.LOW, Cause.MAINTENANCE),
            new Scenario("simulated-cercanias-c4", "3", List.of("304"), "Servicio interrumpido en C4",
                    "Sin trenes entre Alcobendas y Chamartín.", Severity.CRITICAL, Cause.STRIKE),
            new Scenario("simulated-cercanias-c1-c2", "3", List.of("301", "302"), "Obras nocturnas en C1 y C2",
                    "Aviso de obras previstas esta noche.", Severity.INFORMATIONAL, Cause.MAINTENANCE));

    private final ReportIncidenceUseCase reportIncidenceUseCase;
    private final Clock clock;

    /**
     * Reports every scenario with the duration it has reached at the current time. A failure with one of them
     * is logged and does not stop the rest.
     */
    @Scheduled(
            fixedDelayString = "${trainfyre.ingest.simulated.interval:PT1M}",
            initialDelayString = "${trainfyre.ingest.simulated.initial-delay:PT30S}")
    public void poll() {
        Instant now = clock.instant();
        ZonedDateTime hourStart = now.atZone(clock.getZone()).truncatedTo(ChronoUnit.HOURS);
        Duration elapsed = Duration.between(hourStart.toInstant(), now);

        SCENARIOS.forEach(scenario -> report(scenario, hourStart, elapsed));
    }

    private void report(Scenario scenario, ZonedDateTime startedAt, Duration elapsed) {
        try {
            reportIncidenceUseCase.execute(scenario.toReport(startedAt, elapsed));
        } catch (RuntimeException e) {
            log.warn("The simulated incidence {} could not be reported", scenario.externalId(), e);
        }
    }

    private record Scenario(String externalId, String mapExternalId, List<String> lineExternalIds, String name,
                            String summary, Severity severity, Cause cause) {

        IncidenceReported toReport(ZonedDateTime startedAt, Duration elapsed) {
            Duration duration = severity == Severity.INFORMATIONAL ? Duration.ZERO : elapsed;

            return new IncidenceReported(
                    PROVIDER,
                    externalId,
                    new AffectedNetwork(mapExternalId, lineExternalIds),
                    new Occurrence(startedAt, duration),
                    new Description(name, summary),
                    new Classification(severity, cause));
        }
    }
}
