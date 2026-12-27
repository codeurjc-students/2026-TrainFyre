package es.codeurjc.students.trainfyre.ingest.application;

import es.codeurjc.students.trainfyre.ingest.application.port.out.FeedArchivePort;
import es.codeurjc.students.trainfyre.ingest.application.service.GetLatestFeedService;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedKind;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetLatestFeedServiceTest {

    private static final FeedSource SOURCE = new FeedSource("renfe", FeedKind.TIMETABLE);

    @Mock
    private FeedArchivePort archive;
    @InjectMocks
    private GetLatestFeedService getLatestFeedUseCase;

    @Test
    void shouldReturnTheLastReadingOfTheSource() {
        byte[] content = {1, 2, 3};
        when(archive.findLatestContent(SOURCE)).thenReturn(Optional.of(content));

        assertThat(getLatestFeedUseCase.execute(SOURCE)).containsSame(content);
    }

    @Test
    void shouldReturnNothingWhenTheSourceHasNoReadings() {
        when(archive.findLatestContent(SOURCE)).thenReturn(Optional.empty());

        assertThat(getLatestFeedUseCase.execute(SOURCE)).isEmpty();
    }
}
