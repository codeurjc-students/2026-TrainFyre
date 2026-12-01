package es.codeurjc.students.trainfyre.network.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.net.URI;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;

class TransportMapTest {

    private static final String FIRST_EXTERNAL_ID = "C1";
    private static final String SECOND_EXTERNAL_ID = "C2";
    private static final String THIRD_EXTERNAL_ID = "C3";
    private static final DataSource SOURCE = new DataSource("renfe", "cercanias-madrid");
    private static final DataSource OTHER_SOURCE = new DataSource("metro", "metro-madrid");
    private static final MapMetadata METADATA =
            new MapMetadata(SOURCE, "Cercanias Madrid", ZoneId.of("Europe/Madrid"), null, null);
    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
    private static final MapId MAP_ID = new MapId(UUID.fromString("123e4567-e89b-12d3-a456-426614174000"));
    private static final Long VERSION = 3L;
    private static final MapId OTHER_MAP_ID =new MapId(UUID.fromString("223e4567-e89b-12d3-a456-426614174000"));
    private static final MapMetadata OTHER_METADATA =
            new MapMetadata(OTHER_SOURCE, "Metro Madrid",ZoneId.of("Europe/Madrid"), null, null);
    private static final MapMetadata FULL_METADATA =
            new MapMetadata(SOURCE, "Cercanias Madrid", ZoneId.of("Europe/Madrid"), "ES", URI.create("https://www.renfe.com"));
    private static final LineId UPDATABLE_LINE_ID = new LineId(1L);
    private static final LineId OTHER_LINE_ID = new LineId(2L);
    private static final String UPDATABLE_EXTERNAL_ID = SECOND_EXTERNAL_ID;
    private static final LineName NEW_LINE_NAME = new LineName("N1", "New line");
    private static final LineType NEW_LINE_TYPE = LineType.METRO;
    private static final LineColors NEW_LINE_COLORS = new LineColors(new HexColor("00FF00"), new HexColor("000000"));
    private static final LineChanges LINE_CHANGES = new LineChanges(NEW_LINE_NAME, NEW_LINE_TYPE, NEW_LINE_COLORS);
    private static final Instant LATER = NOW.plusSeconds(3600);
    private static final Instant EARLIER = NOW.minusSeconds(3600);
    private static final Line LINE_WITHOUT_ID = newLine(null, FIRST_EXTERNAL_ID);
    private static final Line LINE_WITH_ID = newLine(1L, SECOND_EXTERNAL_ID);
    private static final Line SECOND_LINE_WITH_ID = newLine(2L, THIRD_EXTERNAL_ID);

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidNullArgumentsForCreate")
    void shouldThrowNullPointerExceptionWhenMapIsCreatedWithNullArguments(String scenario,
                                                                          MapMetadata metadata,
                                                                          Instant now) {
        assertThatThrownBy(() -> TransportMap.createTransportMap(metadata, now))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldGenerateRandomIdWhenMapIsCreated() {
        TransportMap first = TransportMap.createTransportMap(METADATA, NOW);
        TransportMap second = TransportMap.createTransportMap(METADATA, NOW);

        assertThat(first.getId()).isNotNull();
        assertThat(first.getId()).isNotEqualTo(second.getId());
    }

    @Test
    void shouldSetLastUpdatedAtToNowWhenMapIsCreated() {
        assertThat(TransportMap.createTransportMap(METADATA, NOW).getLastUpdatedAt()).isEqualTo(NOW);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("lineViews")
    void shouldHaveNoLinesWhenMapIsCreated(String view, Function<TransportMap, Collection<Line>> lineView) {
        assertThat(lineView.apply(TransportMap.createTransportMap(METADATA, NOW))).isNotNull().isEmpty();
    }

    @ParameterizedTest(name = "{0} - {1}")
    @MethodSource("lineViewModifications")
    void shouldThrowUnsupportedOperationExceptionWhenLineViewIsModified(String view,
                                                                        String operation,
                                                                        Function<TransportMap, Collection<Line>> lineView,
                                                                        Consumer<Collection<Line>> modification) {
        Collection<Line> lines = lineView.apply(TransportMap.createTransportMap(METADATA, NOW));

        assertThatThrownBy(() -> modification.accept(lines))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    private static Stream<Arguments> lineViews() {
        return Stream.of(
                Arguments.of("lines", (Function<TransportMap, Collection<Line>>) TransportMap::lines),
                Arguments.of("linesByExternalId", (Function<TransportMap, Collection<Line>>) TransportMap::linesByExternalId));
    }

    private static Stream<Arguments> lineViewModifications() {
        Line line = Line.createLine(FIRST_EXTERNAL_ID, new LineName(FIRST_EXTERNAL_ID, "Cercanias C1"), LineType.RAIL, null);
        Map<String, Consumer<Collection<Line>>> modifications = Map.of(
                "add", lines -> lines.add(line),
                "remove", lines -> lines.remove(line),
                "clear", Collection::clear);

        return lineViews().flatMap(view -> modifications.entrySet().stream()
                .map(modification -> Arguments.of(view.get()[0], modification.getKey(),
                        view.get()[1], modification.getValue())));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidNullArgumentsForCreateWithLines")
    void shouldThrowNullPointerExceptionWhenMapIsCreatedFromLinesWithNullArguments(String scenario,
                                                                                   MapMetadata metadata,
                                                                                   Collection<Line> lines,
                                                                                   Instant now) {
        assertThatThrownBy(() -> TransportMap.createTransportMap(metadata, lines, now))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldInitializeIdAndLastUpdatedAtToNowWhenMapIsCreatedFromLines() {
        TransportMap map = TransportMap.createTransportMap(METADATA, List.of(LINE_WITHOUT_ID), NOW);

        assertThat(map.getId()).isNotNull();
        assertThat(map.getLastUpdatedAt()).isEqualTo(NOW);
    }

    @Test
    void shouldIndexEveryLineByExternalIdWhenMapIsCreatedFromLines() {
        TransportMap map = TransportMap.createTransportMap(METADATA, List.of(LINE_WITHOUT_ID, LINE_WITH_ID), NOW);

        assertThat(map.linesByExternalId()).containsExactlyInAnyOrder(LINE_WITHOUT_ID, LINE_WITH_ID);
    }

    @Test
    void shouldIndexOnlyLinesWithIdByLineIdWhenMapIsCreatedFromLines() {
        TransportMap map = TransportMap.createTransportMap(METADATA, List.of(LINE_WITHOUT_ID, LINE_WITH_ID), NOW);

        assertThat(map.lines()).containsExactly(LINE_WITH_ID);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("lineViews")
    void shouldHaveNoLinesWhenMapIsCreatedFromEmptyLines(String view, Function<TransportMap, Collection<Line>> lineView) {
        TransportMap map = TransportMap.createTransportMap(METADATA, List.of(), NOW);

        assertThat(lineView.apply(map)).isEmpty();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("duplicatedLines")
    void shouldThrowDuplicateLineExceptionWhenMapIsCreatedFromDuplicatedLines(String scenario, List<Line> lines) {
        assertThatThrownBy(() -> TransportMap.createTransportMap(METADATA, lines, NOW))
                .isInstanceOf(DuplicateLineException.class);
    }

    @Test
    void shouldNotChangeMapWhenSourceLinesAreModifiedAfterCreation() {
        List<Line> sourceLines = new ArrayList<>(List.of(LINE_WITH_ID));
        TransportMap map = TransportMap.createTransportMap(METADATA, sourceLines, NOW);

        sourceLines.add(LINE_WITHOUT_ID);
        sourceLines.remove(LINE_WITH_ID);

        assertThat(map.linesByExternalId()).containsExactly(LINE_WITH_ID);
        assertThat(map.lines()).containsExactly(LINE_WITH_ID);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidNullArgumentsForReconstitute")
    void shouldThrowNullPointerExceptionWhenMapIsReconstitutedWithNullArguments(String scenario,
                                                                                MapId id,
                                                                                Long version,
                                                                                MapMetadata metadata,
                                                                                Instant lastUpdatedAt,
                                                                                Collection<Line> lines) {
        assertThatThrownBy(() -> TransportMap.reconstitute(id, version, metadata, lastUpdatedAt, lines))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldKeepIdMetadataAndLastUpdatedAtWhenMapIsReconstituted() {
        TransportMap map = TransportMap.reconstitute(MAP_ID, VERSION, METADATA, NOW, List.of(LINE_WITH_ID));

        assertThat(map.getId()).isEqualTo(MAP_ID);
        assertThat(map.getMapMetadata()).isEqualTo(METADATA);
        assertThat(map.getLastUpdatedAt()).isEqualTo(NOW);
    }

    @Test
    void shouldKeepVersionWhenMapIsReconstituted() {
        TransportMap map = TransportMap.reconstitute(MAP_ID, VERSION, METADATA, NOW, List.of(LINE_WITH_ID));

        assertThat(map.getVersion()).isEqualTo(VERSION);
    }

    @Test
    void shouldHaveNoVersionWhenMapIsCreated() {
        assertThat(TransportMap.createTransportMap(METADATA, NOW).getVersion()).isNull();
    }

    @Test
    void shouldKeepVersionWhenMapIsModified() {
        TransportMap map = TransportMap.reconstitute(MAP_ID, VERSION, METADATA, NOW, List.of(LINE_WITH_ID));

        map.updateMetadata(OTHER_METADATA, LATER);
        map.addLine(newLine(null, FIRST_EXTERNAL_ID), LATER);

        assertThat(map.getVersion()).isEqualTo(VERSION);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("lineViews")
    void shouldIndexEveryLineWhenMapIsReconstituted(String view, Function<TransportMap, Collection<Line>> lineView) {
        TransportMap map = TransportMap.reconstitute(MAP_ID, VERSION, METADATA, NOW, List.of(LINE_WITH_ID, SECOND_LINE_WITH_ID));

        assertThat(lineView.apply(map)).containsExactlyInAnyOrder(LINE_WITH_ID, SECOND_LINE_WITH_ID);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("lineViews")
    void shouldHaveNoLinesWhenMapIsReconstitutedFromEmptyLines(String view, Function<TransportMap, Collection<Line>> lineView) {
        TransportMap map = TransportMap.reconstitute(MAP_ID, VERSION, METADATA, NOW, List.of());

        assertThat(lineView.apply(map)).isEmpty();
    }

    @Test
    void shouldThrowIllegalArgumentExceptionWhenReconstitutedLineHasNoId() {
        List<Line> lines = List.of(LINE_WITHOUT_ID);

        assertThatThrownBy(() -> TransportMap.reconstitute(MAP_ID, VERSION, METADATA, NOW, lines))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("duplicatedPersistedLines")
    void shouldThrowDuplicateLineExceptionWhenMapIsReconstitutedFromDuplicatedLines(String scenario, List<Line> lines) {
        assertThatThrownBy(() -> TransportMap.reconstitute(MAP_ID, VERSION, METADATA, NOW, lines))
                .isInstanceOf(DuplicateLineException.class);
    }

    @Test
    void shouldNotChangeReconstitutedMapWhenSourceLinesAreModifiedAfterReconstitution() {
        List<Line> sourceLines = new ArrayList<>(List.of(LINE_WITH_ID));
        TransportMap map = TransportMap.reconstitute(MAP_ID, VERSION, METADATA, NOW, sourceLines);

        sourceLines.add(SECOND_LINE_WITH_ID);
        sourceLines.remove(LINE_WITH_ID);

        assertThat(map.linesByExternalId()).containsExactly(LINE_WITH_ID);
        assertThat(map.lines()).containsExactly(LINE_WITH_ID);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("mapsWithSameIdAndDifferentState")
    void shouldBeEqualWhenMapsHaveSameId(String scenario, TransportMap other) {
        TransportMap map = TransportMap.reconstitute(MAP_ID, VERSION, METADATA, NOW, List.of(LINE_WITH_ID));

        assertThat(map).isEqualTo(other);
    }

    @Test
    void shouldNotBeEqualWhenMapsHaveDifferentIdAndSameState() {
        TransportMap map = TransportMap.reconstitute(MAP_ID, VERSION, METADATA, NOW, List.of(LINE_WITH_ID));
        TransportMap other = TransportMap.reconstitute(OTHER_MAP_ID, VERSION, METADATA, NOW, List.of(LINE_WITH_ID));

        assertThat(map).isNotEqualTo(other);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("mapsWithSameIdAndDifferentState")
    void shouldHaveSameHashCodeWhenMapsHaveSameId(String scenario, TransportMap other) {
        TransportMap map = TransportMap.reconstitute(MAP_ID, VERSION, METADATA, NOW, List.of(LINE_WITH_ID));

        assertThat(map).hasSameHashCodeAs(other);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("objectsThatAreNotMaps")
    void shouldNotBeEqualWhenComparedWithNullOrAnotherType(String scenario, Object other) {
        TransportMap map = TransportMap.reconstitute(MAP_ID, VERSION, METADATA, NOW, List.of(LINE_WITH_ID));

        assertThat(map).isNotEqualTo(other);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidNullArgumentsForUpdateMetadata")
    void shouldThrowNullPointerExceptionWhenMetadataIsUpdatedWithNullArguments(String scenario,
                                                                               MapMetadata metadata,
                                                                               Instant now) {
        TransportMap map = mapUpdatedAtNow();

        assertThatThrownBy(() -> map.updateMetadata(metadata, now))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldThrowIllegalArgumentExceptionWhenMetadataIsUpdatedWithInstantBeforeLastUpdate() {
        TransportMap map = mapUpdatedAtNow();

        assertThatThrownBy(() -> map.updateMetadata(OTHER_METADATA, EARLIER))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("rejectedMetadataUpdates")
    void shouldKeepMetadataAndLastUpdatedAtWhenMetadataUpdateIsRejected(String scenario,
                                                                        MapMetadata metadata,
                                                                        Instant now) {
        TransportMap map = mapUpdatedAtNow();

        catchThrowable(() -> map.updateMetadata(metadata, now));

        assertThat(map.getMapMetadata()).isEqualTo(METADATA);
        assertThat(map.getLastUpdatedAt()).isEqualTo(NOW);
    }

    @Test
    void shouldReplaceSourceWhenMetadataIsUpdated() {
        TransportMap map = mapUpdatedAtNow();

        map.updateMetadata(OTHER_METADATA, LATER);

        assertThat(map.getMapMetadata().source()).isEqualTo(OTHER_SOURCE);
    }

    @Test
    void shouldReplaceWholeMetadataWhenMetadataIsUpdated() {
        TransportMap map = TransportMap.reconstitute(MAP_ID, VERSION, FULL_METADATA, NOW, List.of());

        map.updateMetadata(METADATA, LATER);

        assertThat(map.getMapMetadata()).isEqualTo(METADATA);
        assertThat(map.getMapMetadata().country()).isNull();
        assertThat(map.getMapMetadata().website()).isNull();
    }

    @Test
    void shouldSetLastUpdatedAtToNowWhenMetadataIsUpdated() {
        TransportMap map = mapUpdatedAtNow();

        map.updateMetadata(OTHER_METADATA, LATER);

        assertThat(map.getLastUpdatedAt()).isEqualTo(LATER);
    }

    @Test
    void shouldAcceptInstantEqualToLastUpdateWhenMetadataIsUpdated() {
        TransportMap map = mapUpdatedAtNow();

        assertThatCode(() -> map.updateMetadata(OTHER_METADATA, NOW)).doesNotThrowAnyException();
        assertThat(map.getMapMetadata()).isEqualTo(OTHER_METADATA);
    }

    @Test
    void shouldSetLastUpdatedAtToNowWhenUpdatedMetadataIsEqualToCurrent() {
        TransportMap map = mapUpdatedAtNow();

        map.updateMetadata(METADATA, LATER);

        assertThat(map.getLastUpdatedAt()).isEqualTo(LATER);
    }

    @Test
    void shouldKeepIdLinesAndEqualityWhenMetadataIsUpdated() {
        TransportMap map = mapUpdatedAtNow();
        TransportMap sameIdBeforeUpdate = mapUpdatedAtNow();
        int hashCodeBeforeUpdate = map.hashCode();

        map.updateMetadata(OTHER_METADATA, LATER);

        assertThat(map.getId()).isEqualTo(MAP_ID);
        assertThat(map.lines()).containsExactly(LINE_WITH_ID);
        assertThat(map.linesByExternalId()).containsExactly(LINE_WITH_ID);
        assertThat(map).isEqualTo(sameIdBeforeUpdate);
        assertThat(map.hashCode()).isEqualTo(hashCodeBeforeUpdate);
    }

    @Test
    void shouldThrowNullPointerExceptionWhenNullLineIsAdded() {
        TransportMap map = mapUpdatedAtNow();

        assertThatThrownBy(() -> map.addLine(null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldIndexOnlyByExternalIdWhenLineWithoutIdIsAdded() {
        TransportMap map = mapUpdatedAtNow();

        map.addLine(LINE_WITHOUT_ID);

        assertThat(map.linesByExternalId()).containsExactlyInAnyOrder(LINE_WITH_ID, LINE_WITHOUT_ID);
        assertThat(map.lines()).containsExactly(LINE_WITH_ID);
    }

    @Test
    void shouldIndexByExternalIdAndLineIdWhenLineWithIdIsAdded() {
        TransportMap map = mapUpdatedAtNow();

        map.addLine(SECOND_LINE_WITH_ID);

        assertThat(map.linesByExternalId()).containsExactlyInAnyOrder(LINE_WITH_ID, SECOND_LINE_WITH_ID);
        assertThat(map.lines()).containsExactlyInAnyOrder(LINE_WITH_ID, SECOND_LINE_WITH_ID);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("duplicatedLinesToAdd")
    void shouldThrowDuplicateLineExceptionWhenDuplicatedLineIsAdded(String scenario, Line line) {
        TransportMap map = mapUpdatedAtNow();

        assertThatThrownBy(() -> map.addLine(line))
                .isInstanceOf(DuplicateLineException.class);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("rejectedLinesToAdd")
    void shouldKeepLinesAndLastUpdatedAtWhenLineIsRejected(String scenario, Line line) {
        TransportMap map = mapUpdatedAtNow();

        catchThrowable(() -> map.addLine(line));

        assertMapUnchanged(map);
    }

    @Test
    void shouldKeepLastUpdatedAtWhenLineIsAddedWithoutInstant() {
        TransportMap map = mapUpdatedAtNow();

        map.addLine(LINE_WITHOUT_ID);

        assertThat(map.getLastUpdatedAt()).isEqualTo(NOW);
    }

    @Test
    void shouldKeepIdAndEqualityWhenLineIsAdded() {
        TransportMap map = mapUpdatedAtNow();
        TransportMap sameIdBeforeAdd = mapUpdatedAtNow();
        int hashCodeBeforeAdd = map.hashCode();

        map.addLine(LINE_WITHOUT_ID, LATER);

        assertThat(map.getId()).isEqualTo(MAP_ID);
        assertThat(map).isEqualTo(sameIdBeforeAdd);
        assertThat(map.hashCode()).isEqualTo(hashCodeBeforeAdd);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidNullArgumentsForAddLineWithInstant")
    void shouldThrowNullPointerExceptionWhenLineIsAddedWithNullArguments(String scenario, Line line, Instant now) {
        TransportMap map = mapUpdatedAtNow();

        assertThatThrownBy(() -> map.addLine(line, now))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldThrowIllegalArgumentExceptionWhenLineIsAddedWithInstantBeforeLastUpdate() {
        TransportMap map = mapUpdatedAtNow();

        assertThatThrownBy(() -> map.addLine(LINE_WITHOUT_ID, EARLIER))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("duplicatedLinesToAdd")
    void shouldThrowDuplicateLineExceptionWhenDuplicatedLineIsAddedWithInstant(String scenario, Line line) {
        TransportMap map = mapUpdatedAtNow();

        assertThatThrownBy(() -> map.addLine(line, LATER))
                .isInstanceOf(DuplicateLineException.class);
    }

    @Test
    void shouldIndexLineWhenLineIsAddedWithInstant() {
        TransportMap map = mapUpdatedAtNow();

        map.addLine(LINE_WITHOUT_ID, LATER);
        map.addLine(SECOND_LINE_WITH_ID, LATER);

        assertThat(map.linesByExternalId()).containsExactlyInAnyOrder(LINE_WITH_ID, LINE_WITHOUT_ID, SECOND_LINE_WITH_ID);
        assertThat(map.lines()).containsExactlyInAnyOrder(LINE_WITH_ID, SECOND_LINE_WITH_ID);
    }

    @Test
    void shouldSetLastUpdatedAtToNowWhenLineIsAddedWithInstant() {
        TransportMap map = mapUpdatedAtNow();

        map.addLine(LINE_WITHOUT_ID, LATER);

        assertThat(map.getLastUpdatedAt()).isEqualTo(LATER);
    }

    @Test
    void shouldAcceptInstantEqualToLastUpdateWhenLineIsAddedWithInstant() {
        TransportMap map = mapUpdatedAtNow();

        assertThatCode(() -> map.addLine(LINE_WITHOUT_ID, NOW)).doesNotThrowAnyException();
        assertThat(map.linesByExternalId()).contains(LINE_WITHOUT_ID);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("rejectedLinesToAddWithInstant")
    void shouldKeepLinesAndLastUpdatedAtWhenLineWithInstantIsRejected(String scenario, Line line, Instant now) {
        TransportMap map = mapUpdatedAtNow();

        catchThrowable(() -> map.addLine(line, now));

        assertMapUnchanged(map);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("nullLineRefs")
    void shouldThrowNullPointerExceptionWhenLineIsFoundWithNullArgument(String scenario, LineRef ref) {
        TransportMap map = mapWithLinesWithAndWithoutId();

        assertThatThrownBy(() -> ref.find(map))
                .isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("blankExternalIdRefs")
    void shouldThrowIllegalArgumentExceptionWhenLineIsFoundWithEmptyOrBlankExternalId(String scenario, LineRef ref) {
        TransportMap map = mapWithLinesWithAndWithoutId();

        assertThatThrownBy(() -> ref.find(map))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldReturnSameLineWhenLineIsFoundByLineId() {
        TransportMap map = mapWithLinesWithAndWithoutId();

        assertThat(map.findLine(LINE_WITH_ID.getId())).isSameAs(LINE_WITH_ID);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("existingLinesByExternalId")
    void shouldReturnSameLineWhenLineIsFoundByExternalId(String scenario, String externalId, Line expected) {
        TransportMap map = mapWithLinesWithAndWithoutId();

        assertThat(map.findLine(externalId)).isSameAs(expected);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("unknownLineRefs")
    void shouldThrowLineNotFoundExceptionWhenLineDoesNotExist(String scenario, LineRef ref) {
        TransportMap map = mapWithLinesWithAndWithoutId();

        assertThatThrownBy(() -> ref.find(map))
                .isInstanceOf(LineNotFoundException.class);
    }

    @Test
    void shouldNotChangeMapWhenLineIsFound() {
        TransportMap map = mapUpdatedAtNow();

        map.findLine(LINE_WITH_ID.getId());
        map.findLine(LINE_WITH_ID.getExternalId());

        assertMapUnchanged(map);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("nullLineCalls")
    void shouldThrowNullPointerExceptionWhenLineIsUpdatedWithNullArguments(String scenario, LineRef ref, Instant now) {
        TransportMap map = mapWithUpdatableLines();

        assertThatThrownBy(() -> ref.update(map, LINE_CHANGES, now))
                .isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("existingLineRefs")
    void shouldThrowNullPointerExceptionWhenLineIsUpdatedWithNullChanges(String scenario, LineRef ref) {
        TransportMap map = mapWithUpdatableLines();

        assertThatThrownBy(() -> ref.update(map, null, LATER))
                .isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("illegalArgumentCalls")
    void shouldThrowIllegalArgumentExceptionWhenLineIsUpdatedWithBlankExternalIdOrInstantBeforeLastUpdate(
            String scenario, LineRef ref, Instant now) {
        TransportMap map = mapWithUpdatableLines();

        assertThatThrownBy(() -> ref.update(map, LINE_CHANGES, now))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("unknownLineCalls")
    void shouldThrowLineNotFoundExceptionWhenUpdatedLineDoesNotExist(String scenario, LineRef ref, Instant now) {
        TransportMap map = mapWithUpdatableLines();

        assertThatThrownBy(() -> ref.update(map, LINE_CHANGES, now))
                .isInstanceOf(LineNotFoundException.class);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("existingLineRefs")
    void shouldApplyChangesToTheSameLineWhenLineIsUpdated(String scenario, LineRef ref) {
        TransportMap map = mapWithUpdatableLines();
        Line line = map.findLine(UPDATABLE_LINE_ID);

        ref.update(map, LINE_CHANGES, LATER);

        assertThat(map.findLine(UPDATABLE_LINE_ID)).isSameAs(line);
        assertThat(line.getName()).isEqualTo(NEW_LINE_NAME);
        assertThat(line.getType()).isEqualTo(NEW_LINE_TYPE);
        assertThat(line.getColors()).isEqualTo(NEW_LINE_COLORS);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("existingLineRefs")
    void shouldKeepIdentityAndIndexesWhenLineIsUpdated(String scenario, LineRef ref) {
        TransportMap map = mapWithUpdatableLines();
        Line line = map.findLine(UPDATABLE_LINE_ID);

        ref.update(map, LINE_CHANGES, LATER);

        assertThat(line.getId()).isEqualTo(UPDATABLE_LINE_ID);
        assertThat(line.getExternalId()).isEqualTo(UPDATABLE_EXTERNAL_ID);
        assertThat(map.findLine(UPDATABLE_EXTERNAL_ID)).isSameAs(line);
        assertThat(map.lines()).hasSize(2);
        assertThat(map.linesByExternalId()).hasSize(2);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("existingLineRefs")
    void shouldNotChangeOtherLinesWhenLineIsUpdated(String scenario, LineRef ref) {
        TransportMap map = mapWithUpdatableLines();

        ref.update(map, LINE_CHANGES, LATER);

        assertLineHasOriginalValues(map.findLine(OTHER_LINE_ID), newLine(2L, THIRD_EXTERNAL_ID));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("existingLineRefs")
    void shouldSetLastUpdatedAtToNowWhenLineIsUpdated(String scenario, LineRef ref) {
        TransportMap map = mapWithUpdatableLines();

        ref.update(map, LINE_CHANGES, LATER);

        assertThat(map.getLastUpdatedAt()).isEqualTo(LATER);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("existingLineRefs")
    void shouldAcceptInstantEqualToLastUpdateWhenLineIsUpdated(String scenario, LineRef ref) {
        TransportMap map = mapWithUpdatableLines();

        assertThatCode(() -> ref.update(map, LINE_CHANGES, NOW)).doesNotThrowAnyException();
        assertThat(map.findLine(UPDATABLE_LINE_ID).getName()).isEqualTo(NEW_LINE_NAME);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("rejectedLineCalls")
    void shouldKeepLineAndLastUpdatedAtWhenLineUpdateIsRejected(String scenario, LineRef ref, Instant now) {
        TransportMap map = mapWithUpdatableLines();

        catchThrowable(() -> ref.update(map, LINE_CHANGES, now));

        assertLineHasOriginalValues(map.findLine(UPDATABLE_LINE_ID), newLine(1L, SECOND_EXTERNAL_ID));
        assertThat(map.getLastUpdatedAt()).isEqualTo(NOW);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("nullLineCalls")
    void shouldThrowNullPointerExceptionWhenLineIsRemovedWithNullArguments(String scenario, LineRef ref, Instant now) {
        TransportMap map = mapWithLinesWithAndWithoutId();

        assertThatThrownBy(() -> ref.remove(map, now))
                .isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("illegalArgumentCalls")
    void shouldThrowIllegalArgumentExceptionWhenLineIsRemovedWithBlankExternalIdOrInstantBeforeLastUpdate(
            String scenario, LineRef ref, Instant now) {
        TransportMap map = mapWithLinesWithAndWithoutId();

        assertThatThrownBy(() -> ref.remove(map, now))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("unknownLineCalls")
    void shouldThrowLineNotFoundExceptionWhenRemovedLineDoesNotExist(String scenario, LineRef ref, Instant now) {
        TransportMap map = mapWithLinesWithAndWithoutId();

        assertThatThrownBy(() -> ref.remove(map, now))
                .isInstanceOf(LineNotFoundException.class);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("existingLineRefs")
    void shouldRemoveLineFromBothIndexesAndKeepOthersWhenLineWithIdIsRemoved(String scenario, LineRef ref) {
        TransportMap map = mapWithLinesWithAndWithoutId();

        ref.remove(map, LATER);

        assertThat(map.lines()).isEmpty();
        assertThat(map.linesByExternalId()).containsExactly(LINE_WITHOUT_ID);
    }

    @Test
    void shouldRemoveLineFromExternalIdIndexWhenLineWithoutIdIsRemoved() {
        TransportMap map = mapWithLinesWithAndWithoutId();

        map.removeLine(LINE_WITHOUT_ID.getExternalId(), LATER);

        assertThat(map.linesByExternalId()).containsExactly(LINE_WITH_ID);
        assertThat(map.lines()).containsExactly(LINE_WITH_ID);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("existingLineRefs")
    void shouldAllowAddingLineWithSameIdentityWhenLineIsRemoved(String scenario, LineRef ref) {
        TransportMap map = mapWithLinesWithAndWithoutId();

        ref.remove(map, LATER);
        Line lineWithSameIdentity = newLine(1L, SECOND_EXTERNAL_ID);

        assertThatCode(() -> map.addLine(lineWithSameIdentity)).doesNotThrowAnyException();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("existingLineRefs")
    void shouldSetLastUpdatedAtToNowWhenLineIsRemoved(String scenario, LineRef ref) {
        TransportMap map = mapWithLinesWithAndWithoutId();

        ref.remove(map, LATER);

        assertThat(map.getLastUpdatedAt()).isEqualTo(LATER);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("existingLineRefs")
    void shouldAcceptInstantEqualToLastUpdateWhenLineIsRemoved(String scenario, LineRef ref) {
        TransportMap map = mapWithLinesWithAndWithoutId();

        assertThatCode(() -> ref.remove(map, NOW)).doesNotThrowAnyException();
        assertThat(map.lines()).isEmpty();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("rejectedLineCalls")
    void shouldKeepLinesAndLastUpdatedAtWhenLineRemovalIsRejected(String scenario, LineRef ref, Instant now) {
        TransportMap map = mapWithLinesWithAndWithoutId();

        catchThrowable(() -> ref.remove(map, now));

        assertThat(map.lines()).containsExactly(LINE_WITH_ID);
        assertThat(map.linesByExternalId()).containsExactlyInAnyOrder(LINE_WITHOUT_ID, LINE_WITH_ID);
        assertThat(map.getLastUpdatedAt()).isEqualTo(NOW);
    }

    private record LineRef(boolean usesLineId, LineId lineId, String externalId) {

        Line find(TransportMap map) {
            return usesLineId ? map.findLine(lineId) : map.findLine(externalId);
        }

        void update(TransportMap map, LineChanges changes, Instant now) {
            if (usesLineId) {
                map.updateLine(lineId, changes, now);
            } else {
                map.updateLine(externalId, changes, now);
            }
        }

        void remove(TransportMap map, Instant now) {
            if (usesLineId) {
                map.removeLine(lineId, now);
            } else {
                map.removeLine(externalId, now);
            }
        }
    }

    private static LineRef byLineId(LineId lineId) {
        return new LineRef(true, lineId, null);
    }

    private static LineRef byExternalId(String externalId) {
        return new LineRef(false, null, externalId);
    }

    private static Stream<Arguments> existingLineRefs() {
        return Stream.of(
                Arguments.of("by line id", byLineId(UPDATABLE_LINE_ID)),
                Arguments.of("by external id", byExternalId(UPDATABLE_EXTERNAL_ID)));
    }

    private static Stream<Arguments> nullLineRefs() {
        return Stream.of(
                Arguments.of("null line id", byLineId(null)),
                Arguments.of("null external id", byExternalId(null)));
    }

    private static Stream<Arguments> blankExternalIdRefs() {
        return Stream.of(
                Arguments.of("empty external id", byExternalId("")),
                Arguments.of("blank external id", byExternalId(" ")),
                Arguments.of("external id with only whitespace", byExternalId("\t\n")));
    }

    private static Stream<Arguments> unknownLineRefs() {
        return Stream.of(
                Arguments.of("unknown line id", byLineId(new LineId(99L))),
                Arguments.of("unknown external id", byExternalId("C99")),
                Arguments.of("external id with different case", byExternalId("c2")));
    }

    private static Stream<Arguments> withInstant(Stream<Arguments> refs, Instant now, String suffix) {
        return refs.map(ref -> Arguments.of(ref.get()[0] + suffix, ref.get()[1], now));
    }

    private static Stream<Arguments> nullLineCalls() {
        return Stream.concat(
                withInstant(nullLineRefs(), LATER, ""),
                withInstant(existingLineRefs(), null, " with null now"));
    }

    private static Stream<Arguments> illegalArgumentCalls() {
        return Stream.concat(
                withInstant(blankExternalIdRefs(), LATER, ""),
                withInstant(existingLineRefs(), EARLIER, " with instant before last update"));
    }

    private static Stream<Arguments> unknownLineCalls() {
        return withInstant(unknownLineRefs(), LATER, "");
    }

    private static Stream<Arguments> rejectedLineCalls() {
        return Stream.of(nullLineCalls(), illegalArgumentCalls(), unknownLineCalls())
                .flatMap(Function.identity());
    }

    private static void assertLineHasOriginalValues(Line line, Line original) {
        assertThat(line.getName()).isEqualTo(original.getName());
        assertThat(line.getType()).isEqualTo(original.getType());
        assertThat(line.getColors()).isEqualTo(original.getColors());
    }

    private static TransportMap mapWithUpdatableLines() {
        return TransportMap.reconstitute(MAP_ID, VERSION, METADATA, NOW, List.of(newLine(1L, SECOND_EXTERNAL_ID), newLine(2L, THIRD_EXTERNAL_ID)));
    }


    private static TransportMap mapWithLinesWithAndWithoutId() {
        return TransportMap.createTransportMap(METADATA, List.of(LINE_WITHOUT_ID, LINE_WITH_ID), NOW);
    }

    private static Stream<Arguments> existingLinesByExternalId() {
        return Stream.of(
                Arguments.of("line with id", SECOND_EXTERNAL_ID, LINE_WITH_ID),
                Arguments.of("line without id", FIRST_EXTERNAL_ID, LINE_WITHOUT_ID),
                Arguments.of("external id with surrounding blanks", " \tC2\n ", LINE_WITH_ID));
    }

    private static void assertMapUnchanged(TransportMap map) {
        assertThat(map.lines()).containsExactly(LINE_WITH_ID);
        assertThat(map.linesByExternalId()).containsExactly(LINE_WITH_ID);
        assertThat(map.getLastUpdatedAt()).isEqualTo(NOW);
    }

    private static Stream<Arguments> duplicatedLinesToAdd() {
        return Stream.of(
                Arguments.of("same external id without id", newLine(null, SECOND_EXTERNAL_ID)),
                Arguments.of("same external id with id", newLine(5L, SECOND_EXTERNAL_ID)),
                Arguments.of("same line id", newLine(1L, "C9")));
    }

    private static Stream<Arguments> rejectedLinesToAdd() {
        return Stream.concat(
                Stream.of(Arguments.of("null line", (Line) null)),
                duplicatedLinesToAdd());
    }

    private static Stream<Arguments> invalidNullArgumentsForAddLineWithInstant() {
        return Stream.of(
                Arguments.of("null line", null, LATER),
                Arguments.of("null now", LINE_WITHOUT_ID, null),
                Arguments.of("null line and now", null, null));
    }

    private static Stream<Arguments> rejectedLinesToAddWithInstant() {
        return Stream.of(
                invalidNullArgumentsForAddLineWithInstant(),
                Stream.of(Arguments.of("now before last update", LINE_WITHOUT_ID, EARLIER)),
                duplicatedLinesToAdd().map(arguments -> Arguments.of(arguments.get()[0], arguments.get()[1], LATER)))
                .flatMap(Function.identity());
    }

    private static TransportMap mapUpdatedAtNow() {
        return TransportMap.reconstitute(MAP_ID, VERSION, METADATA, NOW, List.of(LINE_WITH_ID));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("operationsWithInstantBeforeLastUpdate")
    void shouldThrowOutdatedUpdateExceptionWhenOperationIsGivenInstantBeforeLastUpdate(
            String scenario, Consumer<TransportMap> operation) {
        TransportMap map = mapUpdatedAtNow();

        assertThatThrownBy(() -> operation.accept(map))
                .isInstanceOf(OutdatedUpdateException.class);
    }

    private static Stream<Arguments> operationsWithInstantBeforeLastUpdate() {
        return Stream.of(
                Arguments.of("update metadata",
                        (Consumer<TransportMap>) map -> map.updateMetadata(OTHER_METADATA, EARLIER)),
                Arguments.of("add line",
                        (Consumer<TransportMap>) map -> map.addLine(LINE_WITHOUT_ID, EARLIER)),
                Arguments.of("update line by id",
                        (Consumer<TransportMap>) map -> map.updateLine(new LineId(1L), LINE_CHANGES, EARLIER)),
                Arguments.of("update line by external id",
                        (Consumer<TransportMap>) map -> map.updateLine(SECOND_EXTERNAL_ID, LINE_CHANGES, EARLIER)),
                Arguments.of("remove line by id",
                        (Consumer<TransportMap>) map -> map.removeLine(new LineId(1L), EARLIER)),
                Arguments.of("remove line by external id",
                        (Consumer<TransportMap>) map -> map.removeLine(SECOND_EXTERNAL_ID, EARLIER))
        );
    }

    private static Stream<Arguments> invalidNullArgumentsForUpdateMetadata() {
        return Stream.of(
                Arguments.of("null metadata", null, LATER),
                Arguments.of("null now", OTHER_METADATA, null),
                Arguments.of("null metadata and now", null, null));
    }

    private static Stream<Arguments> rejectedMetadataUpdates() {
        return Stream.concat(
                invalidNullArgumentsForUpdateMetadata(),
                Stream.of(Arguments.of("now before last update", OTHER_METADATA, EARLIER)));
    }

    private static Stream<Arguments> mapsWithSameIdAndDifferentState() {
        return Stream.of(
                Arguments.of("same state", TransportMap.reconstitute(MAP_ID, VERSION, METADATA, NOW, List.of(LINE_WITH_ID))),
                Arguments.of("different metadata", TransportMap.reconstitute(MAP_ID, VERSION, OTHER_METADATA, NOW, List.of(LINE_WITH_ID))),
                Arguments.of("different lastUpdatedAt", TransportMap.reconstitute(MAP_ID, VERSION, METADATA, LATER, List.of(LINE_WITH_ID))),
                Arguments.of("different lines", TransportMap.reconstitute(MAP_ID, VERSION, METADATA, NOW, List.of(SECOND_LINE_WITH_ID))),
                Arguments.of("no lines", TransportMap.reconstitute(MAP_ID, VERSION, METADATA, NOW, List.of())));
    }

    private static Stream<Arguments> objectsThatAreNotMaps() {
        return Stream.of(
                Arguments.of("null", null),
                Arguments.of("its own id", MAP_ID),
                Arguments.of("a string", "map"));
    }

    private static Stream<Arguments> invalidNullArgumentsForReconstitute() {
        List<Line> lines = List.of(LINE_WITH_ID);
        return Stream.of(
                Arguments.of("null id", null, VERSION, METADATA, NOW, lines),
                Arguments.of("null version", MAP_ID, null, METADATA, NOW, lines),
                Arguments.of("null metadata", MAP_ID, VERSION, null, NOW, lines),
                Arguments.of("null lastUpdatedAt", MAP_ID, VERSION, METADATA, null, lines),
                Arguments.of("null lines", MAP_ID, VERSION, METADATA, NOW, null),
                Arguments.of("null line inside lines", MAP_ID, VERSION, METADATA, NOW, Arrays.asList(LINE_WITH_ID, null)));
    }

    private static Stream<Arguments> duplicatedPersistedLines() {
        return Stream.of(
                Arguments.of("same external id", List.of(newLine(1L, FIRST_EXTERNAL_ID), newLine(2L, FIRST_EXTERNAL_ID))),
                Arguments.of("same line id", List.of(newLine(1L, FIRST_EXTERNAL_ID), newLine(1L, SECOND_EXTERNAL_ID))));
    }

    private static Stream<Arguments> invalidNullArgumentsForCreate() {
        return Stream.of(
                Arguments.of("null metadata", null, NOW),
                Arguments.of("null now", METADATA, null));
    }

    private static Stream<Arguments> invalidNullArgumentsForCreateWithLines() {
        return Stream.of(
                Arguments.of("null metadata", null, List.of(LINE_WITHOUT_ID), NOW),
                Arguments.of("null lines", METADATA, null, NOW),
                Arguments.of("null line inside lines", METADATA, Arrays.asList(LINE_WITHOUT_ID, null), NOW),
                Arguments.of("null now", METADATA, List.of(LINE_WITHOUT_ID), null));
    }

    private static Stream<Arguments> duplicatedLines() {
        return Stream.of(
                Arguments.of("same external id", List.of(newLine(null, FIRST_EXTERNAL_ID), newLine(null, FIRST_EXTERNAL_ID))),
                Arguments.of("same external id with ids", List.of(newLine(1L, FIRST_EXTERNAL_ID), newLine(2L, FIRST_EXTERNAL_ID))),
                Arguments.of("same line id", List.of(newLine(1L, FIRST_EXTERNAL_ID), newLine(1L, SECOND_EXTERNAL_ID))));
    }

    private static Line newLine(Long id, String externalId) {
        LineName name = new LineName(externalId, "Cercanias " + externalId);
        if (id == null) {
            return Line.createLine(externalId, name, LineType.RAIL, null);
        }
        return Line.reconstitute(new LineId(id), externalId, name, LineType.RAIL, LineColors.defaultFor(externalId));
    }
}
