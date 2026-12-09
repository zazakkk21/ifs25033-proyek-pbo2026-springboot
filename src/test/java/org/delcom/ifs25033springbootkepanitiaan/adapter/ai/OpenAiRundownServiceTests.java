package org.delcom.ifs25033springbootkepanitiaan.adapter.ai;

import org.delcom.ifs25033springbootkepanitiaan.domain.entity.AiGeneratedItem;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.KategoriItem;
import org.delcom.ifs25033springbootkepanitiaan.domain.exception.DomainException;
import org.delcom.ifs25033springbootkepanitiaan.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.lang.reflect.Field;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Flow;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OpenAiRundownServiceTests {
    private static final String API_KEY = "test-api-secret";
    private static final String ONE_ITEM = """
            [{"kategori":"RUNDOWN","judul":"Pembukaan","deskripsi":"MC membuka","waktuMulai":"08:00","waktuSelesai":"08:15"}]
            """;

    @Test
    void sendsConfiguredRequestWithNormalizedUrlAndExpectedPayload() throws Exception {
        TestClient testClient = testClient(200, responseWithContent(ONE_ITEM));
        OpenAiRundownService service = service(
                "  https://ai.example/v1/  ", "  " + API_KEY + "  ", "  model-custom  ", testClient.client
        );

        assertEquals(1, service.generate("  Dies Natalis ", "  Perayaan kampus ", "  Buat rundown ").size());
        HttpRequest request = sentRequest(testClient.client);
        assertEquals(URI.create("https://ai.example/v1/chat/completions"), request.uri());
        assertEquals("application/json", request.headers().firstValue("Content-Type").orElseThrow());
        assertEquals("Bearer " + API_KEY, request.headers().firstValue("Authorization").orElseThrow());
        assertEquals(Duration.ofSeconds(60), request.timeout().orElseThrow());

        JsonNode payload = new ObjectMapper().readTree(requestBody(request));
        assertEquals("model-custom", payload.get("model").asText());
        assertEquals(0.7, payload.get("temperature").asDouble());
        assertEquals("system", payload.get("messages").get(0).get("role").asText());
        assertTrue(payload.get("messages").get(0).get("content").asText().contains("HANYA JSON array"));
        assertEquals("user", payload.get("messages").get(1).get("role").asText());
        String userPrompt = payload.get("messages").get(1).get("content").asText();
        assertTrue(userPrompt.contains("Nama acara: Dies Natalis"));
        assertTrue(userPrompt.contains("Deskripsi acara: Perayaan kampus"));
        assertTrue(userPrompt.contains("Instruksi pengguna: Buat rundown"));
    }

    @Test
    void supportsEndpointVariantsAndDefaultModel() throws Exception {
        List<String> endpoints = List.of(
                "https://ai.example/v1",
                "https://ai.example/v1/chat/completions",
                "https://ai.example/v1/chat/completions/"
        );
        String[] models = {null, "   ", "gpt-custom"};
        for (int i = 0; i < endpoints.size(); i++) {
            TestClient testClient = testClient(200, responseWithContent(ONE_ITEM));
            OpenAiRundownService service = service(endpoints.get(i), API_KEY, models[i], testClient.client);
            service.generate(null, null, "instruksi");
            HttpRequest request = sentRequest(testClient.client);
            assertEquals(
                    URI.create("https://ai.example/v1/chat/completions"),
                    request.uri()
            );
            JsonNode payload = new ObjectMapper().readTree(requestBody(request));
            String expectedModel = i < 2 ? "gpt-4o-mini" : "gpt-custom";
            assertEquals(expectedModel, payload.get("model").asText());
            assertTrue(payload.get("messages").get(1).get("content").asText().contains("Nama acara: \n"));
        }

        OpenAiRundownService defaultClientService = new OpenAiRundownService(
                "https://ai.example", API_KEY, null
        );
        Field clientField = OpenAiRundownService.class.getDeclaredField("httpClient");
        clientField.setAccessible(true);
        HttpClient defaultClient = (HttpClient) clientField.get(defaultClientService);
        assertEquals(Duration.ofSeconds(15), defaultClient.connectTimeout().orElseThrow());
    }

    @Test
    void validatesInstructionEndpointAndApiKey() throws Exception {
        HttpClient unusedClient = mock(HttpClient.class);
        OpenAiRundownService configured = service("https://ai.example", API_KEY, "model", unusedClient);
        assertEquals("Instruksi tidak boleh kosong", assertThrows(
                ValidationException.class, () -> configured.generate("Acara", "", null)
        ).getMessage());
        assertEquals("Instruksi tidak boleh kosong", assertThrows(
                ValidationException.class, () -> configured.generate("Acara", "", "  ")
        ).getMessage());

        OpenAiRundownService missingEndpoint = service(null, API_KEY, "model", unusedClient);
        assertEquals("Konfigurasi OPENAI_ENDPOINT belum diatur", assertThrows(
                ValidationException.class, () -> missingEndpoint.generate("Acara", "", "buat")
        ).getMessage());
        OpenAiRundownService blankEndpoint = service("   ", API_KEY, "model", unusedClient);
        assertThrows(ValidationException.class, () -> blankEndpoint.generate("Acara", "", "buat"));

        OpenAiRundownService missingKey = service("https://ai.example", null, "model", unusedClient);
        assertEquals("Konfigurasi OPENAI_KEY belum diatur", assertThrows(
                ValidationException.class, () -> missingKey.generate("Acara", "", "buat")
        ).getMessage());
        OpenAiRundownService blankKey = service("https://ai.example", " ", "model", unusedClient);
        assertThrows(ValidationException.class, () -> blankKey.generate("Acara", "", "buat"));
    }

    @Test
    void reportsUnauthorizedAndServerErrorsWithRedactionAndBodyLimit() throws Exception {
        String unauthorizedBody = "Token " + API_KEY + " ditolak";
        DomainException unauthorized = assertThrows(
                DomainException.class,
                () -> service("https://ai.example", API_KEY, null, testClient(401, unauthorizedBody).client)
                        .generate("Acara", "", "buat")
        );
        assertEquals("Layanan AI mengembalikan error (401): Token [REDACTED] ditolak", unauthorized.getMessage());
        assertFalse(unauthorized.getMessage().contains(API_KEY));

        String longBody = API_KEY + "x".repeat(400);
        DomainException serverError = assertThrows(
                DomainException.class,
                () -> service("https://ai.example", API_KEY, null, testClient(500, longBody).client)
                        .generate("Acara", "", "buat")
        );
        String safeBody = "[REDACTED]" + "x".repeat(400);
        assertEquals("Layanan AI mengembalikan error (500): " + safeBody.substring(0, 300),
                serverError.getMessage());
        assertFalse(serverError.getMessage().contains(API_KEY));
        assertTrue(serverError.getMessage().endsWith(safeBody.substring(0, 300)));

        DomainException nullBody = assertThrows(
                DomainException.class,
                () -> service("https://ai.example", API_KEY, null, testClient(401, null).client)
                        .generate("Acara", "", "buat")
        );
        assertTrue(nullBody.getMessage().endsWith(": "));
    }

    @Test
    void wrapsIoErrorAndRestoresInterruptFlagWithoutLeakingKey() throws Exception {
        HttpClient ioClient = mock(HttpClient.class);
        when(ioClient.<String>send(any(HttpRequest.class), any()))
                .thenThrow(new IOException("failed with " + API_KEY));
        DomainException ioError = assertThrows(
                DomainException.class,
                () -> service("https://ai.example", API_KEY, null, ioClient).generate("Acara", "", "buat")
        );
        assertTrue(ioError.getMessage().startsWith("Gagal menghubungi server AI: "));
        assertFalse(ioError.getMessage().contains(API_KEY));

        HttpClient interruptedClient = mock(HttpClient.class);
        when(interruptedClient.<String>send(any(HttpRequest.class), any()))
                .thenThrow(new InterruptedException(API_KEY));
        Thread.interrupted();
        try {
            DomainException interrupted = assertThrows(
                    DomainException.class,
                    () -> service("https://ai.example", API_KEY, null, interruptedClient)
                            .generate("Acara", "", "buat")
            );
            assertEquals("Pemanggilan layanan AI terinterupsi", interrupted.getMessage());
            assertTrue(Thread.currentThread().isInterrupted());
            assertFalse(interrupted.getMessage().contains(API_KEY));
        } finally {
            Thread.interrupted();
        }
    }

    @Test
    void parsesMixedValidAndInvalidItemsAndTimes() throws Exception {
        String content = """
                [
                  {"kategori":"rundown","judul":" Pembukaan ","deskripsi":"  MC menyapa ","waktuMulai":"09:00","waktuSelesai":"09:30"},
                  {"kategori":"PERSIAPAN","judul":"Spanduk","deskripsi":null,"waktuMulai":"","waktuSelesai":null},
                  {"kategori":"RUNDOWN","judul":"Pengecekan","waktuMulai":"99:99","waktuSelesai":"9:00"},
                  {"kategori":"RUNDOWN","judul":"Kumpul","waktuMulai":null},
                  {"kategori":"TIDAK_DIKENAL","judul":"Lewati"},
                  {"kategori":"RUNDOWN","judul":"   "},
                  {"kategori":"RUNDOWN"},
                  17,
                  null
                ]
                """;
        OpenAiRundownService service = service(
                "https://ai.example", API_KEY, null, testClient(200, responseWithContent(content)).client
        );

        List<AiGeneratedItem> items = service.generate("Acara", "Deskripsi", "Instruksi");
        assertEquals(4, items.size());
        assertEquals(KategoriItem.RUNDOWN, items.get(0).kategori());
        assertEquals("Pembukaan", items.get(0).judul());
        assertEquals("MC menyapa", items.get(0).deskripsi());
        assertEquals(LocalTime.of(9, 0), items.get(0).waktuMulai());
        assertEquals(LocalTime.of(9, 30), items.get(0).waktuSelesai());
        assertEquals(KategoriItem.PERSIAPAN, items.get(1).kategori());
        assertEquals("", items.get(1).deskripsi());
        assertNull(items.get(1).waktuMulai());
        assertNull(items.get(1).waktuSelesai());
        assertNull(items.get(2).waktuMulai());
        assertNull(items.get(2).waktuSelesai());
        assertNull(items.get(3).waktuMulai());
        assertNull(items.get(3).waktuSelesai());
    }

    @Test
    void acceptsMarkdownFencesWithAndWithoutLanguageLabels() throws Exception {
        List<String> fenced = List.of(
                "```json\n" + ONE_ITEM + "\n```",
                "```\n" + ONE_ITEM + "\n```",
                "```json\n" + ONE_ITEM
        );
        for (String content : fenced) {
            OpenAiRundownService service = service(
                    "https://ai.example", API_KEY, null,
                    testClient(200, responseWithContent(content)).client
            );
            assertEquals(1, service.generate("Acara", "", "buat").size());
        }
    }

    @Test
    void rejectsMalformedResponseShapesAndEmptyContent() throws Exception {
        assertResponseError("{", "Gagal memproses respon dari AI: ");
        assertResponseError("{\"other\":true}", "Respon AI tidak memiliki pilihan (choices)");
        assertResponseError("null", "Respon AI tidak memiliki pilihan (choices)");
        assertResponseError("{\"choices\":[]}", "Respon AI tidak memiliki pilihan (choices)");
        assertResponseError("{\"choices\":{}}", "Respon AI tidak memiliki pilihan (choices)");
        assertResponseError("{\"choices\":[{}]}", "Konten respon AI kosong");
        assertResponseError(
                "{\"choices\":[{\"message\":{\"content\":null}}]}",
                "Konten respon AI kosong"
        );
        assertResponseError(responseWithContent(""), "Konten respon AI kosong");
        assertResponseError(responseWithContent("{}"), "Format konten respon AI bukan JSON array");
        assertResponseError(responseWithContent("null"), "Format konten respon AI bukan JSON array");
        assertResponseError(responseWithContent("[]"), "AI tidak menghasilkan daftar item yang valid");
        assertResponseError(responseWithContent("```"), "Format konten respon AI bukan JSON array");

        DomainException emptyResponse = assertThrows(
                DomainException.class,
                () -> service("https://ai.example", API_KEY, null, testClient(200, "").client)
                        .generate("Acara", "", "buat")
        );
        assertEquals("Respon AI tidak memiliki pilihan (choices)", emptyResponse.getMessage());
    }

    @Test
    void handlesNullJsonTreesFromObjectMapper() throws Exception {
        ObjectMapper nullRootMapper = mock(ObjectMapper.class);
        when(nullRootMapper.writeValueAsString(any())).thenReturn("{}");
        when(nullRootMapper.readTree(anyString())).thenReturn((JsonNode) null);
        DomainException nullRootError = assertThrows(
                DomainException.class,
                () -> new OpenAiRundownService(
                        "https://ai.example", API_KEY, null,
                        testClient(200, "{}").client, nullRootMapper
                ).generate("Acara", "", "buat")
        );
        assertEquals("Respon AI tidak memiliki pilihan (choices)", nullRootError.getMessage());

        JsonNode responseRoot = new ObjectMapper().readTree(responseWithContent("[]"));
        ObjectMapper nullArrayMapper = mock(ObjectMapper.class);
        when(nullArrayMapper.writeValueAsString(any())).thenReturn("{}");
        when(nullArrayMapper.readTree(anyString())).thenReturn(responseRoot, null);
        DomainException nullArrayError = assertThrows(
                DomainException.class,
                () -> new OpenAiRundownService(
                        "https://ai.example", API_KEY, null,
                        testClient(200, "{}").client, nullArrayMapper
                ).generate("Acara", "", "buat")
        );
        assertEquals("Format konten respon AI bukan JSON array", nullArrayError.getMessage());
    }

    @Test
    void rejectsArraysWithoutAnyValidItemAndDoesNotExposeKeyInParserErrors() throws Exception {
        String invalidItems = """
                [{"kategori":"RUNDOWN","judul":""},{"kategori":"UNKNOWN","judul":"Ada judul"},{"judul":"Tanpa kategori"},null]
                """;
        assertResponseError(
                responseWithContent(invalidItems),
                "AI tidak menghasilkan daftar item yang valid"
        );
        String malformedContainingKey = "{\"choices\":[{\"message\":{\"content\":\"" + API_KEY + "\"}}]}";
        DomainException error = assertThrows(
                DomainException.class,
                () -> service("https://ai.example", API_KEY, null, testClient(200, malformedContainingKey).client)
                        .generate("Acara", "", "buat")
        );
        assertFalse(error.getMessage().contains(API_KEY));
    }

    @Test
    void reportsInvalidRequestUrlAndRequestSerializationWithoutSecrets() throws Exception {
        DomainException invalidUrl = assertThrows(
                DomainException.class,
                () -> service("not a valid uri", API_KEY, null, mock(HttpClient.class))
                        .generate("Acara", "", "buat")
        );
        assertEquals("Konfigurasi atau request layanan AI tidak valid", invalidUrl.getMessage());
        assertFalse(invalidUrl.getMessage().contains(API_KEY));

        ObjectMapper mapper = mock(ObjectMapper.class);
        when(mapper.writeValueAsString(any())).thenThrow(new RuntimeException(API_KEY));
        OpenAiRundownService serializationFailure = new OpenAiRundownService(
                "https://ai.example", API_KEY, null, mock(HttpClient.class), mapper
        );
        DomainException serializationError = assertThrows(
                DomainException.class, () -> serializationFailure.generate("Acara", "", "buat")
        );
        assertEquals("Gagal menyusun request AI", serializationError.getMessage());
        assertFalse(serializationError.getMessage().contains(API_KEY));
    }

    @Test
    void sanitizesNullAndSecretErrorMessages() throws Exception {
        HttpClient nullMessageClient = mock(HttpClient.class);
        when(nullMessageClient.<String>send(any(HttpRequest.class), any())).thenThrow(new IOException((String) null));
        DomainException error = assertThrows(
                DomainException.class,
                () -> service("https://ai.example", API_KEY, null, nullMessageClient).generate("Acara", "", "buat")
        );
        assertEquals("Gagal menghubungi server AI: ", error.getMessage());
        assertNotNull(error.getMessage());
    }

    private void assertResponseError(String responseBody, String expectedMessage) {
        DomainException exception = assertThrows(
                DomainException.class,
                () -> service("https://ai.example", API_KEY, null, testClient(200, responseBody).client)
                        .generate("Acara", "", "buat")
        );
        assertTrue(exception.getMessage().startsWith(expectedMessage));
        assertFalse(exception.getMessage().contains(API_KEY));
    }

    private static OpenAiRundownService service(String endpoint, String key, String model, HttpClient client) {
        return new OpenAiRundownService(endpoint, key, model, client, new ObjectMapper());
    }

    private static TestClient testClient(int status, String body) throws Exception {
        HttpClient client = mock(HttpClient.class);
        @SuppressWarnings("unchecked")
        HttpResponse<String> response = (HttpResponse<String>) mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(status);
        when(response.body()).thenReturn(body);
        when(client.<String>send(any(HttpRequest.class), any())).thenReturn(response);
        return new TestClient(client);
    }

    private static HttpRequest sentRequest(HttpClient client) throws Exception {
        ArgumentCaptor<HttpRequest> captor = ArgumentCaptor.forClass(HttpRequest.class);
        verify(client).<String>send(captor.capture(), any());
        return captor.getValue();
    }

    private static String requestBody(HttpRequest request) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        CompletableFuture<Void> completed = new CompletableFuture<>();
        request.bodyPublisher().orElseThrow().subscribe(new Flow.Subscriber<>() {
            @Override
            public void onSubscribe(Flow.Subscription subscription) {
                subscription.request(Long.MAX_VALUE);
            }

            @Override
            public void onNext(ByteBuffer buffer) {
                byte[] bytes = new byte[buffer.remaining()];
                buffer.get(bytes);
                output.write(bytes, 0, bytes.length);
            }

            @Override
            public void onError(Throwable error) {
                completed.completeExceptionally(error);
            }

            @Override
            public void onComplete() {
                completed.complete(null);
            }
        });
        completed.get(2, TimeUnit.SECONDS);
        return output.toString(StandardCharsets.UTF_8);
    }

    private static String responseWithContent(String content) throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        String serializedContent = mapper.writeValueAsString(content);
        return "{\"choices\":[{\"message\":{\"content\":" + serializedContent + "}}]}";
    }

    private record TestClient(HttpClient client) {
    }
}
