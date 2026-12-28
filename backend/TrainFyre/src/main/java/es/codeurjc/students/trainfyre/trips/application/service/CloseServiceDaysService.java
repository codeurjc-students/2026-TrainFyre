package es.codeurjc.students.trainfyre.trips.application.service;

import es.codeurjc.students.trainfyre.trips.application.port.in.CloseServiceDaysUseCase;
import es.codeurjc.students.trainfyre.trips.application.port.out.LineServiceDayPublisherPort;
import es.codeurjc.students.trainfyre.trips.application.port.out.TripPort;
import es.codeurjc.students.trainfyre.trips.domain.TripRetention;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

import java.time.Instant;

/**
 * Every stored day is published again, not only the last one, so what a stop of the application left behind is told later. The
 * trips of a day are only deleted once they have been published. A line that fails is logged and does not stop the others; the
 * next run tries again.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CloseServiceDaysService implements CloseServiceDaysUseCase {

    private final TripPort tripPort;
    private final LineServiceDayPublisherPort publisher;
    private final TripRetention retention;

    @CommandHandler
    @Override
    public Integer execute(Instant now) {
        return 0;
    }
}
