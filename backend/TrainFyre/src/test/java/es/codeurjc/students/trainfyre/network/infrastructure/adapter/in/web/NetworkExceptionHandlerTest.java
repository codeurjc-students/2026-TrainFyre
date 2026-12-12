package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.network.domain.ConcurrentMapUpdateException;
import es.codeurjc.students.trainfyre.network.domain.DuplicateLineException;
import es.codeurjc.students.trainfyre.network.domain.LineGeometryNotFoundException;
import es.codeurjc.students.trainfyre.network.domain.LineNotFoundException;
import es.codeurjc.students.trainfyre.network.domain.MapAlreadyExistsException;
import es.codeurjc.students.trainfyre.network.domain.MapNotFoundException;
import es.codeurjc.students.trainfyre.network.domain.OutdatedUpdateException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.DateTimeException;
import java.util.stream.Stream;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class NetworkExceptionHandlerTest {

    private static final String MESSAGE = "something specific happened";
    private static final String CONCURRENT_MODIFICATION_DETAIL = "The resource was modified by another request, retry";

    @RestController
    static class ThrowingController {

        private RuntimeException toThrow;

        @GetMapping("/throw")
        void fail() {
            throw toThrow;
        }
    }

    private static MockMvc mockMvcThrowing(RuntimeException exception) {
        ThrowingController controller = new ThrowingController();
        controller.toThrow = exception;
        return MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new NetworkExceptionHandler())
                .build();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("exceptionsWithTheirStatus")
    void shouldAnswerWithAProblemWhoseStatusAndDetailMatchTheException(String scenario, RuntimeException exception,
                                                                       int status) throws Exception {
        mockMvcThrowing(exception).perform(get("/throw"))
                .andExpect(status().is(status))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(status))
                .andExpect(jsonPath("$.detail").value(MESSAGE));
    }

    @Test
    void shouldAnswerConflictWithoutLeakingTheMessageWhenAnotherRequestModifiedTheMap() throws Exception {
        mockMvcThrowing(new OptimisticLockingFailureException(MESSAGE)).perform(get("/throw"))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value(CONCURRENT_MODIFICATION_DETAIL));
    }

    private static Stream<Arguments> exceptionsWithTheirStatus() {
        return Stream.of(
                Arguments.of("map not found", new MapNotFoundException(MESSAGE), 404),
                Arguments.of("line not found", new LineNotFoundException(MESSAGE), 404),
                Arguments.of("line without geometry", new LineGeometryNotFoundException(MESSAGE), 404),
                Arguments.of("map already exists", new MapAlreadyExistsException(MESSAGE), 409),
                Arguments.of("duplicate line", new DuplicateLineException(MESSAGE), 409),
                Arguments.of("map changed by another transaction", new ConcurrentMapUpdateException(MESSAGE), 409),
                Arguments.of("update before the last update", new OutdatedUpdateException(MESSAGE), 409),
                Arguments.of("value rejected by the domain", new IllegalArgumentException(MESSAGE), 400),
                Arguments.of("unknown timezone", new DateTimeException(MESSAGE), 400)
        );
    }
}
