package app.krista.extensions.socialmedia.professionalapps.linkedin.impl.transformers;

import app.krista.extensions.socialmedia.professionalapps.linkedin.catalog.entities.PostComment;
import app.krista.extensions.socialmedia.professionalapps.linkedin.catalog.entities.RepostThought;
import app.krista.extensions.socialmedia.professionalapps.linkedin.impl.model.GeneratedSuggestions;
import app.krista.extensions.socialmedia.professionalapps.linkedin.impl.model.SuggestionInput;
import app.krista.extensions.socialmedia.professionalapps.linkedin.impl.model.SuggestionMode;
import app.krista.extensions.socialmedia.professionalapps.linkedin.impl.prompt.SuggestionPromptBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Maps the text-generation API's reply onto the typed {@code @Entity} classes.
 *
 * <p>Stateless and static. The model is asked for a bare JSON object, but models sometimes wrap it in
 * a markdown fence or add a sentence around it, so the raw text is unwrapped before parsing. If fewer
 * variants come back than were requested, whatever arrived is mapped — a short answer is not an error.
 * If more come back, the surplus is dropped so the caller gets what it asked for. Unparseable output
 * is a genuine failure and throws {@link IllegalStateException}.
 */
public final class SuggestionTransformer {

    private SuggestionTransformer() {
    }

    public static GeneratedSuggestions transform(String rawModelText,
                                                 SuggestionInput input,
                                                 SuggestionMode mode,
                                                 String model,
                                                 long generatedOn) {
        JsonObject json = parseEnvelope(rawModelText);

        List<RepostThought> thoughts = new ArrayList<>();
        if (mode.includesRepostThoughts()) {
            List<String> values = readStrings(json, SuggestionPromptBuilder.KEY_REPOST_THOUGHTS,
                    input.getVariantCount());
            for (int i = 0; i < values.size(); i++) {
                thoughts.add(toRepostThought(values.get(i), i + 1, input, model, generatedOn));
            }
        }

        List<PostComment> comments = new ArrayList<>();
        if (mode.includesComments()) {
            List<String> values = readStrings(json, SuggestionPromptBuilder.KEY_COMMENTS, input.getVariantCount());
            for (int i = 0; i < values.size(); i++) {
                comments.add(toPostComment(values.get(i), i + 1, input, model, generatedOn));
            }
        }

        if (thoughts.isEmpty() && comments.isEmpty()) {
            throw new IllegalStateException("The text-generation service returned no usable suggestions. "
                    + "Retry the request; if it keeps happening, simplify the Persona or Additional Instructions.");
        }
        return new GeneratedSuggestions(thoughts, comments);
    }

    static RepostThought toRepostThought(String text,
                                         int variantNumber,
                                         SuggestionInput input,
                                         String model,
                                         long generatedOn) {
        RepostThought entity = new RepostThought();
        entity.id = UUID.randomUUID().toString();
        entity.variantNumber = (double) variantNumber;
        entity.thought = text;
        entity.postUrl = input.getPostUrl();
        entity.persona = input.getPersona();
        entity.characterCount = (double) text.length();
        entity.model = model;
        entity.generatedOn = generatedOn;
        return entity;
    }

    static PostComment toPostComment(String text,
                                     int variantNumber,
                                     SuggestionInput input,
                                     String model,
                                     long generatedOn) {
        PostComment entity = new PostComment();
        entity.id = UUID.randomUUID().toString();
        entity.variantNumber = (double) variantNumber;
        entity.comment = text;
        entity.postUrl = input.getPostUrl();
        entity.persona = input.getPersona();
        entity.characterCount = (double) text.length();
        entity.model = model;
        entity.generatedOn = generatedOn;
        return entity;
    }

    /** Unwraps markdown fences / surrounding prose and parses the JSON object. */
    static JsonObject parseEnvelope(String rawModelText) {
        if (rawModelText == null || rawModelText.isBlank()) {
            throw new IllegalStateException("The text-generation service returned an empty response. "
                    + "Retry the request.");
        }
        String candidate = stripFences(rawModelText).trim();
        int start = candidate.indexOf('{');
        int end = candidate.lastIndexOf('}');
        if (start < 0 || end <= start) {
            throw new IllegalStateException("The text-generation service did not return the expected JSON "
                    + "response. Retry the request; if it keeps happening, simplify the Additional Instructions.");
        }
        String jsonText = candidate.substring(start, end + 1);
        try {
            JsonElement parsed = JsonParser.parseString(jsonText);
            if (!parsed.isJsonObject()) {
                throw new IllegalStateException("The text-generation service returned JSON that was not an object.");
            }
            return parsed.getAsJsonObject();
        } catch (IllegalStateException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new IllegalStateException("The text-generation service returned malformed JSON. "
                    + "Retry the request.", e);
        }
    }

    /** Reads up to {@code limit} non-blank strings from a JSON array field. Never null. */
    static List<String> readStrings(JsonObject json, String key, int limit) {
        List<String> values = new ArrayList<>();
        if (json == null || !json.has(key) || json.get(key).isJsonNull() || !json.get(key).isJsonArray()) {
            return values;
        }
        JsonArray array = json.getAsJsonArray(key);
        for (JsonElement element : array) {
            if (values.size() >= limit) {
                break;
            }
            // Only string primitives are suggestions — a stray number or boolean is not copy.
            if (element == null || element.isJsonNull() || !element.isJsonPrimitive()
                    || !element.getAsJsonPrimitive().isString()) {
                continue;
            }
            String text = element.getAsString();
            if (text != null && !text.isBlank()) {
                values.add(text.trim());
            }
        }
        return values;
    }

    /** Removes a leading ```json / ``` fence and its trailing counterpart, if present. */
    static String stripFences(String text) {
        String value = text.trim();
        if (!value.startsWith("```")) {
            return value;
        }
        int firstLineEnd = value.indexOf('\n');
        if (firstLineEnd < 0) {
            return value;
        }
        String body = value.substring(firstLineEnd + 1);
        int closing = body.lastIndexOf("```");
        return closing >= 0 ? body.substring(0, closing) : body;
    }
}
