package es.codeurjc.students.trainfyre.trips.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** What leaves a stop of a line from now on. */
public final class Departures {

    private static final int NEXT = 4;
    private static final Comparator<Departure> IN_ORDER =
            Comparator.comparing(Departure::expectedAt).thenComparing(departure -> departure.trip().tripExternalId());

    private Departures() {
    }

    /**
     * The next four departures for each destination, and the cancelled ones between them, all in order. They are given for each
     * destination because the trips do not know the directions of their line.
     *
     * @param trips the ones of the line
     */
    public static List<Departure> next(Collection<Trip> trips, String stopExternalId, Instant now) {
        Set<LocalDate> trackedDays = trips.stream().filter(Trip::hasBeenSeen).map(trip -> trip.getId().serviceDate()).collect(Collectors.toSet());
        Predicate<Trip> isUnconfirmed = trip -> trip.isMissing(now) && trackedDays.contains(trip.getId().serviceDate());

        return trips.stream()
                .flatMap(trip -> departureOf(trip, stopExternalId, now, isUnconfirmed.test(trip)).stream())
                .collect(Collectors.groupingBy(Departure::destination)).values().stream()
                .flatMap(Departures::firstOnes)
                .sorted(IN_ORDER)
                .toList();
    }

    private static Optional<Departure> departureOf(Trip trip, String stopExternalId, Instant now, boolean isUnconfirmed) {
        return trip.nextDeparture(stopExternalId, now)
                .map(departure -> isUnconfirmed && !departure.isCancelled() ? departure.unconfirmed() : departure);
    }

    private static Stream<Departure> firstOnes(List<Departure> departures) {
        Optional<Departure> last = departures.stream().filter(departure -> !departure.isCancelled()).sorted(IN_ORDER).skip(NEXT - 1L).findFirst();

        return departures.stream().filter(departure -> last.isEmpty() || IN_ORDER.compare(departure, last.get()) <= 0);
    }
}
