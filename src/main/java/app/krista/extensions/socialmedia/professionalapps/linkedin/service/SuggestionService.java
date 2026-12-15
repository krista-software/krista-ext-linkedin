package app.krista.extensions.socialmedia.professionalapps.linkedin.service;

import app.krista.extensions.socialmedia.professionalapps.linkedin.LinkedInAttributes;
import app.krista.extensions.socialmedia.professionalapps.linkedin.impl.SuggestionGenerator;
import app.krista.extensions.socialmedia.professionalapps.linkedin.impl.model.GeneratedSuggestions;
import app.krista.extensions.socialmedia.professionalapps.linkedin.impl.model.SuggestionInput;
import app.krista.extensions.socialmedia.professionalapps.linkedin.impl.model.SuggestionMode;
import app.krista.extensions.socialmedia.professionalapps.linkedin.integration.TextGenerationClient;
import org.jvnet.hk2.annotations.Service;

import javax.inject.Inject;

/**
 * Thin HK2 wiring between the catalog requests and the framework-free pipeline.
 *
 * <p>Holds no logic of its own: it builds a fresh {@link TextGenerationClient} per request from the
 * current connection attributes (so a Setup-tab change takes effect immediately) and hands it to
 * {@link SuggestionGenerator}, which is where the real work and the unit tests live.
 *
 * <p>Only {@link LinkedInAttributes} is injected — an HK2 {@code @Service}. Nothing here takes a bare
 * {@code String} constructor parameter, which HK2 cannot bind in this container.
 */
@Service
public class SuggestionService {

    private final LinkedInAttributes attributes;

    @Inject
    public SuggestionService(LinkedInAttributes attributes) {
        this.attributes = attributes;
    }

    public GeneratedSuggestions generate(SuggestionInput input, SuggestionMode mode) throws Exception {
        TextGenerationClient client = new TextGenerationClient(attributes);
        return new SuggestionGenerator(client, attributes.getModel()).generate(input, mode);
    }

    /** One cheap, real call against the configured endpoint — used by Test Connection. */
    public void verifyConnectivity() throws Exception {
        new TextGenerationClient(attributes).ping();
    }

    public boolean isConfigured() {
        return attributes != null && attributes.isConfigured();
    }

    public LinkedInAttributes getAttributes() {
        return attributes;
    }
}
