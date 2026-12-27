package es.codeurjc.students.trainfyre.trips.application.port.out;

import es.codeurjc.students.trainfyre.trips.domain.event.LineServiceDaySynchronized;

public interface LineServiceDayPublisherPort {

    void publish(LineServiceDaySynchronized day);
}
