package app.krista.extensions.socialmedia.professionalapps.linkedin;

import app.krista.extension.executor.Invoker;
import org.jvnet.hk2.annotations.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.inject.Inject;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * LinkedIn extension connection configuration.
 *
 * <p>Authentication pattern A: exactly one secured credential ({@link #API_KEY}) plus the base URL.
 * There is no LinkedIn credential anywhere in this extension — the post text is supplied by the
 * calling workflow, so the only outbound call is to the text-generation API, and the API key is that
 * call's identity.
 *
 * <p>{@link #MODEL} and {@link #ANTHROPIC_VERSION} are non-credential configuration: they let an
 * operator retarget the deployment without a rebuild. They are deliberately NOT secured and are not a
 * second identity.
 *
 * <p>The key strings are the saved-configuration contract — keep them stable across releases.
 */
@Service
public class LinkedInAttributes {

    private static final Logger LOG = LoggerFactory.getLogger(LinkedInAttributes.class);

    /** The one secured credential. Sent as the {@code x-api-key} header. */
    public static final String API_KEY = "API Key";
    public static final String BASE_URL = "Base URL";
    public static final String MODEL = "Model";
    public static final String ANTHROPIC_VERSION = "Anthropic Version";

    /** Endpoint exactly as specified for this build. */
    public static final String DEFAULT_BASE_URL = "https://api.anthropic.com";
    public static final String MESSAGES_PATH = "/v1/messages";
    /** Model id exactly as specified for this build. */
    public static final String DEFAULT_MODEL = "claude-opus-5-5";
    public static final String DEFAULT_ANTHROPIC_VERSION = "2023-06-01";

    private static final int DEFAULT_TIMEOUT_SECONDS = 120;

    private String apiKey;
    private String baseUrl;
    private String model;
    private String anthropicVersion;

    @Inject
    public LinkedInAttributes(Invoker invoker) {
        this(invoker == null ? Map.of() : invoker.getAttributes());
    }

    public LinkedInAttributes(Map<String, Object> attributes) {
        update(attributes);
    }

    public static LinkedInAttributes create(Invoker invoker, Map<String, Object> attributes) {
        LinkedInAttributes result = new LinkedInAttributes(invoker);
        result.update(attributes);
        return result;
    }

    public static LinkedInAttributes create(Map<String, Object> attributes) {
        return new LinkedInAttributes(attributes);
    }

    public final void update(Map<String, Object> attributes) {
        this.apiKey = getString(attributes, API_KEY, "");
        this.baseUrl = normalizeBaseUrl(getString(attributes, BASE_URL, DEFAULT_BASE_URL));
        this.model = blankTo(getString(attributes, MODEL, DEFAULT_MODEL), DEFAULT_MODEL);
        this.anthropicVersion =
                blankTo(getString(attributes, ANTHROPIC_VERSION, DEFAULT_ANTHROPIC_VERSION), DEFAULT_ANTHROPIC_VERSION);
        // Never log the API key — not even masked length. Only non-secret configuration is logged.
        LOG.info("LinkedIn attributes updated - Base URL: {}, Model: {}, API key configured: {}",
                baseUrl, model, !this.apiKey.isBlank());
    }

    /** Strips a trailing slash so {@code baseUrl + path} never produces a double slash. */
    static String normalizeBaseUrl(String raw) {
        String value = raw == null ? "" : raw.trim();
        if (value.isEmpty()) {
            return DEFAULT_BASE_URL;
        }
        while (value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }
        return value;
    }

    private static String blankTo(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private static String getString(Map<String, Object> attributes, String key, String defaultValue) {
        Object value = attributes == null ? null : attributes.get(key);
        if (value == null) {
            return defaultValue;
        }
        String text = value.toString();
        return text.isBlank() ? defaultValue : text;
    }

    public String getApiKey() {
        return apiKey;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public String getModel() {
        return model;
    }

    public String getAnthropicVersion() {
        return anthropicVersion;
    }

    public String getMessagesUrl() {
        return baseUrl + MESSAGES_PATH;
    }

    public int getTimeoutSeconds() {
        return DEFAULT_TIMEOUT_SECONDS;
    }

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }

    /** Non-secret view of the configuration, for diagnostics. Never contains the API key. */
    public Map<String, Object> toSafeMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put(BASE_URL, baseUrl);
        map.put(MODEL, model);
        map.put(ANTHROPIC_VERSION, anthropicVersion);
        map.put("API Key Configured", isConfigured());
        return map;
    }
}
