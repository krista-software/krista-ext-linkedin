package app.krista.extensions.socialmedia.professionalapps.linkedin.service.validation;

import app.krista.extensions.socialmedia.professionalapps.linkedin.impl.model.SuggestionInput;

import java.net.URI;
import java.util.Locale;

/**
 * Fail-fast input validation for the Post Engagement requests.
 *
 * <p>Every failure throws {@link IllegalArgumentException} carrying FIELD + WHY + EXAMPLE. That
 * exception is what the Area's audited wrapper classifies as an INPUT error, so the caller sees an
 * actionable message rather than a downstream HTTP failure. Validation always runs <em>before</em>
 * the outbound call, so a bad input never costs a generation request.
 */
public final class SuggestionValidator {

    /** Upper bound on the post body, to keep a single prompt bounded. */
    public static final int MAX_POST_TEXT_CHARS = 20_000;
    /** Upper bound on the persona description. */
    public static final int MAX_PERSONA_CHARS = 4_000;
    /** Upper bound on the free-text extra instructions. */
    public static final int MAX_INSTRUCTIONS_CHARS = 2_000;

    private SuggestionValidator() {
    }

    public static void validate(SuggestionInput input) {
        requireNonNull(input, "Input");
        validatePostUrl(input.getPostUrl());
        validatePostText(input.getPostText());
        validatePersona(input.getPersona());
        validateVariantCount(input.getVariantCount());
        validateAdditionalInstructions(input.getAdditionalInstructions());
    }

    static void validatePostUrl(String postUrl) {
        requireNonEmpty(postUrl, "Post URL");
        String trimmed = postUrl.trim();
        URI uri;
        try {
            uri = URI.create(trimmed);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Post URL is not a valid URL. Provide the full web address of the "
                    + "LinkedIn post. Example: https://www.linkedin.com/posts/janedoe_activity-7100000000000000000-AbCd");
        }
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        if (!("http".equals(scheme) || "https".equals(scheme)) || uri.getHost() == null || uri.getHost().isBlank()) {
            throw new IllegalArgumentException("Post URL must be an absolute http or https URL. Example: "
                    + "https://www.linkedin.com/posts/janedoe_activity-7100000000000000000-AbCd");
        }
    }

    static void validatePostText(String postText) {
        requireNonEmpty(postText, "Post Text");
        if (postText.length() > MAX_POST_TEXT_CHARS) {
            throw new IllegalArgumentException("Post Text is too long (" + postText.length() + " characters). "
                    + "Provide at most " + MAX_POST_TEXT_CHARS + " characters — trim the post body before calling.");
        }
    }

    static void validatePersona(String persona) {
        requireNonEmpty(persona, "Persona");
        if (persona.length() > MAX_PERSONA_CHARS) {
            throw new IllegalArgumentException("Persona is too long (" + persona.length() + " characters). "
                    + "Provide at most " + MAX_PERSONA_CHARS + " characters. Example: 'A pragmatic data-platform "
                    + "engineering leader who writes plainly and avoids hype.'");
        }
    }

    static void validateVariantCount(int variantCount) {
        if (variantCount < SuggestionInput.MIN_VARIANT_COUNT || variantCount > SuggestionInput.MAX_VARIANT_COUNT) {
            throw new IllegalArgumentException("Variant Count must be between " + SuggestionInput.MIN_VARIANT_COUNT
                    + " and " + SuggestionInput.MAX_VARIANT_COUNT + " (received " + variantCount
                    + "). Leave it blank for the default of " + SuggestionInput.DEFAULT_VARIANT_COUNT + ".");
        }
    }

    static void validateAdditionalInstructions(String additionalInstructions) {
        if (additionalInstructions != null && additionalInstructions.length() > MAX_INSTRUCTIONS_CHARS) {
            throw new IllegalArgumentException("Additional Instructions is too long ("
                    + additionalInstructions.length() + " characters). Provide at most " + MAX_INSTRUCTIONS_CHARS
                    + " characters. Example: 'Keep every suggestion under 300 characters and avoid emoji.'");
        }
    }

    static void requireNonEmpty(String value, String field) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(field + " is required. Please provide a value for " + field + ".");
        }
    }

    static void requireNonNull(Object value, String field) {
        if (value == null) {
            throw new IllegalArgumentException(field + " is required.");
        }
    }
}
