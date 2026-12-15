package app.krista.extensions.socialmedia.professionalapps.linkedin.integration;

import app.krista.extensions.socialmedia.professionalapps.linkedin.LinkedInAttributes;
import com.google.gson.JsonObject;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TextGenerationClientTest {

    private static final String API_KEY = "test-api-key-abc123";
    private static final String SUCCESS_BODY = """
            {"id":"msg_01","type":"message","role":"assistant","model":"claude-opus-5-5",
             "content":[{"type":"text","text":"{\\"repostThoughts\\":[\\"One.\\"],\\"comments\\":[\\"Two.\\"]}"}]}
            """;

    private MockWebServer server;

    @BeforeEach
    void startServer() throws IOException {
        server = new MockWebServer();
        server.start();
    }

    @AfterEach
    void stopServer() throws IOException {
        server.shutdown();
    }

    private LinkedInAttributes attributes() {
        Map<String, Object> config = new HashMap<>();
        config.put(LinkedInAttributes.API_KEY, API_KEY);
        config.put(LinkedInAttributes.BASE_URL, server.url("/").toString());
        return new LinkedInAttributes(config);
    }

    /** Fast retries so the retry tests do not sleep for seconds. */
    private TextGenerationClient client() {
        return new TextGenerationClient(attributes(), new RetryInterceptor(3, 1L));
    }

    @Test
    void complete_successfulCall_sendsTheExpectedRequestAndReturnsTheText() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(200).setBody(SUCCESS_BODY));

        String text = client().complete("system prompt", "user prompt");

        assertTrue(text.contains("repostThoughts"), text);

        RecordedRequest recorded = server.takeRequest();
        assertEquals("POST", recorded.getMethod());
        assertEquals("/v1/messages", recorded.getPath());
        assertEquals(API_KEY, recorded.getHeader("x-api-key"));
        assertEquals("2023-06-01", recorded.getHeader("anthropic-version"));

        String body = recorded.getBody().readUtf8();
        assertTrue(body.contains("\"model\":\"claude-opus-5-5\""), body);
        assertTrue(body.contains("\"system\":\"system prompt\""), body);
        assertTrue(body.contains("\"max_tokens\":" + TextGenerationClient.MAX_TOKENS), body);
    }

    @Test
    void ping_usesAOneTokenProbeAgainstTheSameEndpoint() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(200).setBody(SUCCESS_BODY));

        client().ping();

        RecordedRequest recorded = server.takeRequest();
        assertEquals("/v1/messages", recorded.getPath());
        String body = recorded.getBody().readUtf8();
        assertTrue(body.contains("\"max_tokens\":" + TextGenerationClient.PROBE_MAX_TOKENS), body);
        assertFalse(body.contains("\"system\""), "the probe sends no system prompt: " + body);
    }

    @Test
    void complete_401_mapsToSecurityExceptionPointingAtTheSetupTab() {
        server.enqueue(new MockResponse().setResponseCode(401)
                .setBody("{\"type\":\"error\",\"error\":{\"type\":\"authentication_error\","
                        + "\"message\":\"invalid x-api-key\"}}"));

        SecurityException e = assertThrows(SecurityException.class, () -> client().complete("s", "u"));
        assertTrue(e.getMessage().contains("API Key"), e.getMessage());
        assertTrue(e.getMessage().contains("invalid x-api-key"), e.getMessage());
    }

    @Test
    void complete_403_mapsToSecurityException() {
        server.enqueue(new MockResponse().setResponseCode(403).setBody("{}"));

        assertThrows(SecurityException.class, () -> client().complete("s", "u"));
    }

    @Test
    void complete_400_mapsToIllegalArgumentException() {
        server.enqueue(new MockResponse().setResponseCode(400)
                .setBody("{\"type\":\"error\",\"error\":{\"message\":\"model: unknown model\"}}"));

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> client().complete("s", "u"));
        assertTrue(e.getMessage().contains("Model"), e.getMessage());
    }

    @Test
    void complete_404_mapsToIllegalArgumentException() {
        server.enqueue(new MockResponse().setResponseCode(404).setBody("{}"));

        assertThrows(IllegalArgumentException.class, () -> client().complete("s", "u"));
    }

    @Test
    void complete_rateLimited429_isRetriedAndThenSucceeds() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(429).setBody("{}"));
        server.enqueue(new MockResponse().setResponseCode(200).setBody(SUCCESS_BODY));

        String text = client().complete("s", "u");

        assertTrue(text.contains("repostThoughts"), text);
        assertEquals(2, server.getRequestCount());
    }

    @Test
    void complete_rateLimited429_everyAttempt_mapsToRetryableIoException() {
        server.enqueue(new MockResponse().setResponseCode(429).setBody("{}"));
        server.enqueue(new MockResponse().setResponseCode(429).setBody("{}"));
        server.enqueue(new MockResponse().setResponseCode(429).setBody("{}"));

        IOException e = assertThrows(IOException.class, () -> client().complete("s", "u"));
        assertTrue(e.getMessage().contains("rate limiting"), e.getMessage());
        assertEquals(3, server.getRequestCount());
    }

    @Test
    void complete_serverError500_isRetried() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(503).setBody("{}"));
        server.enqueue(new MockResponse().setResponseCode(200).setBody(SUCCESS_BODY));

        client().complete("s", "u");

        assertEquals(2, server.getRequestCount());
    }

    @Test
    void complete_clientError400_isNeverRetried() {
        server.enqueue(new MockResponse().setResponseCode(400).setBody("{}"));

        assertThrows(IllegalArgumentException.class, () -> client().complete("s", "u"));
        assertEquals(1, server.getRequestCount());
    }

    @Test
    void constructor_withoutAnApiKey_failsFastWithSecurityException() {
        LinkedInAttributes unconfigured = new LinkedInAttributes(Map.of());

        SecurityException e = assertThrows(SecurityException.class, () -> new TextGenerationClient(unconfigured));
        assertTrue(e.getMessage().contains("Setup tab"), e.getMessage());
    }

    @Test
    void extractText_concatenatesEveryTextBlockAndToleratesOthers() {
        JsonObject response = TextGenerationClient.GSON.fromJson(
                "{\"content\":[{\"type\":\"text\",\"text\":\"Hello \"},"
                        + "{\"type\":\"thinking\"},{\"type\":\"text\",\"text\":\"world\"}]}", JsonObject.class);

        assertEquals("Hello world", TextGenerationClient.extractText(response));
    }

    @Test
    void extractText_missingContent_returnsEmptyString() {
        assertEquals("", TextGenerationClient.extractText(new JsonObject()));
        assertEquals("", TextGenerationClient.extractText(null));
    }

    @Test
    void extractErrorMessage_readsNestedThenFlatThenRawBody() {
        assertEquals("nested", TextGenerationClient.extractErrorMessage(
                "{\"error\":{\"message\":\"nested\"}}"));
        assertEquals("flat", TextGenerationClient.extractErrorMessage("{\"message\":\"flat\"}"));
        assertEquals("not json at all", TextGenerationClient.extractErrorMessage("not json at all"));
        assertEquals("", TextGenerationClient.extractErrorMessage(""));
    }

    @Test
    void errorMessages_neverContainTheApiKey() {
        server.enqueue(new MockResponse().setResponseCode(401).setBody("{}"));

        SecurityException e = assertThrows(SecurityException.class, () -> client().complete("s", "u"));
        assertFalse(e.getMessage().contains(API_KEY), "an error message must never carry the API key");
    }

    @Test
    void retryInterceptor_classifiesOnlyTransientStatusesAsRetryable() {
        assertTrue(RetryInterceptor.isRetryableStatus(429));
        assertTrue(RetryInterceptor.isRetryableStatus(500));
        assertTrue(RetryInterceptor.isRetryableStatus(503));
        assertFalse(RetryInterceptor.isRetryableStatus(400));
        assertFalse(RetryInterceptor.isRetryableStatus(401));
        assertFalse(RetryInterceptor.isRetryableStatus(403));
        assertFalse(RetryInterceptor.isRetryableStatus(404));
        assertFalse(RetryInterceptor.isRetryableStatus(200));
    }

    @Test
    void buildRequestBody_omitsABlankSystemPrompt() {
        JsonObject body = TextGenerationClient.buildRequestBody("claude-opus-5-5", "  ", "hello", 10);

        assertFalse(body.has("system"));
        assertEquals("claude-opus-5-5", body.get("model").getAsString());
        assertEquals(10, body.get("max_tokens").getAsInt());
        assertEquals(1, body.getAsJsonArray("messages").size());
    }
}
