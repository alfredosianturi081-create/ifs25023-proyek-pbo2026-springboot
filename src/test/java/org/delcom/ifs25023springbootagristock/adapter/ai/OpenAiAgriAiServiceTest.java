package org.delcom.ifs25023springbootagristock.adapter.ai;

import com.sun.net.httpserver.HttpServer;
import org.delcom.ifs25023springbootagristock.domain.entity.AiGeneratedAgriRecommendation;
import org.delcom.ifs25023springbootagristock.domain.exception.DomainException;
import org.delcom.ifs25023springbootagristock.domain.exception.ValidationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Mock HTTP lokal (HttpServer JDK): tidak pernah memanggil server AI sungguhan. */
class OpenAiAgriAiServiceTest {

    private HttpServer server;
    private String baseUrl;
    private volatile int status;
    private volatile String responseBody;
    private final AtomicReference<String> requestPath = new AtomicReference<>();
    private final AtomicReference<String> requestAuth = new AtomicReference<>();
    private final AtomicReference<String> requestBody = new AtomicReference<>();

    @BeforeEach
    void startServer() throws IOException {
        status = 200;
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            requestPath.set(exchange.getRequestURI().getPath());
            requestAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] out = responseBody.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, out.length);
            exchange.getResponseBody().write(out);
            exchange.close();
        });
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/v1";
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private static String chat(String content) {
        return "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":" + Json.quote(content) + "}}]}";
    }

    @Test
    void generatesRecommendationsFromChatCompletion() throws Exception {
        responseBody = chat("Tentu! Ini hasilnya:\n```json\n[\n"
                + "{\"name\":\" Benih Padi \",\"category\":\"Benih\",\"unit\":\"sak\",\"suggestedQuantity\":10,\"reason\":\" Sisa 3 \"},\n"
                + "{\"name\":\"Urea\",\"category\":\"Pupuk\",\"unit\":\"karung\",\"suggestedQuantity\":\"20 karung\"},\n"
                + "{\"name\":\"POC\",\"category\":\"Pupuk\",\"unit\":\"botol\",\"suggestedQuantity\":7.9,\"reason\":5},\n"
                + "{\"name\":\"Besar\",\"category\":\"Pupuk\",\"unit\":\"kg\",\"suggestedQuantity\":3000000000},\n"
                + "{\"name\":\"Negatif\",\"category\":\"Pupuk\",\"unit\":\"kg\",\"suggestedQuantity\":-5},\n"
                + "\"bukan objek\",\n"
                + "{\"category\":\"K\",\"unit\":\"u\",\"suggestedQuantity\":1},\n"
                + "{\"name\":7,\"category\":\"K\",\"unit\":\"u\",\"suggestedQuantity\":1},\n"
                + "{\"name\":\"n\",\"unit\":\"u\",\"suggestedQuantity\":1},\n"
                + "{\"name\":\"n\",\"category\":\"K\",\"suggestedQuantity\":1},\n"
                + "{\"name\":\"n\",\"category\":\"K\",\"unit\":\"u\"},\n"
                + "{\"name\":\"n\",\"category\":\"K\",\"unit\":\"u\",\"suggestedQuantity\":\"abc\"},\n"
                + "{\"name\":\"n\",\"category\":\"K\",\"unit\":\"u\",\"suggestedQuantity\":\"99999999999\"},\n"
                + "{\"name\":\"n\",\"category\":\"K\",\"unit\":\"u\",\"suggestedQuantity\":true}\n"
                + "]\n```");
        OpenAiAgriAiService service = new OpenAiAgriAiService(baseUrl + "/", " rahasia ", " model-x ");

        List<AiGeneratedAgriRecommendation> result = service.generateRecommendations("stok menipis \"ok\"");

        assertEquals(List.of(
                new AiGeneratedAgriRecommendation("Benih Padi", "Benih", "sak", 10, "Sisa 3"),
                new AiGeneratedAgriRecommendation("Urea", "Pupuk", "karung", 20, ""),
                new AiGeneratedAgriRecommendation("POC", "Pupuk", "botol", 7, ""),
                new AiGeneratedAgriRecommendation("Besar", "Pupuk", "kg", Integer.MAX_VALUE, ""),
                new AiGeneratedAgriRecommendation("Negatif", "Pupuk", "kg", -5, "")), result);
        assertEquals("/v1/chat/completions", requestPath.get());
        assertEquals("Bearer rahasia", requestAuth.get());
        assertTrue(requestBody.get().contains("\"model\":\"model-x\""));
        assertTrue(requestBody.get().contains("stok menipis \\\"ok\\\""));
        assertTrue(requestBody.get().contains("asisten manajemen stok benih & pupuk pertanian"));
        assertTrue(requestBody.get().contains("suggestedQuantity"));
    }

    @Test
    void failsWhenConfigurationIsIncomplete() {
        assertThrows(ValidationException.class, () -> new OpenAiAgriAiService(null, null, null).generateRecommendations("x"));
        assertThrows(ValidationException.class, () -> new OpenAiAgriAiService(" ", "k", "m").generateRecommendations("x"));
        assertThrows(ValidationException.class, () -> new OpenAiAgriAiService(baseUrl, "", "m").generateRecommendations("x"));
        assertThrows(ValidationException.class, () -> new OpenAiAgriAiService(baseUrl, "k", " ").generateRecommendations("x"));
    }

    @Test
    void failsOnHttpErrorStatus() {
        status = 500;
        responseBody = "{}";
        DomainException ex = assertThrows(DomainException.class,
                () -> new OpenAiAgriAiService(baseUrl, "k", "m").generateRecommendations("x"));
        assertTrue(ex.getMessage().contains("500"));
    }

    @Test
    void failsWhenServerUnreachableOrUrlInvalid() {
        DomainException unreachable = assertThrows(DomainException.class,
                () -> new OpenAiAgriAiService("http://127.0.0.1:1/v1", "k", "m").generateRecommendations("x"));
        assertTrue(unreachable.getMessage().contains("tidak dapat dihubungi"));
        assertThrows(DomainException.class,
                () -> new OpenAiAgriAiService("ht!tp://bad host", "k", "m").generateRecommendations("x"));
    }

    @Test
    void failsWhenThreadIsInterrupted() {
        responseBody = chat("[]");
        Thread.currentThread().interrupt();
        try {
            DomainException ex = assertThrows(DomainException.class,
                    () -> new OpenAiAgriAiService(baseUrl, "k", "m").generateRecommendations("x"));
            assertTrue(ex.getMessage().contains("dibatalkan"));
            assertTrue(Thread.currentThread().isInterrupted());
        } finally {
            Thread.interrupted();
        }
    }

    @Test
    void failsOnUnrecognizedResponses() {
        OpenAiAgriAiService service = new OpenAiAgriAiService(baseUrl, "k", "m");
        for (String body : new String[]{"bukan json", "{}", "[]", "{\"choices\":[]}", "{\"choices\":[{}]}",
                "{\"choices\":[{\"message\":{\"content\":5}}]}"}) {
            responseBody = body;
            assertThrows(DomainException.class, () -> service.generateRecommendations("x"), body);
        }
    }

    @Test
    void failsWhenAnswerHasNoValidArray() {
        OpenAiAgriAiService service = new OpenAiAgriAiService(baseUrl, "k", "m");
        for (String content : new String[]{"tidak ada larik", "] terbalik [", "[oops]", "[1] dan [2]"}) {
            responseBody = chat(content);
            assertThrows(DomainException.class, () -> service.generateRecommendations("x"), content);
        }
        responseBody = "{\"choices\":[{\"message\":{\"content\":null}}]}";
        assertThrows(DomainException.class, () -> service.generateRecommendations("x"));
    }

    @Test
    void buildsUrlAndRequestBody() {
        assertEquals("https://delcom.org/api/v1/chat/completions",
                new OpenAiAgriAiService("https://delcom.org/api/v1", "k", "m").completionsUrl());
        assertEquals("https://delcom.org/api/v1/chat/completions",
                new OpenAiAgriAiService("https://delcom.org/api/v1/", "k", "m").completionsUrl());
        String body = new OpenAiAgriAiService("e", "k", "gpt").buildRequestBody("halo");
        assertTrue(body.startsWith("{\"model\":\"gpt\""));
        assertTrue(body.contains("\"role\":\"user\",\"content\":\"halo\""));
    }
}
