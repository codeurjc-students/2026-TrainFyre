package es.codeurjc.students.trainfyre.trips.infrastructure.config;

import es.codeurjc.students.trainfyre.trips.domain.TripRetention;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Gives the rule of how long the trips are kept the days of the configuration, the ones of all the detail of the service. */
@Configuration(proxyBeanMethods = false)
public class TripsConfiguration {

    @Bean
    public TripRetention tripRetention(@Value("${trainfyre.service-detail.days}") int detailDays) {
        return new TripRetention(detailDays);
    }
}
