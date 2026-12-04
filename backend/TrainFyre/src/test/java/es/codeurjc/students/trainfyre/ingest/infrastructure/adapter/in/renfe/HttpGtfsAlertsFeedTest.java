package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.renfe;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HttpGtfsAlertsFeedTest {

    private HttpServer server;
    private int status;
    private String body;

    @BeforeEach
    void startServer() throws IOException {
        status = 200;
        body = "{\"entity\":[]}";
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/alerts.json", exchange -> {
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private HttpGtfsAlertsFeed feed(String path) {
        return new HttpGtfsAlertsFeed("http://127.0.0.1:" + server.getAddress().getPort() + path);
    }

    @Test
    void shouldReadTheBodyOfTheResponseAsUtf8() throws IOException {
        body = "{\"text\":\"circulación\"}";

        assertThat(feed("/alerts.json").read()).isEqualTo(body);
    }

    @Test
    void shouldFailWhenTheServerAnswersWithAnError() {
        status = 500;

        assertThatThrownBy(() -> feed("/alerts.json").read()).isInstanceOf(IOException.class);
    }

    @Test
    void shouldFailWhenThePageDoesNotExist() {
        assertThatThrownBy(() -> feed("/other.json").read()).isInstanceOf(IOException.class);
    }

    @Test
    void shouldFailWhenTheServerIsNotReachable() {
        server.stop(0);

        assertThatThrownBy(() -> feed("/alerts.json").read()).isInstanceOf(IOException.class);
    }
}
