package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.dev;

import es.codeurjc.students.trainfyre.statistics.domain.LineServiceDay;
import es.codeurjc.students.trainfyre.statistics.domain.LineServiceDayId;

import java.time.ZoneId;

/** Made-up trips of a line on a day that is over, for the development data only. */
final class DemoServiceDay {

    private DemoServiceDay() {
    }

    static LineServiceDay of(LineServiceDayId id, ZoneId zone) {
        return LineServiceDay.of(id);
    }
}
