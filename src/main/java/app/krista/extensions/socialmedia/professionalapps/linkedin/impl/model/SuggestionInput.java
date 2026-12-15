package app.krista.extensions.socialmedia.professionalapps.linkedin.impl.model;

/**
 * The caller-supplied inputs shared by every Post Engagement request.
 *
 * <p>Framework-free on purpose — the catalog requests translate their typed {@code @Field}
 * parameters into this holder so that validation, prompt building and generation stay unit-testable.
 */
public final class SuggestionInput {

    /** Variants produced when the caller leaves Variant Count blank. */
    public static final int DEFAULT_VARIANT_COUNT = 3;
    public static final int MIN_VARIANT_COUNT = 1;
    public static final int MAX_VARIANT_COUNT = 5;

    private final String postUrl;
    private final String postText;
    private final String persona;
    private final int variantCount;
    private final String additionalInstructions;

    public SuggestionInput(String postUrl,
                           String postText,
                           String persona,
                           int variantCount,
                           String additionalInstructions) {
        this.postUrl = postUrl;
        this.postText = postText;
        this.persona = persona;
        this.variantCount = variantCount;
        this.additionalInstructions = additionalInstructions;
    }

    /**
     * Builds an input from the raw catalog-request parameters, applying the Variant Count default.
     * A blank/absent count becomes {@link #DEFAULT_VARIANT_COUNT}; an out-of-range one is preserved
     * verbatim so validation can reject it with an actionable message rather than silently clamping.
     */
    public static SuggestionInput of(String postUrl,
                                     String postText,
                                     String persona,
                                     Double variantCount,
                                     String additionalInstructions) {
        int count = variantCount == null ? DEFAULT_VARIANT_COUNT : (int) Math.round(variantCount);
        return new SuggestionInput(postUrl, postText, persona, count, additionalInstructions);
    }

    public String getPostUrl() {
        return postUrl;
    }

    public String getPostText() {
        return postText;
    }

    public String getPersona() {
        return persona;
    }

    public int getVariantCount() {
        return variantCount;
    }

    public String getAdditionalInstructions() {
        return additionalInstructions;
    }

    public boolean hasAdditionalInstructions() {
        return additionalInstructions != null && !additionalInstructions.isBlank();
    }
}
