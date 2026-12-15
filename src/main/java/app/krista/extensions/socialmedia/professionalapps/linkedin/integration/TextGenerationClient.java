package app.krista.extensions.socialmedia.professionalapps.linkedin.integration;

import app.krista.extensions.socialmedia.professionalapps.linkedin.LinkedInAttributes;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import okhttp3.ConnectionPool;
import okhttp3.Interceptor;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

/**
 * HTTP connector for the text-generation API.
 *
 * <p>Target, exactly as specified for this build: {@code POST https://api.anthropic.com/v1/messages}
 * with the model id {@code claude-opus-5-5}. Both are configuration ({@link LinkedInAttributes}) so an
 * operator can retarget the deployment without a rebuild; the values above are the defaults.
 *
 * <p>Framework-free apart from nothing at all — it carries no Krista annotations, so it is unit-testable
 * against okhttp MockWebServer. Auth and retry are interceptors; there is one {@code execute()} path and
 * one status-to-exception mapping point.
 *
 * <p>The API key is never logged, never echoed into an exception message, and never placed in a URL.
 */
public class TextGenerationClient implements TextCompleter {

    private static final Logger LOG = LoggerFactory.getLogger(TextGenerationClient.class);
    private static final MediaType JSON_MEDIA_TYPE = MediaType.get("application/json; charset=utf-8");

    /** Shared pool/dispatcher across every per-request client instance. */
    private static final OkHttpClient BASE_CLIENT = new OkHttpClient.Builder()
            .connectionPool(new ConnectionPool(20, 5, TimeUnit.MINUTES))
            .build();

    /** Single Gson instance for every (de)serialisation this client does. */
    static final Gson GSON = new GsonBuilder().create();

    /** Generous enough for five variants of two kinds of copy. */
    static final int MAX_TOKENS = 2048;
    /** A one-token probe is enough to prove the key, the version header and the model id all work. */
    static final int PROBE_MAX_TOKENS = 1;

    static final String ERR_UNAUTHORIZED =
            "The text-generation service rejected the API Key. Check the API Key field in the Setup tab.";
    static final String ERR_FORBIDDEN =
            "The text-generation service refused the request. Check that the API Key has access to the "
                    + "configured Model.";
    static final String ERR_BAD_REQUEST =
            "The text-generation service rejected the request. Check the Model and Anthropic Version "
                    + "fields in the Setup tab.";
    static final String ERR_RATE_LIMITED =
            "The text-generation service is rate limiting this account. Retry in a few moments.";

    private final String messagesUrl;
    private final String model;
    private final OkHttpClient http;

    public TextGenerationClient(LinkedInAttributes attributes) {
        this(attributes, new RetryInterceptor());
    }

    TextGenerationClient(LinkedInAttributes attributes, Interceptor retryInterceptor) {
        if (attributes == null) {
            throw new IllegalStateException("Not configured — complete the Setup tab.");
        }
        if (!attributes.isConfigured()) {
            throw new SecurityException("API Key is not configured. Enter it in the Setup tab, then run "
                    + "Test Connection.");
        }
        this.messagesUrl = attributes.getMessagesUrl();
        this.model = attributes.getModel();
        final String apiKey = attributes.getApiKey();
        final String anthropicVersion = attributes.getAnthropicVersion();
        this.http = BASE_CLIENT.newBuilder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(attributes.getTimeoutSeconds(), TimeUnit.SECONDS)
                .writeTimeout(attributes.getTimeoutSeconds(), TimeUnit.SECONDS)
                .addInterceptor(chain -> addHeaders(chain, apiKey, anthropicVersion))
                .addInterceptor(retryInterceptor)
                .build();
    }

    private static Response addHeaders(Interceptor.Chain chain, String apiKey, String anthropicVersion)
            throws IOException {
        Request request = chain.request().newBuilder()
                .addHeader("x-api-key", apiKey)
                .addHeader("anthropic-version", anthropicVersion)
                .addHeader("content-type", "application/json")
                .addHeader("accept", "application/json")
                .build();
        // URL and method only — never the key, never the body.
        LOG.info("Text generation API {} {}", request.method(), request.url().encodedPath());
        return chain.proceed(request);
    }

    @Override
    public String complete(String systemPrompt, String userPrompt) throws IOException {
        JsonObject body = buildRequestBody(model, systemPrompt, userPrompt, MAX_TOKENS);
        JsonObject response = postJson(body);
        return extractText(response);
    }

