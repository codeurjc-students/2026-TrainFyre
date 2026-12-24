package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt;

import es.codeurjc.students.trainfyre.common.domain.Occurrence;
import es.codeurjc.students.trainfyre.ingest.domain.AffectedNetwork;
import es.codeurjc.students.trainfyre.ingest.domain.Classification;
import es.codeurjc.students.trainfyre.ingest.domain.Description;
import es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Joins the reports of a feed that share the external id, because some providers repeat an alert for each line that it
 * affects. The ones that say the same are one report with all the lines. The ones that say something else stay apart:
 * the one with the first line keeps the external id and the others add their first line to it, so every poll gives the
 * same ids whatever the order of the feed. If a line is repeated, only the first report about it counts.
 */
final class RepeatedAlerts {

    private RepeatedAlerts() {
    }

    /** What an alert says, apart from the lines it affects. */
    private record Content(String mapExternalId, Occurrence occurrence, Description description, Classification classification) {

        private static Content of(IncidenceReported report) {
            return new Content(report.affectedNetwork().mapExternalId(), report.occurrence(), report.description(), report.classification());
        }
    }

    static List<IncidenceReported> join(Collection<IncidenceReported> reports) {
        return reports.stream()
                .collect(Collectors.groupingBy(IncidenceReported::externalId, LinkedHashMap::new, Collectors.toList()))
                .values().stream()
                .flatMap(RepeatedAlerts::joinSameId)
                .toList();
    }

    private static Stream<IncidenceReported> joinSameId(List<IncidenceReported> repeated) {
        IncidenceReported first = repeated.getFirst();
        if (repeated.size() == 1) return Stream.of(first);

        List<Map.Entry<Content, SortedSet<String>>> contents = new ArrayList<>(linesByContent(repeated).entrySet());
        contents.sort(Comparator.comparing(content -> content.getValue().first()));

        return contents.stream().map(content -> {
            SortedSet<String> lines = content.getValue();
            String externalId = content == contents.getFirst() ? first.externalId() : first.externalId() + "/" + lines.first();

            return reportOf(first.provider(), externalId, content.getKey(), lines);
        });
    }

    private static Map<Content, SortedSet<String>> linesByContent(List<IncidenceReported> repeated) {
        Map<Content, SortedSet<String>> linesByContent = new LinkedHashMap<>();
        Set<String> seen = new HashSet<>();
        for (IncidenceReported report : repeated) {
            for (String line : report.affectedNetwork().lineExternalIds()) {
                if (seen.add(line)) linesByContent.computeIfAbsent(Content.of(report), content -> new TreeSet<>()).add(line);
            }
        }

        return linesByContent;
    }

    private static IncidenceReported reportOf(String provider, String externalId, Content content, Collection<String> lines) {
        return new IncidenceReported(provider, externalId, new AffectedNetwork(content.mapExternalId(), List.copyOf(lines)),
                content.occurrence(), content.description(), content.classification());
    }
}
