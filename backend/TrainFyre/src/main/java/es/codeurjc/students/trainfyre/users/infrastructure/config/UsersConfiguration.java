package es.codeurjc.students.trainfyre.users.infrastructure.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * The users module runs the purge of the accounts that were not confirmed in time on a schedule.
 */
@Configuration
@EnableScheduling
public class UsersConfiguration {
}
