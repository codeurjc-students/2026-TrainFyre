package es.codeurjc.students.trainfyre.ingest.infrastructure.config;

import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedRetention;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

class FeedArchiveConfigurationTest {

    private final ApplicationContextRunner application = new ApplicationContextRunner()
            .withInitializer(new ConfigDataApplicationContextInitializer())
            .withUserConfiguration(FeedArchiveConfiguration.class);

    @Test
    void shouldKeepSevenDaysAndAGigabyteOfReadings() {
        application.run(context -> assertThat(context.getBean(FeedRetention.class)).isEqualTo(new FeedRetention(7, 1024L * 1024 * 1024)));
    }

    @Test
    void shouldLetTheDaysAndTheSizeBeChanged() {
        application.withPropertyValues("trainfyre.service-detail.days=3", "trainfyre.feed-archive.max-size=10KB")
                .run(context -> assertThat(context.getBean(FeedRetention.class)).isEqualTo(new FeedRetention(3, 10_240)));
    }
}
