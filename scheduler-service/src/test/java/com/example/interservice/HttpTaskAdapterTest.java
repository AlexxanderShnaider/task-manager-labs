package com.example.interservice;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class HttpTaskAdapterTest {

    private HttpServer server;
    private HttpTaskAdapter adapter;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0);

        server.createContext(
                "/api/interservice/tasks",
                this::handleRequest);

        server.start();
        adapter = createAdapter(500, 500);
    }

    private HttpTaskAdapter createAdapter(int connectMs, int readMs) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectMs);
        factory.setReadTimeout(readMs);

        var restClient = RestClient.builder()
                .baseUrl("http://127.0.0.1:" + server.getAddress().getPort())
                .requestFactory(factory)
                .build();

        var api = HttpServiceProxyFactory
                .builderFor(RestClientAdapter.create(restClient))
                .build()
                .createClient(TaskHttpApi.class);

        return new HttpTaskAdapter(api);
    }

    private void handleRequest(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();

        try {
            if (path.endsWith("/statistics")) {
                reply(exchange, 200,
                        "{\"total\":10,\"completed\":4,\"pending\":6}");

            } else if (path.endsWith("/42/completion")) {
                reply(exchange, 200, "{\"completed\":true}");

            } else if (path.endsWith("/42")) {
                reply(exchange, 200,
                        "{\"id\":42,\"title\":\"Lab 9\",\"completed\":true}");

            } else if (path.endsWith("/500")) {
                reply(exchange, 500, "{\"error\":\"server failure\"}");

            } else if (path.endsWith("/77")) {
                try {
                    Thread.sleep(600);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }

                reply(exchange, 200,
                        "{\"id\":1,\"title\":\"Slow\",\"completed\":false}");

            } else {
                reply(exchange, 404, "{\"error\":\"not found\"}");
            }
        } finally {
            exchange.close();
        }
    }

    private void reply(HttpExchange exchange, int status, String body)
            throws IOException {

        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
                "Content-Type", "application/json");

        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }

    @Test
    void httpReturnsTaskDetails() {
        TaskInfo task = adapter.getTask(42);

        assertEquals(42, task.id());
        assertEquals("Lab 9", task.title());
        assertTrue(task.completed());
    }

    @Test
    void httpReturnsCompletionStatus() {
        assertTrue(adapter.isCompleted(42));
    }

    @Test
    void httpReturnsStatistics() {
        TaskStatistics stats = adapter.getStatistics();

        assertEquals(10, stats.total());
        assertEquals(4, stats.completed());
        assertEquals(6, stats.pending());
    }

    @Test
    void http404BecomesDomainNotFound() {
        assertThrows(
                TaskLookupExceptions.NotFound.class,
                () -> adapter.getTask(999));
    }

    @Test
    void http500BecomesDomainUnavailable() {
        assertThrows(
                TaskLookupExceptions.Unavailable.class,
                () -> adapter.getTask(500));
    }

    @Test
    void httpReadTimeoutBecomesDomainUnavailable() {
        HttpTaskAdapter shortTimeout = createAdapter(500, 100);

        assertThrows(
                TaskLookupExceptions.Unavailable.class,
                () -> shortTimeout.getTask(77));
    }

    @Test
    void stoppedHttpServerBecomesDomainUnavailable() {
        server.stop(0);
        server = null;

        assertThrows(
                TaskLookupExceptions.Unavailable.class,
                () -> adapter.getTask(42));
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }
}
