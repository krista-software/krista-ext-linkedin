package app.krista.extensions.socialmedia.professionalapps.linkedin.impl.prompt;

import app.krista.extensions.socialmedia.professionalapps.linkedin.impl.model.SuggestionInput;
import app.krista.extensions.socialmedia.professionalapps.linkedin.impl.model.SuggestionMode;

/**
 * Assembles the system and user prompts sent to the text-generation API.
 *
 * <p>Pure and stateless so the exact prompt wording is unit-testable. The prompts pin the response to
 * a strict JSON envelope, which {@code SuggestionTransformer} then maps onto the entities.
 */
public final class SuggestionPromptBuilder {

    /** JSON key carrying the repost-thought variants. */
    public static final String KEY_REPOST_THOUGHTS = "repostThoughts";
    /** JSON key carrying the comment variants. */
    public static final String KEY_COMMENTS = "comments";

    private SuggestionPromptBuilder() {
    }

    /** The role and output contract. Independent of the specific post. */
    public static String buildSystemPrompt(SuggestionMode mode, int variantCount) {
        StringBuilder sb = new StringBuilder();
        sb.append("You write LinkedIn engagement copy on behalf of a specific person. ")
                .append("You are given a LinkedIn post and a description of that person's persona. ")
                .append("Write in that persona's voice: their vocabulary, their level of formality, their point of view. ")
                .append("Never claim facts the post does not support, never invent statistics, and never use hashtags ")
                .append("or emoji unless the persona description explicitly calls for them.\n\n");

        sb.append("Produce exactly ").append(variantCount).append(" distinct ");
        if (mode == SuggestionMode.BOTH) {
            sb.append("repost thoughts and exactly ").append(variantCount).append(" distinct comments");
        } else if (mode == SuggestionMode.REPOST_THOUGHTS) {
            sb.append("repost thoughts");
        } else {
            sb.append("comments");
        }
        sb.append(". Each variant must take a genuinely different angle — not a reworded copy of another.\n\n");

        if (mode.includesRepostThoughts()) {
            sb.append("A repost thought is the short commentary the person adds above the post when resharing it. ")
                    .append("It should add their own perspective, not summarise the post. Aim for 1-3 sentences.\n");
        }
        if (mode.includesComments()) {
            sb.append("A comment is what the person leaves underneath the post. It should respond to the post ")
                    .append("directly and invite conversation. Aim for 1-3 sentences.\n");
        }

        sb.append("\nRespond with a single JSON object and nothing else — no markdown fences, no commentary ")
                .append("before or after. The object must have exactly these keys:\n");
        sb.append("{");
        if (mode.includesRepostThoughts()) {
            sb.append("\"").append(KEY_REPOST_THOUGHTS).append("\": [").append(quotedSlots(variantCount)).append("]");
        }
        if (mode == SuggestionMode.BOTH) {
            sb.append(", ");
        }
        if (mode.includesComments()) {
            sb.append("\"").append(KEY_COMMENTS).append("\": [").append(quotedSlots(variantCount)).append("]");
        }
        sb.append("}");
        return sb.toString();
    }

    /** The post, the persona and any caller instructions. */
    public static String buildUserPrompt(SuggestionInput input) {
        StringBuilder sb = new StringBuilder();
        sb.append("PERSONA TO WRITE AS:\n").append(input.getPersona().trim()).append("\n\n");
        sb.append("LINKEDIN POST URL:\n").append(input.getPostUrl().trim()).append("\n\n");
        sb.append("LINKEDIN POST TEXT:\n").append(input.getPostText().trim()).append("\n");
        if (input.hasAdditionalInstructions()) {
            sb.append("\nADDITIONAL INSTRUCTIONS FROM THE REQUESTER:\n")
                    .append(input.getAdditionalInstructions().trim()).append("\n");
        }
        return sb.toString();
    }

    private static String quotedSlots(int variantCount) {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= variantCount; i++) {
            if (i > 1) {
                sb.append(", ");
            }
            sb.append("\"variant ").append(i).append("\"");
        }
        return sb.toString();
    }
}
