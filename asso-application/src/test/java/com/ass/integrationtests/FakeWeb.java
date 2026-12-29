package com.ass.integrationtests;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

/** A local stand-in for SearXNG (at /search) and for the sites with the pictures it finds (everywhere else). */
class FakeWeb {

    /** What a site answers. A redirect has no body. */
    private record Answer(int status, byte[] body, String location) {}

    private final HttpServer server;
    private final Map<String, Answer> answers = new ConcurrentHashMap<>();
    private final List<String> requests = new CopyOnWriteArrayList<>();

    FakeWeb() {
        try {
            server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.createContext("/", this::answer);
        server.start();
    }

    String url() {
        return "http://localhost:" + server.getAddress().getPort();
    }

    /** Path and query of every request, in order. */
    List<String> requests() {
        return List.copyOf(requests);
    }

    void reset() {
        answers.clear();
        requests.clear();
    }

    void searchFinds(String... addresses) {
        String results = List.of(addresses).stream()
                .map(address -> "{\"title\":\"A picture\",\"img_src\":\"" + address + "\"}")
                .collect(Collectors.joining(","));
        searchAnswers(200, "{\"query\":\"x\",\"results\":[{\"title\":\"No picture\"}," + results + "]}");
    }

    void searchAnswers(int status, String body) {
        answers.put("/search", new Answer(status, body.getBytes(StandardCharsets.UTF_8), null));
    }

    /** Returns the address. */
    String site(String path, int status, byte[] body) {
        answers.put(path, new Answer(status, body, null));
        return url() + path;
    }

    /** Returns the address. */
    String redirect(String path, String location) {
        answers.put(path, new Answer(302, new byte[0], location));
        return url() + path;
    }

    private void answer(HttpExchange exchange) throws IOException {
        requests.add(exchange.getRequestURI().toString());
        Answer answer = answers.getOrDefault(exchange.getRequestURI().getPath(), new Answer(404, new byte[0], null));
        exchange.getResponseHeaders()
                .add("Content-Type", "/search".equals(exchange.getRequestURI().getPath()) ? "application/json" : "x/y");
        if (answer.location() != null) {
            exchange.getResponseHeaders().add("Location", answer.location());
        }
        exchange.sendResponseHeaders(answer.status(), answer.body().length == 0 ? -1 : answer.body().length);
        exchange.getResponseBody().write(answer.body());
        exchange.close();
    }
}
