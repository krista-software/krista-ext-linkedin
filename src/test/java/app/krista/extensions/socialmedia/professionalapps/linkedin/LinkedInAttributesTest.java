package app.krista.extensions.socialmedia.professionalapps.linkedin;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LinkedInAttributesTest {

    @Test
    void defaults_emptyConfiguration_usesTheSpecifiedEndpointAndModel() {
        LinkedInAttributes attributes = new LinkedInAttributes(Map.of());

        assertEquals("https://api.anthropic.com", attributes.getBaseUrl());
        assertEquals("https://api.anthropic.com/v1/messages", attributes.getMessagesUrl());
        assertEquals("claude-opus-5-5", attributes.getModel());
        assertEquals("2023-06-01", attributes.getAnthropicVersion());
        assertFalse(attributes.isConfigured());
    }

    @Test
    void defaults_blankValues_fallBackToDefaults() {
        Map<String, Object> config = new HashMap<>();
        config.put(LinkedInAttributes.BASE_URL, "   ");
        config.put(LinkedInAttributes.MODEL, "");
        config.put(LinkedInAttributes.ANTHROPIC_VERSION, "  ");

        LinkedInAttributes attributes = new LinkedInAttributes(config);

        assertEquals("https://api.anthropic.com", attributes.getBaseUrl());
        assertEquals("claude-opus-5-5", attributes.getModel());
        assertEquals("2023-06-01", attributes.getAnthropicVersion());
    }

    @Test
    void overrides_areHonouredVerbatim() {
        Map<String, Object> config = new HashMap<>();
        config.put(LinkedInAttributes.API_KEY, "test-key-value");
        config.put(LinkedInAttributes.BASE_URL, "https://gateway.internal.example.com/anthropic/");
        config.put(LinkedInAttributes.MODEL, "claude-sonnet-5-5");
        config.put(LinkedInAttributes.ANTHROPIC_VERSION, "2024-01-01");

        LinkedInAttributes attributes = new LinkedInAttributes(config);

        assertEquals("https://gateway.internal.example.com/anthropic", attributes.getBaseUrl());
        assertEquals("https://gateway.internal.example.com/anthropic/v1/messages", attributes.getMessagesUrl());
        assertEquals("claude-sonnet-5-5", attributes.getModel());
        assertEquals("2024-01-01", attributes.getAnthropicVersion());
        assertTrue(attributes.isConfigured());
    }

    @Test
    void normalizeBaseUrl_stripsEveryTrailingSlash() {
        assertEquals("https://api.anthropic.com", LinkedInAttributes.normalizeBaseUrl("https://api.anthropic.com///"));
        assertEquals("https://api.anthropic.com", LinkedInAttributes.normalizeBaseUrl("  https://api.anthropic.com  "));
        assertEquals("https://api.anthropic.com", LinkedInAttributes.normalizeBaseUrl(""));
        assertEquals("https://api.anthropic.com", LinkedInAttributes.normalizeBaseUrl(null));
    }

    @Test
    void toSafeMap_neverContainsTheApiKey() {
        Map<String, Object> config = new HashMap<>();
        config.put(LinkedInAttributes.API_KEY, "super-secret-key");

        LinkedInAttributes attributes = new LinkedInAttributes(config);
        String rendered = attributes.toSafeMap().toString();

        assertFalse(rendered.contains("super-secret-key"), "toSafeMap() must never expose the API key");
        assertEquals(Boolean.TRUE, attributes.toSafeMap().get("API Key Configured"));
    }
}
