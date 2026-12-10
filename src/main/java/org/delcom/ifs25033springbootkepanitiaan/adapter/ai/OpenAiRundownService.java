package org.delcom.ifs25033springbootkepanitiaan.adapter.ai;

import org.delcom.ifs25033springbootkepanitiaan.domain.entity.AiGeneratedItem;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.KategoriItem;
import org.delcom.ifs25033springbootkepanitiaan.domain.exception.DomainException;
import org.delcom.ifs25033springbootkepanitiaan.domain.exception.ValidationException;
import org.delcom.ifs25033springbootkepanitiaan.domain.repository.IAiRundownService;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Layanan AI HTTP untuk membuat usulan rundown dan persiapan acara.
 */
public class OpenAiRundownService implements IAiRundownService {
    private static final String DEFAULT_MODEL = "gpt-4o-mini";
    private static final String CONTENT_FIELD = "content";
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT);
    private static final Pattern TIME_PATTERN = Pattern.compile("\\d{2}:\\d{2}");
    private static final String SYSTEM_PROMPT = """
            Anda adalah asisten perencana kepanitiaan acara kampus.
            Kembalikan HANYA JSON array valid tanpa markdown atau teks tambahan.
            Setiap elemen berupa objek dengan key "kategori" ("RUNDOWN" atau "PERSIAPAN"),
            "judul" (singkat), "deskripsi", "waktuMulai", dan "waktuSelesai".
            Waktu memakai format "HH:mm" atau string kosong bila tidak relevan.
            Contoh: [{"kategori":"RUNDOWN","judul":"Pembukaan","deskripsi":"MC membuka acara","waktuMulai":"08:00","waktuSelesai":"08:15"}]
            """;

    private final String endpoint;
    private final String apiKey;
    private final String model;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public OpenAiRundownService(String endpoint, String apiKey, String model) {
        this(
                endpoint,
                apiKey,
                model,
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build(),
                new ObjectMapper()
        );
    }

    public OpenAiRundownService(
            String endpoint,
            String apiKey,
            String model,
            HttpClient httpClient,
            ObjectMapper objectMapper
    ) {
        this.endpoint = endpoint;
        this.apiKey = apiKey;
        this.model = model;
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
    }

    @Override
    public List<AiGeneratedItem> generate(String namaAcara, String deskripsi, String instruksi)
            throws DomainException {
        validateConfiguration(instruksi);
        HttpRequest request = createRequest(namaAcara, deskripsi, instruksi.trim());

        HttpResponse<String> response;
        try {
            response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new DomainException("Pemanggilan layanan AI terinterupsi");
        } catch (IOException exception) {
            throw new DomainException("Gagal menghubungi server AI: " + safeMessage(exception.getMessage()));
        }

        if (response.statusCode() != 200) {
            String responseBody = safeMessage(response.body());
            String shortenedBody = responseBody.length() > 300 ? responseBody.substring(0, 300) : responseBody;
            throw new DomainException(
                    "Layanan AI mengembalikan error (" + response.statusCode() + "): " + shortenedBody
            );
        }
        return parseResponse(response.body());
    }

    private void validateConfiguration(String instruksi) throws ValidationException {
        if (instruksi == null || instruksi.isBlank()) {
            throw new ValidationException("Instruksi tidak boleh kosong");
        }
        if (endpoint == null || endpoint.isBlank()) {
            throw new ValidationException("Konfigurasi OPENAI_ENDPOINT belum diatur");
        }
        if (apiKey == null || apiKey.isBlank()) {
            throw new ValidationException("Konfigurasi OPENAI_KEY belum diatur");
        }
    }

    private HttpRequest createRequest(String namaAcara, String deskripsi, String instruksi)
            throws DomainException {
        String requestBody = buildRequestBody(namaAcara, deskripsi, instruksi);
        try {
            return HttpRequest.newBuilder()
                    .uri(URI.create(normalizeEndpoint(endpoint)))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey.trim())
                    .timeout(Duration.ofSeconds(60))
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();
        } catch (IllegalArgumentException exception) {
            throw new DomainException("Konfigurasi atau request layanan AI tidak valid");
        }
    }

    private String normalizeEndpoint(String configuredEndpoint) {
        String base = configuredEndpoint.trim();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        if (base.endsWith("/chat/completions")) {
            return base;
        }
        return base + "/chat/completions";
    }

    private String buildRequestBody(String namaAcara, String deskripsi, String instruksi) throws DomainException {
        String selectedModel = model == null || model.isBlank() ? DEFAULT_MODEL : model.trim();
        Map<String, Object> payload = Map.of(
                "model", selectedModel,
                "messages", List.of(
                        Map.of("role", "system", CONTENT_FIELD, SYSTEM_PROMPT),
                        Map.of(
                                "role", "user",
                                CONTENT_FIELD, "Nama acara: " + safeText(namaAcara)
                                        + "\nDeskripsi acara: " + safeText(deskripsi)
                                        + "\nInstruksi pengguna: " + instruksi
                        )
                ),
                "temperature", 0.7
        );
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (Exception exception) {
            throw new DomainException("Gagal menyusun request AI");
        }
    }

    private List<AiGeneratedItem> parseResponse(String responseBody) throws DomainException {
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            JsonNode choices = root == null ? null : root.get("choices");
            if (choices == null || !choices.isArray() || choices.isEmpty()) {
                throw new DomainException("Respon AI tidak memiliki pilihan (choices)");
            }
            JsonNode message = choices.get(0).get("message");
            JsonNode contentNode = message == null ? null : message.get(CONTENT_FIELD);
            if (contentNode == null || contentNode.isNull()) {
                throw new DomainException("Konten respon AI kosong");
            }
            String content = contentNode.asText().trim();
            if (content.isEmpty()) {
                throw new DomainException("Konten respon AI kosong");
            }
            return parseItems(stripMarkdownCodeFence(content));
        } catch (DomainException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new DomainException("Gagal memproses respon dari AI: " + safeMessage(exception.getMessage()));
        }
    }

    private List<AiGeneratedItem> parseItems(String content) throws DomainException {
        try {
            JsonNode array = objectMapper.readTree(content);
            if (array == null || !array.isArray()) {
                throw new DomainException("Format konten respon AI bukan JSON array");
            }
            List<AiGeneratedItem> items = new ArrayList<>();
            for (JsonNode node : array) {
                AiGeneratedItem item = parseItem(node);
                if (item != null) {
                    items.add(item);
                }
            }
            if (items.isEmpty()) {
                throw new DomainException("AI tidak menghasilkan daftar item yang valid");
            }
            return items;
        } catch (DomainException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new DomainException("Gagal memproses respon dari AI: " + safeMessage(exception.getMessage()));
        }
    }

    private AiGeneratedItem parseItem(JsonNode node) {
        if (!node.isObject()) {
            return null;
        }
        JsonNode titleNode = node.get("judul");
        String title = titleNode == null ? "" : titleNode.asText().trim();
        if (title.isEmpty()) {
            return null;
        }
        KategoriItem category = parseCategory(textValue(node.get("kategori")));
        if (category == null) {
            return null;
        }
        String description = textValue(node.get("deskripsi"));
        return new AiGeneratedItem(
                category,
                title,
                description,
                parseTime(node.get("waktuMulai")),
                parseTime(node.get("waktuSelesai"))
        );
    }

    private KategoriItem parseCategory(String value) {
        if (value == null) {
            return null;
        }
        return switch (value.trim().toUpperCase(Locale.ROOT)) {
            case "RUNDOWN" -> KategoriItem.RUNDOWN;
            case "PERSIAPAN" -> KategoriItem.PERSIAPAN;
            default -> null;
        };
    }

    private LocalTime parseTime(JsonNode node) {
        String value = textValue(node);
        if (value == null || value.isBlank() || !TIME_PATTERN.matcher(value).matches()) {
            return null;
        }
        try {
            return LocalTime.parse(value, TIME_FORMAT);
        } catch (DateTimeParseException exception) {
            return null;
        }
    }

    private String stripMarkdownCodeFence(String text) {
        String content = text.trim();
        if (!content.startsWith("```")) {
            return content;
        }
        int firstNewline = content.indexOf('\n');
        if (firstNewline >= 0) {
            content = content.substring(firstNewline + 1);
        } else {
            content = content.substring(3);
        }
        if (content.endsWith("```")) {
            content = content.substring(0, content.length() - 3);
        }
        return content.trim();
    }

    private String safeMessage(String message) {
        if (message == null) {
            return "";
        }
        return message.replace(apiKey.trim(), "[REDACTED]");
    }

    private static String safeText(String value) {
        return value == null ? "" : value.trim();
    }

    private static String textValue(JsonNode node) {
        return node == null || node.isNull() ? null : node.asText().trim();
    }
}
