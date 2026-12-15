package app.krista.extensions.socialmedia.professionalapps.linkedin;

import app.krista.extension.authorization.RequestAuthenticator;
import app.krista.extension.executor.Invoker;
import app.krista.extension.impl.anno.ChangeLog;
import app.krista.extension.impl.anno.Containerize;
import app.krista.extension.impl.anno.Extension;
import app.krista.extension.impl.anno.Field;
import app.krista.extension.impl.anno.InvokerRequest;
import app.krista.extension.impl.anno.Java;
import app.krista.extension.impl.anno.StaticResource;
import app.krista.extensions.socialmedia.professionalapps.linkedin.service.SuggestionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.inject.Inject;
import java.io.IOException;
import java.util.Locale;
import java.util.Map;

/**
 * LinkedIn extension entry point.
 *
 * <p>Given a LinkedIn post URL, the post's text and a persona description, this extension suggests
 * repost thoughts and comments written in that persona's voice. It is suggestion-only — it never
 * posts, reshares or comments on the user's behalf.
 *
 * <p><b>Authentication pattern A.</b> The post text is supplied by the calling workflow, so the
 * extension holds NO LinkedIn credential and makes no call to LinkedIn. The one secured field below
 * is the API key for the text-generation service, which is the only outbound call this extension
 * makes. Pattern A rules out a username / client-id field — the key is the identity.
 */
// --- Setup-tab connection fields ---------------------------------------------------------------
// Exactly ONE secured credential (API Key) + BASE_URL, per authentication-patterns.md Pattern A.
// Model and Anthropic Version are NOT credentials and NOT a second identity: they are plain
// configuration, unsecured on purpose, so an operator can retarget the deployment (a different model
// id, a newer API version header) without a rebuild. Defaults live in LinkedInAttributes.
@Field.Text(value = LinkedInAttributes.API_KEY, isSecured = true)
@Field.Text(value = LinkedInAttributes.BASE_URL, required = false)
@Field.Text(value = LinkedInAttributes.MODEL, required = false)
@Field.Text(value = LinkedInAttributes.ANTHROPIC_VERSION, required = false)
// logo = "/META-INF/logo.png" suppresses the descriptor's logo so it never points at a META-INF/logo.png the jar does
// not contain. Drop an icon at src/main/resources/META-INF/logo.png and set logo = "/META-INF/logo.png"
// to show one.
@Extension(name = "LinkedIn",
        version = "1.0.0",
        description = "Suggest LinkedIn repost thoughts and comments written in a chosen persona's voice.",
        logo = "",
        implementationModel = Extension.ImplementationModel.Krista_4_O)
@Containerize(baseImageVersion = "3.6.2-sp3")
@StaticResource(path = "docs", file = "docs")
@ChangeLog(file = "docs/pages/release-notes.md")
@Java(version = Java.Version.JAVA_21)
public final class LinkedInExtension {

    private static final Logger LOGGER = LoggerFactory.getLogger(LinkedInExtension.class);

    private final Invoker invoker;
    private final LinkedInAttributes attributes;
    private final SuggestionService suggestionService;
    private final LinkedInRequestAuthenticator requestAuthenticator;

    @Inject
    public LinkedInExtension(Invoker invoker, LinkedInAttributes attributes, SuggestionService suggestionService) {
        this.invoker = invoker;
        this.attributes = attributes;
        this.suggestionService = suggestionService;
        // Plain `new`, never HK2: the authenticator needs the bare String invoker id, which HK2 cannot
        // bind in this container. Deriving it from the already-injected Invoker keeps the constructor
        // resolvable — a failure here would blank every custom tab, Documentation included.
        this.requestAuthenticator = new LinkedInRequestAuthenticator(invoker.getInvokerId());
    }

    /** Setup-tab tabs. Pattern A uses the standard Setup tab for credentials — no Authentication tab. */
    @InvokerRequest(InvokerRequest.Type.CUSTOM_TABS)
    public Map<String, String> customTabs() {
        return Map.of("Documentation", "static/docs");
    }

    /** Validate configuration before it is saved. Throw to reject. */
    @InvokerRequest(InvokerRequest.Type.VALIDATE_ATTRIBUTES)
    public void validateAttributes(Map<String, Object> connectionAttributes) throws IOException {
        LinkedInAttributes candidate = LinkedInAttributes.create(invoker, connectionAttributes);
        if (candidate.getApiKey().isBlank()) {
            throw new IllegalArgumentException("API Key is required. Paste the text-generation service "
                    + "API key into the API Key field.");
        }
        String baseUrl = candidate.getBaseUrl();
        if (!baseUrl.toLowerCase(Locale.ROOT).startsWith("https://")) {
            throw new IllegalArgumentException("Base URL must start with https:// (received '" + baseUrl
                    + "'). Leave it blank to use " + LinkedInAttributes.DEFAULT_BASE_URL + ".");
        }
        if (candidate.getModel().isBlank()) {
            throw new IllegalArgumentException("Model must not be blank. Leave it empty to use the default "
                    + LinkedInAttributes.DEFAULT_MODEL + ".");
        }
        LOGGER.info("Validated LinkedIn configuration for invoker {} - Base URL: {}, Model: {}",
                invoker.getInvokerId(), baseUrl, candidate.getModel());
    }

    /**
     * Setup-tab Test Connection button. Checks the configuration already saved, with one cheap, real
     * call against the configured endpoint. Throwing marks the test failed; the message never carries
     * the API key.
     */
    @InvokerRequest(InvokerRequest.Type.TEST_CONNECTION)
    public void testConnection() throws IOException {
        if (!attributes.isConfigured()) {
            throw new IllegalStateException("API Key is not configured. Enter it in the Setup tab and save, "
                    + "then run Test Connection again.");
        }
        try {
            suggestionService.verifyConnectivity();
            LOGGER.info("Test Connection succeeded for invoker {} against {}",
                    invoker.getInvokerId(), attributes.getMessagesUrl());
        } catch (IOException e) {
            LOGGER.error("Test Connection failed for invoker {} against {}",
                    invoker.getInvokerId(), attributes.getMessagesUrl(), e);
            throw e;
        } catch (Exception e) {
            LOGGER.error("Test Connection failed for invoker {} against {}",
                    invoker.getInvokerId(), attributes.getMessagesUrl(), e);
            throw new IOException(e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage(), e);
        }
    }

    /** React to Setup-tab configuration changes. */
    @InvokerRequest(InvokerRequest.Type.INVOKER_UPDATED)
    public void attributesUpdated(Map<String, Object> oldAttributes, Map<String, Object> newAttributes) {
        attributes.update(newAttributes);
    }

    /** Register the request authenticator used for catalog-request authorization. */
    @InvokerRequest(InvokerRequest.Type.AUTHENTICATOR)
    public RequestAuthenticator getRequestAuthenticator() {
        return requestAuthenticator;
    }
}
