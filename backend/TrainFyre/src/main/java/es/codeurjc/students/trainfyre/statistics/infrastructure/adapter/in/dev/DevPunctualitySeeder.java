package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.dev;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.common.domain.LineSource;
import es.codeurjc.students.trainfyre.network.domain.event.SynchronizedLine;
import es.codeurjc.students.trainfyre.network.domain.event.TransportMapSynchronized;
import es.codeurjc.students.trainfyre.statistics.application.port.out.LineServiceDayPort;
import es.codeurjc.students.trainfyre.statistics.domain.LineServiceDay;
import es.codeurjc.students.trainfyre.statistics.domain.LineServiceDayId;
import es.codeurjc.students.trainfyre.statistics.domain.ServiceDetailRetention;
import lombok.AllArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * Development data only. The score of a line needs past days with trains, and a fresh development database has none. When it
 * learns of a map of Renfe, the only provider that says where its trains are, this fills the last days of each line with made-up
 * trips ({@link DemoServiceDay}), enough for the 8 weeks of {@link DevStatisticsSeeder}. The lines of the other providers have no
 * score in the real system, so they do not have it here either.
 * <p>
 * Like {@link DevStatisticsSeeder}, it is a development tool that uses the port directly.
 */
@Component
@Profile("dev")
@AllArgsConstructor
public class DevPunctualitySeeder {

    static final int DAYS = 62;
    private static final String PROVIDER = "renfe";

    private final LineServiceDayPort lineServiceDayPort;
    private final ServiceDetailRetention retention;
    private final Clock clock;

    @EventListener
    public void onTransportMapSynchronized(TransportMapSynchronized event) {
        if (!event.provider().equals(PROVIDER)) return;

        Instant now = clock.instant();
        LocalDate today = LocalDate.ofInstant(now, event.timezone());
        for (SynchronizedLine line : event.lines()) {
            LineSource source = new LineSource(new DataSource(event.provider(), event.externalId()), line.externalId());
            today.minusDays(DAYS).datesUntil(today).map(date -> new LineServiceDayId(source, date))
                    .filter(id -> lineServiceDayPort.findById(id).isEmpty())
                    .forEach(id -> lineServiceDayPort.save(dayOf(id, event.timezone(), now)));
        }
    }

    private LineServiceDay dayOf(LineServiceDayId id, ZoneId zone, Instant now) {
        LineServiceDay day = DemoServiceDay.of(id, zone);
        if (retention.isOver(id.serviceDate(), now)) day.compact();
        return day;
    }
}
