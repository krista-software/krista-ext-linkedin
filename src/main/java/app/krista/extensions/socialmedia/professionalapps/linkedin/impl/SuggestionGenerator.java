package app.krista.extensions.socialmedia.professionalapps.linkedin.impl;

import app.krista.extensions.socialmedia.professionalapps.linkedin.impl.model.GeneratedSuggestions;
import app.krista.extensions.socialmedia.professionalapps.linkedin.impl.model.SuggestionInput;
import app.krista.extensions.socialmedia.professionalapps.linkedin.impl.model.SuggestionMode;
import app.krista.extensions.socialmedia.professionalapps.linkedin.impl.prompt.SuggestionPromptBuilder;
import app.krista.extensions.socialmedia.professionalapps.linkedin.impl.transformers.SuggestionTransformer;
import app.krista.extensions.socialmedia.professionalapps.linkedin.integration.TextCompleter;
import app.krista.extensions.socialmedia.professionalapps.linkedin.service.validation.SuggestionValidator;

import java.io.IOException;
import java.time.Clock;

/**
 * The end-to-end suggestion pipeline: validate → build prompts → call the completer → map to entities.
 *
 * <p>Framework-free and constructor-injected with a {@link TextCompleter}, so the whole pipeline is
 * unit-testable with a stub completer and no network.
 */
public class SuggestionGenerator {

    private final TextCompleter completer;
    private final String model;
    private final Clock clock;

    public SuggestionGenerator(TextCompleter completer, String model) {
        this(completer, model, Clock.systemUTC());
    }

    public SuggestionGenerator(TextCompleter completer, String model, Clock clock) {
        this.completer = completer;
        this.model = model;
        this.clock = clock == null ? Clock.systemUTC() : clock;
    }

    /**
     * @throws IllegalArgumentException if an input is invalid (classified INPUT_ERROR upstream)
     * @throws IOException              on a transport or service failure (classified SYSTEM_ERROR)
     */
    public GeneratedSuggestions generate(SuggestionInput input, SuggestionMode mode) throws IOException {
        // Validate before the outbound call, so a bad input never costs a generation request.
        SuggestionValidator.validate(input);

        String systemPrompt = SuggestionPromptBuilder.buildSystemPrompt(mode, input.getVariantCount());
        String userPrompt = SuggestionPromptBuilder.buildUserPrompt(input);

        String rawModelText = completer.complete(systemPrompt, userPrompt);

        return SuggestionTransformer.transform(rawModelText, input, mode, model, clock.millis());
    }
}
