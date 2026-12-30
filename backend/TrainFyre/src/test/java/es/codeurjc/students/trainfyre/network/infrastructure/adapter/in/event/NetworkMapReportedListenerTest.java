package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.event;

import es.codeurjc.students.trainfyre.common.UpsertResult;
import es.codeurjc.students.trainfyre.ingest.domain.LineColors;
import es.codeurjc.students.trainfyre.ingest.domain.LineName;
import es.codeurjc.students.trainfyre.ingest.domain.MapDescription;
import es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported;
import es.codeurjc.students.trainfyre.ingest.domain.ReportedLine;
import es.codeurjc.students.trainfyre.ingest.domain.TransportMode;
import es.codeurjc.students.trainfyre.network.application.port.in.UpsertTransportMapUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.command.UpsertTransportMapCommand;
import es.codeurjc.students.trainfyre.network.domain.ConcurrentMapUpdateException;
import es.codeurjc.students.trainfyre.network.domain.DataSource;
import es.codeurjc.students.trainfyre.network.domain.GeoPoint;
import es.codeurjc.students.trainfyre.network.domain.HexColor;
import es.codeurjc.students.trainfyre.network.domain.Line;
import es.codeurjc.students.trainfyre.network.domain.LineGeometry;
import es.codeurjc.students.trainfyre.network.domain.LinePath;
import es.codeurjc.students.trainfyre.network.domain.LineStops;
import es.codeurjc.students.trainfyre.network.domain.LineType;
import es.codeurjc.students.trainfyre.network.domain.MapBounds;
import es.codeurjc.students.trainfyre.network.domain.MapMetadata;
import es.codeurjc.students.trainfyre.network.domain.Stop;
import es.codeurjc.students.trainfyre.network.domain.StopSequence;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.event.EventListener;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.net.URI;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.ingest.NetworkMapReportedTestBuilder.aLine;
import static es.codeurjc.students.trainfyre.ingest.NetworkMapReportedTestBuilder.aLineWithStops;
import static es.codeurjc.students.trainfyre.ingest.NetworkMapReportedTestBuilder.aNetworkMapReported;
import static es.codeurjc.students.trainfyre.ingest.NetworkMapReportedTestBuilder.aStop;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NetworkMapReportedListenerTest {

    private static final Instant NOW = Instant.parse("2026-12-04T10:00:00Z");

    @Mock
    private UpsertTransportMapUseCase upsertTransportMapUseCase;
    private NetworkMapReportedListener listener;

    @BeforeEach
    void setUp() {
        listener = new NetworkMapReportedListener(upsertTransportMapUseCase, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private UpsertTransportMapCommand capturedCommand() {
        ArgumentCaptor<UpsertTransportMapCommand> captor = ArgumentCaptor.forClass(UpsertTransportMapCommand.class);
        verify(upsertTransportMapUseCase).execute(captor.capture());
        return captor.getValue();
    }

    @Test
    void shouldUpsertTheMapWithTheSourceAndTheMetadataOfTheReport() {
        MapDescription description = new MapDescription("EMT Madrid", ZoneId.of("Europe/Madrid"), "ES", URI.create("https://www.emtmadrid.es"));

        listener.onNetworkMapReported(aNetworkMapReported().withProvider("emt-madrid").withExternalId("madrid").withDescription(description).build());

        assertThat(capturedCommand().mapMetadata()).isEqualTo(new MapMetadata(
                new DataSource("emt-madrid", "madrid"), "EMT Madrid", ZoneId.of("Europe/Madrid"), "ES", URI.create("https://www.emtmadrid.es")));
    }

    @Test
    void shouldUpsertTheMapWithoutCountryNorWebsiteWhenTheReportHasNone() {
        MapDescription description = new MapDescription("EMT Madrid", ZoneId.of("Europe/Madrid"), null, null);

        listener.onNetworkMapReported(aNetworkMapReported().withDescription(description).build());

        assertThat(capturedCommand().mapMetadata().country()).isNull();
        assertThat(capturedCommand().mapMetadata().website()).isNull();
    }

    @Test
    void shouldUpsertEveryLineWithItsExternalIdNameModeAndColors() {
        ReportedLine line = new ReportedLine("027", new LineName("27", "Embajadores - Castilla"), TransportMode.BUS, new LineColors("0178BC", "FFFFFF"));

        listener.onNetworkMapReported(aNetworkMapReported().withLines(List.of(line, aLine("044", "44", "Cibeles - Hortaleza"))).build());

        List<Line> lines = List.copyOf(capturedCommand().lines());
        assertThat(lines).extracting(Line::getExternalId).containsExactly("027", "044");
        assertThat(lines.getFirst().getName()).isEqualTo(new es.codeurjc.students.trainfyre.network.domain.LineName("27", "Embajadores - Castilla"));
        assertThat(lines.getFirst().getType()).isEqualTo(LineType.BUS);
        assertThat(lines.getFirst().getColors()).isEqualTo(new es.codeurjc.students.trainfyre.network.domain.LineColors(new HexColor("0178BC"), new HexColor("FFFFFF")));
        assertThat(lines).allSatisfy(mapped -> assertThat(mapped.getId()).isNull());
    }

    @Test
    void shouldLeaveTheDefaultColorsToTheLineWhenTheReportHasNone() {
        ReportedLine line = new ReportedLine("027", new LineName("27", "Name"), TransportMode.BUS, null);

        listener.onNetworkMapReported(aNetworkMapReported().withLines(List.of(line)).build());

        assertThat(capturedCommand().lines()).singleElement().satisfies(mapped ->
                assertThat(mapped.getColors()).isEqualTo(es.codeurjc.students.trainfyre.network.domain.LineColors.defaultFor("027")));
    }

    @Test
    void shouldUpsertTheBoundsOfTheReportKeepingLatitudeFirst() {
        var bounds = new es.codeurjc.students.trainfyre.ingest.domain.MapBounds(
                new es.codeurjc.students.trainfyre.ingest.domain.GeoPoint(40.0, -4.0),
                new es.codeurjc.students.trainfyre.ingest.domain.GeoPoint(41.0, -3.0));

        listener.onNetworkMapReported(aNetworkMapReported().withBounds(bounds).build());

        assertThat(capturedCommand().mapBounds()).isEqualTo(new MapBounds(new GeoPoint(40.0, -4.0), new GeoPoint(41.0, -3.0)));
    }

    @Test
    void shouldUpsertWithoutBoundsWhenTheReportHasNone() {
        listener.onNetworkMapReported(aNetworkMapReported().build());

        assertThat(capturedCommand().mapBounds()).isNull();
    }

    @Test
    void shouldUpsertTheGeometryOfEveryLineThatHasOneKeepingTheOrderOfPathsAndPoints() {
        var geometry = new es.codeurjc.students.trainfyre.ingest.domain.LineGeometry(List.of(
                new es.codeurjc.students.trainfyre.ingest.domain.LinePath(List.of(
                        new es.codeurjc.students.trainfyre.ingest.domain.GeoPoint(40.40, -3.70),
                        new es.codeurjc.students.trainfyre.ingest.domain.GeoPoint(40.45, -3.69))),
                new es.codeurjc.students.trainfyre.ingest.domain.LinePath(List.of(
                        new es.codeurjc.students.trainfyre.ingest.domain.GeoPoint(40.45, -3.69),
                        new es.codeurjc.students.trainfyre.ingest.domain.GeoPoint(40.40, -3.70)))));
        ReportedLine withGeometry = new ReportedLine("L1", new LineName("1", "One"), TransportMode.METRO, null, geometry);
        ReportedLine withoutGeometry = new ReportedLine("L2", new LineName("2", "Two"), TransportMode.METRO, null);

        listener.onNetworkMapReported(aNetworkMapReported().withLines(List.of(withGeometry, withoutGeometry)).build());

        List<Line> lines = List.copyOf(capturedCommand().lines());
        assertThat(lines.getFirst().getGeometry()).isEqualTo(new LineGeometry(List.of(
                new LinePath(List.of(new GeoPoint(40.40, -3.70), new GeoPoint(40.45, -3.69))),
                new LinePath(List.of(new GeoPoint(40.45, -3.69), new GeoPoint(40.40, -3.70))))));
        assertThat(lines.getLast().getGeometry()).isNull();
    }

    @ParameterizedTest(name = "mode={0}")
    @EnumSource(TransportMode.class)
    void shouldTranslateEveryModeOfTheReportToTheLineTypeWithTheSameName(TransportMode mode) {
        ReportedLine line = new ReportedLine("L1", new LineName("1", "One"), mode, null);

        listener.onNetworkMapReported(aNetworkMapReported().withLines(List.of(line)).build());

        assertThat(capturedCommand().lines()).singleElement().satisfies(mapped ->
                assertThat(mapped.getType().name()).isEqualTo(mode.name()));
    }

    @Test
    void shouldUpsertAMapWithoutLines() {
        listener.onNetworkMapReported(aNetworkMapReported().withLines(List.of()).build());

        assertThat(capturedCommand().lines()).isEmpty();
    }

    @Test
    void shouldUseTheCurrentTimeOfTheClockAsTheTimeOfTheUpsert() {
        listener.onNetworkMapReported(aNetworkMapReported().build());

        assertThat(capturedCommand().now()).isEqualTo(NOW);
    }

    @ParameterizedTest(name = "result={0}")
    @EnumSource(UpsertResult.class)
    void shouldNotFailWhateverTheUpsertResultIs(UpsertResult result) {
        when(upsertTransportMapUseCase.execute(any(UpsertTransportMapCommand.class))).thenReturn(result);

        assertThatCode(() -> listener.onNetworkMapReported(aNetworkMapReported().build())).doesNotThrowAnyException();
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @MethodSource("failuresOfTheUpsert")
    void shouldLetTheFailuresOfTheUpsertReachTheCaller(RuntimeException failure) {
        doThrow(failure).when(upsertTransportMapUseCase).execute(any(UpsertTransportMapCommand.class));

        assertThatThrownBy(() -> listener.onNetworkMapReported(aNetworkMapReported().build())).isSameAs(failure);
    }

    @Test
    void shouldRejectNullEventWithoutUpserting() {
        assertThatThrownBy(() -> listener.onNetworkMapReported(null)).isInstanceOf(NullPointerException.class);

        verifyNoInteractions(upsertTransportMapUseCase);
    }

    @Test
    void shouldListenToNetworkMapReportedEventsWithAMethodSpringCanInvokeThroughAProxy() throws NoSuchMethodException {
        Method method = NetworkMapReportedListener.class.getDeclaredMethod("onNetworkMapReported", NetworkMapReported.class);

        assertThat(method.getAnnotation(EventListener.class)).isNotNull();
        assertThat(Modifier.isPrivate(method.getModifiers())).isFalse();
    }

    static Stream<RuntimeException> failuresOfTheUpsert() {
        return Stream.of(new IllegalStateException("the upsert failed"), new ConcurrentMapUpdateException("changed"));
    }

    @Test
    void shouldUpsertTheStopsOfTheMapAndTheOnesOfEachLine() {
        listener.onNetworkMapReported(aNetworkMapReported()
                .withLines(List.of(aLineWithStops("A", "B"), aLine("044", "44", "Cibeles - Hortaleza"))).withStops(aStop("A"), aStop("B")).build());

        UpsertTransportMapCommand command = capturedCommand();
        List<Line> lines = List.copyOf(command.lines());
        assertThat(command.stops()).containsExactly(
                new Stop("A", null, "Stop A", new GeoPoint(40.4, -3.7)), new Stop("B", null, "Stop B", new GeoPoint(40.4, -3.7)));
        assertThat(lines.getFirst().getStops()).isEqualTo(new LineStops(
                List.of(new StopSequence("Plaza de Castilla", List.of("A", "B")), new StopSequence("Embajadores", List.of("B", "A"))),
                List.of("A", "B")));
        assertThat(lines.getLast().getStops()).isNull();
    }
}
