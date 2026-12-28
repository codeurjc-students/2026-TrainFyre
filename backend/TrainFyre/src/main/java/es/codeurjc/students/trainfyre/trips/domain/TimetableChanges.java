package es.codeurjc.students.trainfyre.trips.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * What a new timetable changes in the trips of a line on a day. It does not rewrite the past: a trip only moves if it leaves
 * after the timetable was imported, both with the hours that it had and with the new ones, and only a trip that has not left is
 * added or deleted. A cancelled trip stays, because the passengers have to know it. If the day had no trips, all of them are planned, also the ones that have already left.
 *
 * @param saved the trips that are new or change
 * @param deleted the trips that the new timetable does not have
 * @param trips every trip of the day after the changes
 */
public record TimetableChanges(List<Trip> saved, List<Trip> deleted, List<Trip> trips) {

    public TimetableChanges {
        saved = List.copyOf(saved);
        deleted = List.copyOf(deleted);
        trips = List.copyOf(trips);
    }

    public static TimetableChanges between(List<Trip> stored, List<Trip> planned, Instant importedAt) {
        if (stored.isEmpty()) return new TimetableChanges(planned, List.of(), planned);

        Map<TripId, Trip> plannedById = byId(planned);
        List<Trip> saved = new ArrayList<>();
        List<Trip> deleted = new ArrayList<>();
        List<Trip> trips = new ArrayList<>();

        for (Trip trip : stored) {
            Trip plan = plannedById.remove(trip.getId());
            if (plan == null && trip.leavesAfter(importedAt) && !trip.hasLeft() && !trip.getProgress().cancelled()) {
                deleted.add(trip);
                continue;
            }
            if (plan != null && trip.leavesAfter(importedAt) && plan.leavesAfter(importedAt)
                    && trip.reschedule(plan.getHeadsign(), plan.plannedCalls())) {
                saved.add(trip);
            }
            trips.add(trip);
        }
        plannedById.values().stream().filter(plan -> plan.leavesAfter(importedAt)).forEach(added -> {
            saved.add(added);
            trips.add(added);
        });

        return new TimetableChanges(saved, deleted, trips);
    }

    public boolean isEmpty() {
        return saved.isEmpty() && deleted.isEmpty();
    }

    private static Map<TripId, Trip> byId(List<Trip> trips) {
        return trips.stream().collect(Collectors.toMap(Trip::getId, Function.identity(), (first, repeated) -> first, LinkedHashMap::new));
    }
}
