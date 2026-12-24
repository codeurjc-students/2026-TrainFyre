package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.event;

import es.codeurjc.students.trainfyre.common.UpsertResult;
import es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported;
import es.codeurjc.students.trainfyre.statistics.application.port.in.UpsertIncidenceUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.UpsertIncidenceCommand;
import es.codeurjc.students.trainfyre.statistics.domain.AffectedNetwork;
import es.codeurjc.students.trainfyre.statistics.domain.Cause;
import es.codeurjc.students.trainfyre.statistics.domain.Classification;
import es.codeurjc.students.trainfyre.statistics.domain.ConcurrentIncidenceUpdateException;
import es.codeurjc.students.trainfyre.statistics.domain.Description;
import es.codeurjc.students.trainfyre.statistics.domain.Occurrence;
import es.codeurjc.students.trainfyre.statistics.domain.Severity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.event.EventListener;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.time.Duration;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.ingest.IncidenceReportedTestBuilder.anIncidenceReported;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IncidenceReportedListenerTest {

    private static final ZonedDateTime START = ZonedDateTime.parse("2026-01-01T10:00:00Z");

    @Mock
    private UpsertIncidenceUseCase upsertIncidenceUseCase;
    private IncidenceReportedListener listener;

    @BeforeEach
    void setUp() {
        listener = new IncidenceReportedListener(upsertIncidenceUseCase);
    }

    static Stream<Arguments> reportsAndTheirCommands() {
        return Stream.of(
                Arguments.of("default report",
                        anIncidenceReported().build(),
                        new UpsertIncidenceCommand("ext-1",
                                new AffectedNetwork("renfe", "map-1", List.of("line-1", "line-2")),
                                new Occurrence(START, Duration.ofMinutes(30)),
                                new Description("Train failure", "The train's engine has broken down and won't start."),
                                new Classification(Severity.MODERATE, Cause.MEDICAL_EMERGENCY))),
                Arguments.of("another provider, one line and another classification",
                        anIncidenceReported().withProvider("metro").withExternalId("m-7")
                                .withAffectedNetwork(new es.codeurjc.students.trainfyre.ingest.domain.AffectedNetwork("map-9", List.of("L3")))
                                .withClassification(new es.codeurjc.students.trainfyre.ingest.domain.Classification(
                                        es.codeurjc.students.trainfyre.ingest.domain.Severity.CRITICAL,
                                        es.codeurjc.students.trainfyre.ingest.domain.Cause.STRIKE))
                                .build(),
                        new UpsertIncidenceCommand("m-7",
                                new AffectedNetwork("metro", "map-9", List.of("L3")),
                                new Occurrence(START, Duration.ofMinutes(30)),
                                new Description("Train failure", "The train's engine has broken down and won't start."),
                                new Classification(Severity.CRITICAL, Cause.STRIKE))),
                Arguments.of("report without a known end",
                        anIncidenceReported()
                                .withOccurrence(new es.codeurjc.students.trainfyre.ingest.domain.Occurrence(START, Duration.ofHours(2), true))
                                .build(),
                        new UpsertIncidenceCommand("ext-1",
                                new AffectedNetwork("renfe", "map-1", List.of("line-1", "line-2")),
                                new Occurrence(START, Duration.ofHours(2), true),
                                new Description("Train failure", "The train's engine has broken down and won't start."),
                                new Classification(Severity.MODERATE, Cause.MEDICAL_EMERGENCY))),
                Arguments.of("informational report without duration",
                        anIncidenceReported()
                                .withOccurrence(new es.codeurjc.students.trainfyre.ingest.domain.Occurrence(START, Duration.ZERO))
                                .withClassification(new es.codeurjc.students.trainfyre.ingest.domain.Classification(
                                        es.codeurjc.students.trainfyre.ingest.domain.Severity.INFORMATIONAL,
                                        es.codeurjc.students.trainfyre.ingest.domain.Cause.HOLIDAY))
                                .build(),
                        new UpsertIncidenceCommand("ext-1",
                                new AffectedNetwork("renfe", "map-1", List.of("line-1", "line-2")),
                                new Occurrence(START, Duration.ZERO),
                                new Description("Train failure", "The train's engine has broken down and won't start."),
                                new Classification(Severity.INFORMATIONAL, Cause.HOLIDAY)))
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("reportsAndTheirCommands")
    void shouldUpsertTheIncidenceWithTheDataOfTheReport(String scenario, IncidenceReported report, UpsertIncidenceCommand expected) {
        listener.onIncidenceReported(report);

        assertThat(capturedCommand()).isEqualTo(expected);
    }

    @ParameterizedTest(name = "severity={0}")
    @EnumSource(es.codeurjc.students.trainfyre.ingest.domain.Severity.class)
    void shouldTranslateEverySeverityOfTheReportByName(es.codeurjc.students.trainfyre.ingest.domain.Severity severity) {
        Duration duration = severity == es.codeurjc.students.trainfyre.ingest.domain.Severity.INFORMATIONAL
                ? Duration.ZERO : Duration.ofMinutes(5);
        IncidenceReported report = anIncidenceReported()
                .withOccurrence(new es.codeurjc.students.trainfyre.ingest.domain.Occurrence(START, duration))
                .withClassification(new es.codeurjc.students.trainfyre.ingest.domain.Classification(
                        severity, es.codeurjc.students.trainfyre.ingest.domain.Cause.OTHER))
                .build();

        listener.onIncidenceReported(report);

        assertThat(capturedCommand().classification().severity().name()).isEqualTo(severity.name());
    }

    @ParameterizedTest(name = "cause={0}")
    @EnumSource(es.codeurjc.students.trainfyre.ingest.domain.Cause.class)
    void shouldTranslateEveryCauseOfTheReportByName(es.codeurjc.students.trainfyre.ingest.domain.Cause cause) {
        IncidenceReported report = anIncidenceReported()
                .withClassification(new es.codeurjc.students.trainfyre.ingest.domain.Classification(
                        es.codeurjc.students.trainfyre.ingest.domain.Severity.LOW, cause))
                .build();

        listener.onIncidenceReported(report);

        assertThat(capturedCommand().classification().cause().name()).isEqualTo(cause.name());
    }

    private UpsertIncidenceCommand capturedCommand() {
        ArgumentCaptor<UpsertIncidenceCommand> captor = ArgumentCaptor.forClass(UpsertIncidenceCommand.class);
        verify(upsertIncidenceUseCase).execute(captor.capture());
        return captor.getValue();
    }

    @ParameterizedTest(name = "result={0}")
    @EnumSource(UpsertResult.class)
    void shouldNotFailWhateverTheUpsertResultIs(UpsertResult result) {
        when(upsertIncidenceUseCase.execute(any(UpsertIncidenceCommand.class))).thenReturn(result);

        assertThatCode(() -> listener.onIncidenceReported(anIncidenceReported().build())).doesNotThrowAnyException();
    }

    static Stream<RuntimeException> failuresOfTheUpsert() {
        return Stream.of(
                new IllegalStateException("the upsert failed"),
                new ConcurrentIncidenceUpdateException("ext-1"));
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @MethodSource("failuresOfTheUpsert")
    void shouldLetTheFailuresOfTheUpsertReachTheCaller(RuntimeException failure) {
        doThrow(failure).when(upsertIncidenceUseCase).execute(any(UpsertIncidenceCommand.class));

        assertThatThrownBy(() -> listener.onIncidenceReported(anIncidenceReported().build())).isSameAs(failure);
    }

    @Test
    void shouldRejectNullEventWithoutUpserting() {
        assertThatThrownBy(() -> listener.onIncidenceReported(null)).isInstanceOf(NullPointerException.class);

        verifyNoInteractions(upsertIncidenceUseCase);
    }

    @Test
    void shouldListenToIncidenceReportedEventsWithAMethodSpringCanInvokeThroughAProxy() throws NoSuchMethodException {
        Method method = IncidenceReportedListener.class.getDeclaredMethod("onIncidenceReported", IncidenceReported.class);

        assertThat(method.getAnnotation(EventListener.class)).isNotNull();
        assertThat(Modifier.isPrivate(method.getModifiers())).isFalse();
    }
}
