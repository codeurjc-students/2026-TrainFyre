package es.codeurjc.students.trainfyre.statistics.infrastructure.config;

import es.codeurjc.students.trainfyre.statistics.domain.ServiceDetailRetention;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Gives the rule of how long the detail of a day is kept its days. With too few of them the application does not start. */
@Configuration(proxyBeanMethods = false)
public class ServiceDetailConfiguration {

    @Bean
    public ServiceDetailRetention serviceDetailRetention(@Value("${trainfyre.service-detail.days}") int days) {
        return new ServiceDetailRetention(days);
    }
}
