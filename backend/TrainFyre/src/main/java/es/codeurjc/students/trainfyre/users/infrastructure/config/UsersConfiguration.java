package es.codeurjc.students.trainfyre.users.infrastructure.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * The users module purges on a schedule the accounts that were not confirmed in time and the alerts that have expired.
 */
@Configuration
@EnableScheduling
public class UsersConfiguration {
}
