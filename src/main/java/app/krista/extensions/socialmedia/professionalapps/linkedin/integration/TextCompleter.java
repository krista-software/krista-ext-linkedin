package app.krista.extensions.socialmedia.professionalapps.linkedin.integration;

import java.io.IOException;

/**
 * The one outbound capability the suggestion logic needs: turn a system prompt + user prompt into
 * generated text.
 *
 * <p>Keeping this behind an interface is what lets {@code SuggestionGenerator} be unit-tested without
 * a network or the Krista runtime. {@link TextGenerationClient} is the production implementation.
 */
@FunctionalInterface
public interface TextCompleter {

    /**
     * @return the model's raw text reply (never null)
     * @throws IOException on a transport failure or a non-success response that is not an auth/input error
     */
    String complete(String systemPrompt, String userPrompt) throws IOException;
}
