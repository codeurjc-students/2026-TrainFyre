package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfsrt;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HttpGtfsFeedReaderTest {

    private final HttpGtfsFeedReader reader = new HttpGtfsFeedReader();

    private HttpServer server;
    private int status;
    private byte[] body;

    @BeforeEach
    void startServer() throws IOException {
        status = 200;
        body = new byte[]{0x0a, 0x03, 0x32, 0x2e, 0x30, (byte) 0xff};
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/alerts.pb", exchange -> {
            exchange.sendResponseHeaders(status, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private URI uri(String path) {
        return URI.create("http://127.0.0.1:" + server.getAddress().getPort() + path);
    }

    @Test
    void shouldReadTheBytesOfTheResponseWithoutChangingThem() throws IOException {
        assertThat(reader.read(uri("/alerts.pb"))).isEqualTo(body);
    }

    @Test
    void shouldFailWhenTheServerAnswersWithAnError() {
        status = 500;

        assertThatThrownBy(() -> reader.read(uri("/alerts.pb"))).isInstanceOf(IOException.class);
    }

    @Test
    void shouldFailWhenThePageDoesNotExist() {
        assertThatThrownBy(() -> reader.read(uri("/other.pb"))).isInstanceOf(IOException.class);
    }

    @Test
    void shouldFailWhenTheServerIsNotReachable() {
        server.stop(0);

        assertThatThrownBy(() -> reader.read(uri("/alerts.pb"))).isInstanceOf(IOException.class);
    }
}