    /**
     * Minimal probe used by Test Connection. Proves the key, the version header and the model id are
     * accepted without generating real content.
     */
    public void ping() throws IOException {
        JsonObject body = buildRequestBody(model, null, "ping", PROBE_MAX_TOKENS);
        postJson(body);
    }

    static JsonObject buildRequestBody(String model, String systemPrompt, String userPrompt, int maxTokens) {
        JsonObject message = new JsonObject();
        message.addProperty("role", "user");
        message.addProperty("content", userPrompt);

        JsonArray messages = new JsonArray();
        messages.add(message);

        JsonObject body = new JsonObject();
        body.addProperty("model", model);
        body.addProperty("max_tokens", maxTokens);
        // Only non-blank optional properties are added.
        if (systemPrompt != null && !systemPrompt.isBlank()) {
            body.addProperty("system", systemPrompt);
        }
        body.add("messages", messages);
        return body;
    }

    private JsonObject postJson(JsonObject body) throws IOException {
        Request request = new Request.Builder()
                .url(messagesUrl)
                .post(RequestBody.create(body.toString(), JSON_MEDIA_TYPE))
                .build();
        try (Response response = http.newCall(request).execute()) {
            String payload = response.body() != null ? response.body().string() : "";
            if (!response.isSuccessful()) {
                handleErrorResponse(response.code(), payload);
            }
            if (payload.isBlank()) {
                return new JsonObject();
            }
            JsonElement parsed = GSON.fromJson(payload, JsonElement.class);
            return parsed != null && parsed.isJsonObject() ? parsed.getAsJsonObject() : new JsonObject();
        }
    }

    /** Concatenates every text block of the reply. */
    static String extractText(JsonObject response) {
        if (response == null || !response.has("content") || !response.get("content").isJsonArray()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (JsonElement element : response.getAsJsonArray("content")) {
            if (!element.isJsonObject()) {
                continue;
            }
            JsonObject block = element.getAsJsonObject();
            if (block.has("text") && !block.get("text").isJsonNull()) {
                sb.append(block.get("text").getAsString());
            }
        }
        return sb.toString();
    }

    /**
     * The single status-to-exception mapping point.
     *
     * <p>{@link SecurityException} is classified AUTHENTICATION_ERROR by the Area's audited wrapper,
     * {@link IllegalArgumentException} INPUT_ERROR, and {@link IOException} SYSTEM_ERROR. The vendor's
     * own message is appended for diagnostics; the full response is logged, never the key.
     */
    static void handleErrorResponse(int code, String payload) throws IOException {
        String apiMessage = extractErrorMessage(payload);
        LOG.error("Text generation API error: HTTP {} | message='{}'", code, apiMessage);
        switch (code) {
            case 401 -> throw new SecurityException(withDetail(ERR_UNAUTHORIZED, apiMessage));
            case 403 -> throw new SecurityException(withDetail(ERR_FORBIDDEN, apiMessage));
            case 400, 404, 422 -> throw new IllegalArgumentException(withDetail(ERR_BAD_REQUEST, apiMessage));
            case 429 -> throw new IOException(withDetail(ERR_RATE_LIMITED, apiMessage));
            default -> throw new IOException("The text-generation service returned HTTP " + code
                    + (apiMessage.isBlank() ? "." : ": " + apiMessage));
        }
    }

    /** Reads {@code error.message}, falling back to {@code message}, then to a truncated body. */
    static String extractErrorMessage(String payload) {
        if (payload == null || payload.isBlank()) {
            return "";
        }
        try {
            JsonElement parsed = GSON.fromJson(payload, JsonElement.class);
            if (parsed != null && parsed.isJsonObject()) {
                JsonObject object = parsed.getAsJsonObject();
                if (object.has("error") && object.get("error").isJsonObject()) {
                    JsonObject error = object.getAsJsonObject("error");
                    if (error.has("message") && !error.get("message").isJsonNull()) {
                        return error.get("message").getAsString();
                    }
                }
                if (object.has("message") && !object.get("message").isJsonNull()) {
                    return object.get("message").getAsString();
                }
            }
        } catch (RuntimeException ignored) {
            // fall through to the truncated raw body
        }
        return payload.length() > 200 ? payload.substring(0, 200) : payload;
    }

    private static String withDetail(String friendly, String apiMessage) {
        return apiMessage == null || apiMessage.isBlank() ? friendly : friendly + " (" + apiMessage + ")";
    }

    /** Exposed for diagnostics/tests; contains no secret. */
    public String getMessagesUrl() {
        return messagesUrl;
    }

    public String getModel() {
        return model;
    }
}
