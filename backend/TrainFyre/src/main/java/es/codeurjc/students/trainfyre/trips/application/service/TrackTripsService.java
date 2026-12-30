package es.codeurjc.students.trainfyre.trips.application.service;

import es.codeurjc.students.trainfyre.trips.application.port.in.ReportedTrip;
import es.codeurjc.students.trainfyre.trips.application.port.in.TrackTripsCommand;
import es.codeurjc.students.trainfyre.trips.application.port.in.TrackTripsUseCase;
import es.codeurjc.students.trainfyre.trips.application.port.out.TripPort;
import es.codeurjc.students.trainfyre.trips.domain.ConcurrentTripUpdateException;
import es.codeurjc.students.trainfyre.trips.domain.Sighting;
import es.codeurjc.students.trainfyre.trips.domain.Trip;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * A provider names a trip by its id and may not say its service day, so it is the one whose plan is nearest to the hour of the
 * reading. A trip that is not stored is ignored, because without a plan there is nothing to compare it with, and also one that
 * is over.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TrackTripsService implements TrackTripsUseCase {

    private final TripPort tripPort;
    /** How many trains of each map were not in its timetable in the last reading. */
    private final Map<String, Long> unknownTrains = new ConcurrentHashMap<>();

    @CommandHandler
    @Override
    public Void execute(TrackTripsCommand command) {
        try {
            track(command);
        } catch (ConcurrentTripUpdateException conflict) {
            // A new timetable changed the trips at the same time: read them again, once.
            track(command);
        }
        return null;
    }

    private void track(TrackTripsCommand command) {
        Map<String, List<Trip>> stored = findTrips(command);
        Set<Trip> changed = new HashSet<>();

        for (ReportedTrip reported : command.trips()) {
            stored.getOrDefault(reported.externalId(), List.of()).stream()
                    .min(Comparator.comparing(trip -> trip.timeTo(command.observedAt())))
                    .filter(trip -> !trip.isOver(command.observedAt()) && trip.apply(reported.update()))
                    .ifPresent(changed::add);
        }
        if (!changed.isEmpty()) tripPort.saveAll(changed);

        logUnknownTrains(command, stored.keySet());
    }

    /** By their external id. The service day of a train that is running now can be the one before, today or, at midnight, the next. */
    private Map<String, List<Trip>> findTrips(TrackTripsCommand command) {
        LocalDate day = LocalDate.ofInstant(command.observedAt(), ZoneOffset.UTC);
        Set<String> externalIds = command.trips().stream().map(ReportedTrip::externalId).collect(Collectors.toSet());

        return tripPort.findAllBetween(command.provider(), command.mapExternalId(), externalIds, day.minusDays(1), day.plusDays(1))
                .stream()
                .collect(Collectors.groupingBy(trip -> trip.getId().tripExternalId()));
    }

    /** Only when the number changes, because the trains are read several times a minute. */
    private void logUnknownTrains(TrackTripsCommand command, Set<String> storedIds) {
        List<String> seen = command.trips().stream()
                .filter(trip -> trip.update() instanceof Sighting)
                .map(ReportedTrip::externalId)
                .toList();
        if (seen.isEmpty()) return;

        String map = command.provider() + "/" + command.mapExternalId();
        long unknown = seen.stream().filter(id -> !storedIds.contains(id)).count();
        Long before = unknownTrains.put(map, unknown);
        if (unknown != (before == null ? 0 : before)) log.info("{} trains of the map {} are not in its timetable", unknown, map);
    }
}
