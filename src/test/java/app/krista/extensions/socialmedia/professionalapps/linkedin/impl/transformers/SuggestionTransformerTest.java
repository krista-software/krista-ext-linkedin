package app.krista.extensions.socialmedia.professionalapps.linkedin.impl.transformers;

import app.krista.extensions.socialmedia.professionalapps.linkedin.catalog.entities.PostComment;
import app.krista.extensions.socialmedia.professionalapps.linkedin.catalog.entities.RepostThought;
import app.krista.extensions.socialmedia.professionalapps.linkedin.impl.model.GeneratedSuggestions;
import app.krista.extensions.socialmedia.professionalapps.linkedin.impl.model.SuggestionInput;
import app.krista.extensions.socialmedia.professionalapps.linkedin.impl.model.SuggestionMode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SuggestionTransformerTest {

    private static final String URL = "https://www.linkedin.com/posts/janedoe_activity-7100000000000000000-AbCd";
    private static final String POST = "We shipped our data platform migration this quarter.";
    private static final String PERSONA = "A pragmatic engineering leader who writes plainly.";
    private static final String MODEL = "claude-opus-5-5";
    private static final long GENERATED_ON = 1_765_000_000_000L;

    private static final String THREE_OF_EACH = """
            {"repostThoughts": ["Thought one.", "Thought two.", "Thought three."],
             "comments": ["Comment one.", "Comment two.", "Comment three."]}
            """;

    private static SuggestionInput input(int variantCount) {
        return new SuggestionInput(URL, POST, PERSONA, variantCount, null);
    }

    @Test
    void transform_bothMode_mapsEveryVariantOntoTypedEntities() {
        GeneratedSuggestions result =
                SuggestionTransformer.transform(THREE_OF_EACH, input(3), SuggestionMode.BOTH, MODEL, GENERATED_ON);

        assertEquals(3, result.getRepostThoughts().size());
        assertEquals(3, result.getComments().size());
        assertEquals(6, result.getTotalCount());

        RepostThought first = result.getRepostThoughts().get(0);
        assertEquals("Thought one.", first.thought);
        assertEquals(1.0d, first.variantNumber);
        assertEquals(URL, first.postUrl);
        assertEquals(PERSONA, first.persona);
        assertEquals(MODEL, first.model);
        assertEquals(GENERATED_ON, first.generatedOn);
        assertEquals((double) "Thought one.".length(), first.characterCount);
        assertNotNull(first.id);

        PostComment comment = result.getComments().get(2);
        assertEquals("Comment three.", comment.comment);
        assertEquals(3.0d, comment.variantNumber);
    }

    @Test
    void transform_repostThoughtsMode_producesNoComments() {
        GeneratedSuggestions result = SuggestionTransformer.transform(
                THREE_OF_EACH, input(3), SuggestionMode.REPOST_THOUGHTS, MODEL, GENERATED_ON);

        assertEquals(3, result.getRepostThoughts().size());
        assertTrue(result.getComments().isEmpty());
    }

    @Test
    void transform_commentsMode_producesNoRepostThoughts() {
        GeneratedSuggestions result = SuggestionTransformer.transform(
                THREE_OF_EACH, input(3), SuggestionMode.COMMENTS, MODEL, GENERATED_ON);

        assertEquals(3, result.getComments().size());
        assertTrue(result.getRepostThoughts().isEmpty());
    }

    @Test
    void transform_markdownFencedJson_isUnwrappedAndParsed() {
        String fenced = "```json\n" + THREE_OF_EACH + "\n```";

        GeneratedSuggestions result =
                SuggestionTransformer.transform(fenced, input(3), SuggestionMode.BOTH, MODEL, GENERATED_ON);

        assertEquals(3, result.getRepostThoughts().size());
    }

    @Test
    void transform_jsonSurroundedByProse_isStillParsed() {
        String noisy = "Sure, here you go:\n" + THREE_OF_EACH + "\nHope that helps!";

        GeneratedSuggestions result =
                SuggestionTransformer.transform(noisy, input(3), SuggestionMode.BOTH, MODEL, GENERATED_ON);

        assertEquals(3, result.getComments().size());
    }

    @Test
    void transform_fewerVariantsThanRequested_mapsWhatCameBack() {
        String shortReply = "{\"repostThoughts\": [\"Only one.\"], \"comments\": [\"Only one comment.\"]}";

        GeneratedSuggestions result =
                SuggestionTransformer.transform(shortReply, input(3), SuggestionMode.BOTH, MODEL, GENERATED_ON);

        assertEquals(1, result.getRepostThoughts().size());
        assertEquals(1, result.getComments().size());
    }

    @Test
    void transform_moreVariantsThanRequested_dropsTheSurplus() {
        GeneratedSuggestions result =
                SuggestionTransformer.transform(THREE_OF_EACH, input(2), SuggestionMode.BOTH, MODEL, GENERATED_ON);

        assertEquals(2, result.getRepostThoughts().size());
        assertEquals(2, result.getComments().size());
    }

    @Test
    void transform_blankAndNonStringEntries_areSkipped() {
        String messy = "{\"repostThoughts\": [\"Good one.\", \"   \", null, 42, \"Second good one.\"],"
                + " \"comments\": [\"A comment.\"]}";

        GeneratedSuggestions result =
                SuggestionTransformer.transform(messy, input(5), SuggestionMode.BOTH, MODEL, GENERATED_ON);

        assertEquals(2, result.getRepostThoughts().size());
        assertEquals("Good one.", result.getRepostThoughts().get(0).thought);
        assertEquals("Second good one.", result.getRepostThoughts().get(1).thought);
    }

    @Test
    void transform_malformedJson_throwsMappingException() {
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> SuggestionTransformer.transform(
                "{\"repostThoughts\": [\"unterminated", input(3), SuggestionMode.BOTH, MODEL, GENERATED_ON));
        assertTrue(e.getMessage().contains("Retry"), e.getMessage());
    }

    @Test
    void transform_noJsonAtAll_throwsMappingException() {
        assertThrows(IllegalStateException.class, () -> SuggestionTransformer.transform(
                "I'm sorry, I can't help with that.", input(3), SuggestionMode.BOTH, MODEL, GENERATED_ON));
    }

    @Test
    void transform_emptyResponse_throwsMappingException() {
        assertThrows(IllegalStateException.class,
                () -> SuggestionTransformer.transform("   ", input(3), SuggestionMode.BOTH, MODEL, GENERATED_ON));
    }

    @Test
    void transform_validJsonWithEmptyArrays_throwsBecauseNothingIsUsable() {
        assertThrows(IllegalStateException.class, () -> SuggestionTransformer.transform(
                "{\"repostThoughts\": [], \"comments\": []}", input(3), SuggestionMode.BOTH, MODEL, GENERATED_ON));
    }

    @Test
    void stripFences_removesLeadingAndTrailingFence() {
        assertEquals("{\"a\":1}", SuggestionTransformer.stripFences("```json\n{\"a\":1}\n```").trim());
        assertEquals("{\"a\":1}", SuggestionTransformer.stripFences("{\"a\":1}").trim());
    }
}
