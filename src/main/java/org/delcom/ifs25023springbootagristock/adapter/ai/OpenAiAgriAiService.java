package org.delcom.ifs25023springbootagristock.adapter.ai;

import org.delcom.ifs25023springbootagristock.domain.entity.AiGeneratedAgriRecommendation;
import org.delcom.ifs25023springbootagristock.domain.exception.DomainException;
import org.delcom.ifs25023springbootagristock.domain.exception.ValidationException;
import org.delcom.ifs25023springbootagristock.domain.repository.IAgriAiService;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Adapter HTTP ke API OpenAI-compatible ({@code POST {endpoint}/chat/completions}).
 * Konfigurasi dari OPENAI_ENDPOINT, OPENAI_KEY, OPENAI_MODEL.
 */
public class OpenAiAgriAiService implements IAgriAiService {
    static final String SYSTEM_PROMPT = "Kamu asisten manajemen stok benih & pupuk pertanian. Berdasarkan "
            + "permintaan dan data stok pengguna, susun rekomendasi pengadaan. Balas HANYA dengan JSON array "
            + "tanpa teks lain, tiap elemen berbentuk {\"name\": string, \"category\": string, \"unit\": string, "
            + "\"suggestedQuantity\": bilangan bulat > 0, \"reason\": string}. Jangan menambah item di luar "
            + "kebutuhan yang disebut pengguna.";

    private final String endpoint;
    private final String apiKey;
    private final String model;
    private final HttpClient httpClient;
    private final Duration requestTimeout;

    public OpenAiAgriAiService(String endpoint, String apiKey, String model) {
        this(endpoint, apiKey, model,
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build(), Duration.ofSeconds(60));
    }

    OpenAiAgriAiService(String endpoint, String apiKey, String model, HttpClient httpClient,
                        Duration requestTimeout) {
        this.endpoint = endpoint == null ? "" : endpoint.trim();
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.model = model == null ? "" : model.trim();
        this.httpClient = httpClient;
        this.requestTimeout = requestTimeout;
    }

    @Override
    public List<AiGeneratedAgriRecommendation> generateRecommendations(String prompt) throws DomainException {
        if (endpoint.isEmpty() || apiKey.isEmpty() || model.isEmpty()) {
            throw new ValidationException("Konfigurasi AI belum lengkap (isi OPENAI_ENDPOINT, OPENAI_KEY, OPENAI_MODEL)");
        }
        String content = extractContent(send(buildRequestBody(prompt)));
        return parseRecommendations(content);
    }

    String buildRequestBody(String prompt) {
        return "{\"model\":" + Json.quote(model)
                + ",\"temperature\":0.2"
                + ",\"messages\":[{\"role\":\"system\",\"content\":" + Json.quote(SYSTEM_PROMPT) + "}"
                + ",{\"role\":\"user\",\"content\":" + Json.quote(prompt) + "}]}";
    }

    String completionsUrl() {
        String base = endpoint.endsWith("/") ? endpoint.substring(0, endpoint.length() - 1) : endpoint;
        return base + "/chat/completions";
    }

    private String send(String body) throws DomainException {
        HttpResponse<String> response;
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(completionsUrl()))
                    .timeout(requestTimeout)
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (IOException | IllegalArgumentException ex) {
            throw new DomainException("Layanan AI tidak dapat dihubungi: " + ex.getMessage());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new DomainException("Permintaan ke layanan AI dibatalkan");
        }
        if (response.statusCode() / 100 != 2) {
            throw new DomainException("Layanan AI menolak permintaan (HTTP " + response.statusCode() + ")");
        }
        return response.body();
    }

    /** Mengambil choices[0].message.content dari respons chat completions. */
    static String extractContent(String responseBody) throws DomainException {
        try {
            Object root = Json.parse(responseBody);
            Object choices = ((Map<?, ?>) root).get("choices");
            Object first = ((List<?>) choices).get(0);
            Object message = ((Map<?, ?>) first).get("message");
            return (String) ((Map<?, ?>) message).get("content");
        } catch (RuntimeException ex) {
            throw new DomainException("Respons layanan AI tidak dikenali");
        }
    }

    /** Mengambil JSON array dari teks (boleh dibungkus code fence / kalimat) lalu memetakannya. */
    static List<AiGeneratedAgriRecommendation> parseRecommendations(String content) throws DomainException {
        if (content == null) {
            throw new DomainException("AI tidak mengembalikan daftar rekomendasi");
        }
        int start = content.indexOf('[');
        int end = content.lastIndexOf(']');
        if (start < 0 || end < start) {
            throw new DomainException("AI tidak mengembalikan daftar rekomendasi");
        }
        List<?> raw;
        try {
            raw = (List<?>) Json.parse(content.substring(start, end + 1));
        } catch (RuntimeException ex) {
            throw new DomainException("Format jawaban AI tidak valid");
        }
        List<AiGeneratedAgriRecommendation> result = new ArrayList<>();
        for (Object element : raw) {
            AiGeneratedAgriRecommendation item = toRecommendation(element);
            if (item != null) {
                result.add(item);
            }
        }
        return result;
    }

    private static AiGeneratedAgriRecommendation toRecommendation(Object element) {
        if (!(element instanceof Map<?, ?> map)) {
            return null;
        }
        Object name = map.get("name");
        Object category = map.get("category");
        Object unit = map.get("unit");
        Integer quantity = parseQuantity(map.get("suggestedQuantity"));
        if (!(name instanceof String n) || !(category instanceof String c) || !(unit instanceof String u)
                || quantity == null) {
            return null;
        }
        Object reason = map.get("reason");
        return new AiGeneratedAgriRecommendation(n.trim(), c.trim(), u.trim(), quantity,
                reason instanceof String r ? r.trim() : "");
    }

    /** Menerima angka JSON atau teks seperti "10 sak" (hanya digit yang diambil). */
    private static Integer parseQuantity(Object value) {
        if (value instanceof Number number) {
            return (int) Math.max(Integer.MIN_VALUE, Math.min(number.longValue(), Integer.MAX_VALUE));
        }
        String digits = value instanceof String s ? s.replaceAll("[^0-9]", "") : "";
        if (digits.isEmpty() || digits.length() > 9) {
            return null;
        }
        return Integer.parseInt(digits);
    }
}