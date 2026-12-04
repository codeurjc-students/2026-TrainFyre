package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.simulated;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportIncidenceUseCase;
import es.codeurjc.students.trainfyre.ingest.domain.AffectedNetwork;
import es.codeurjc.students.trainfyre.ingest.domain.Cause;
import es.codeurjc.students.trainfyre.ingest.domain.Classification;
import es.codeurjc.students.trainfyre.ingest.domain.Description;
import es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported;
import es.codeurjc.students.trainfyre.ingest.domain.Occurrence;
import es.codeurjc.students.trainfyre.ingest.domain.Severity;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.IncidencePoller;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Reports a few fictional incidences on the maps of the development seed, to see the ingestion working
 * without a real data source. Their external ids never change, so each poll updates them instead of creating
 * new ones. Each poll restarts them at the current time for ten minutes (the informational one is instantaneous),
 * so they are always active and always change. Set {@code trainfyre.ingest.simulated.enabled=false} to switch
 * it off, for instance when the seed has no maps.
 */
@Slf4j
@Component
@Profile("dev")
@ConditionalOnProperty(name = "trainfyre.ingest.simulated.enabled", havingValue = "true", matchIfMissing = true)
@PrimaryAdapter
@AllArgsConstructor
public class SimulatedIncidencePoller implements IncidencePoller {

    private static final String SEED_PROVIDER = "seed";
    private static final String EMT_PROVIDER = "emt-madrid";
    private static final String RENFE_PROVIDER = "renfe";
    private static final Duration ACTIVE_FOR = Duration.ofMinutes(10);

    private static final List<Scenario> SCENARIOS = List.of(
            new Scenario("simulated-metro-l6", SEED_PROVIDER, "1", List.of("106"), "Retrasos en la línea 6",
                    "Trenes con retrasos entre Nuevos Ministerios y Príncipe Pío.", Severity.MODERATE, Cause.TECHNICAL_PROBLEM),
            new Scenario("simulated-metro-l3", SEED_PROVIDER, "1", List.of("103"), "Avería de señalización en la línea 3",
                    "Circulación lenta entre Sol y Legazpi.", Severity.HIGH, Cause.TECHNICAL_PROBLEM),
            new Scenario("simulated-bus-27", EMT_PROVIDER, "madrid", List.of("027"), "Desvío de la línea 27 por obras",
                    "El autobús no pasa por la calle de Alcalá.", Severity.LOW, Cause.MAINTENANCE),
            new Scenario("simulated-cercanias-c4", RENFE_PROVIDER, "10", List.of("C4"), "Servicio interrumpido en C4",
                    "Sin trenes entre Alcobendas y Chamartín.", Severity.CRITICAL, Cause.STRIKE),
            new Scenario("simulated-cercanias-c1-c2", RENFE_PROVIDER, "10", List.of("C1", "C2"), "Obras nocturnas en C1 y C2",
                    "Aviso de obras previstas esta noche.", Severity.INFORMATIONAL, Cause.MAINTENANCE));

    private final ReportIncidenceUseCase reportIncidenceUseCase;
    private final Clock clock;

    /**
     * Reports every scenario as starting now and lasting ten minutes, so they are always active and every poll
     * changes them. A failure with one of them is logged and does not stop the rest.
     */
    @Scheduled(
            fixedDelayString = "${trainfyre.ingest.simulated.interval:PT1M}",
            initialDelayString = "${trainfyre.ingest.simulated.initial-delay:PT30S}")
    @Override
    public void poll() {
        ZonedDateTime now = clock.instant().atZone(clock.getZone()).truncatedTo(ChronoUnit.SECONDS);

        SCENARIOS.forEach(scenario -> report(scenario, now));
    }

    private void report(Scenario scenario, ZonedDateTime startedAt) {
        try {
            reportIncidenceUseCase.execute(scenario.toReport(startedAt, ACTIVE_FOR));
        } catch (RuntimeException e) {
            log.warn("The simulated incidence {} could not be reported", scenario.externalId(), e);
        }
    }

    private record Scenario(String externalId, String provider, String mapExternalId, List<String> lineExternalIds, String name,
                            String summary, Severity severity, Cause cause) {

        IncidenceReported toReport(ZonedDateTime startedAt, Duration activeFor) {
            Duration duration = severity == Severity.INFORMATIONAL ? Duration.ZERO : activeFor;

            return new IncidenceReported(
                    provider,
                    externalId,
                    new AffectedNetwork(mapExternalId, lineExternalIds),
                    new Occurrence(startedAt, duration),
                    new Description(name, summary),
                    new Classification(severity, cause));
        }
    }
}
