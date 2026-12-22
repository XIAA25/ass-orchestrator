package com.ass.integrationtests;

import com.jayway.jsonpath.JsonPath;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;

/** A local stand-in for the two Discord calls the bot makes. A user's channel gets the id "dm-" + their id. */
class FakeDiscord {

    static final String TOKEN = "fake-token";

    /** One message as Discord received it. */
    record Message(String discordUserId, String content) {}

    private final HttpServer server;
    private final List<Message> messages = new CopyOnWriteArrayList<>();
    private volatile int status = 200;
    private volatile CountDownLatch gate = new CountDownLatch(0);

    FakeDiscord() {
        try {
            server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.createContext("/users/@me/channels", this::openChannel);
        server.createContext("/channels/", this::postMessage);
        server.start();
    }

    String url() {
        return "http://localhost:" + server.getAddress().getPort();
    }

    List<Message> messages() {
        return List.copyOf(messages);
    }

    void reset() {
        gate.countDown();
        messages.clear();
        status = 200;
    }

    void answerWith(int failureStatus) {
        status = failureStatus;
    }

    /** From now on Discord does not answer, until the latch is released. */
    CountDownLatch hang() {
        gate = new CountDownLatch(1);
        return gate;
    }

    private void openChannel(HttpExchange exchange) throws IOException {
        String discordUserId = JsonPath.read(body(exchange), "$.recipient_id");
        answer(exchange, "{\"id\":\"dm-" + discordUserId + "\",\"type\":1}");
    }

    private void postMessage(HttpExchange exchange) throws IOException {
        String channelId = exchange.getRequestURI().getPath().split("/")[2];
        messages.add(new Message(channelId.substring("dm-".length()), JsonPath.read(body(exchange), "$.content")));
        answer(exchange, "{\"id\":\"1\"}");
    }

    private void answer(HttpExchange exchange, String json) throws IOException {
        try {
            gate.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        boolean authorized =
                ("Bot " + TOKEN).equals(exchange.getRequestHeaders().getFirst("Authorization"));
        byte[] response = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(authorized ? status : 401, response.length);
        exchange.getResponseBody().write(response);
        exchange.close();
    }

    private static String body(HttpExchange exchange) throws IOException {
        return new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    }
}
