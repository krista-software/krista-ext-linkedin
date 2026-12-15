package app.krista.extensions.socialmedia.professionalapps.linkedin.impl;

import app.krista.extensions.socialmedia.professionalapps.linkedin.impl.model.GeneratedSuggestions;
import app.krista.extensions.socialmedia.professionalapps.linkedin.impl.model.SuggestionInput;
import app.krista.extensions.socialmedia.professionalapps.linkedin.impl.model.SuggestionMode;
import app.krista.extensions.socialmedia.professionalapps.linkedin.integration.TextCompleter;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * End-to-end pipeline tests with a stub completer — no network, no Krista runtime.
 */
class SuggestionGeneratorTest {

    private static final String URL = "https://www.linkedin.com/posts/janedoe_activity-7100000000000000000-AbCd";
    private static final String POST = "We shipped our data platform migration this quarter.";
    private static final String PERSONA = "A pragmatic engineering leader who writes plainly.";
    private static final String MODEL = "claude-opus-5-5";
    private static final Clock FIXED = Clock.fixed(Instant.ofEpochMilli(1_765_000_000_000L), ZoneOffset.UTC);

    /** Records the prompts it was given and replays a canned reply. */
    private static final class StubCompleter implements TextCompleter {
        private final String reply;
        private final List<String> systemPrompts = new ArrayList<>();
        private final List<String> userPrompts = new ArrayList<>();

        StubCompleter(String reply) {
            this.reply = reply;
        }

        @Override
        public String complete(String systemPrompt, String userPrompt) {
            systemPrompts.add(systemPrompt);
            userPrompts.add(userPrompt);
            return reply;
        }
    }

    private static String replyWith(int thoughts, int comments) {
        StringBuilder sb = new StringBuilder("{\"repostThoughts\": [");
        for (int i = 1; i <= thoughts; i++) {
            sb.append(i > 1 ? ", " : "").append("\"Thought ").append(i).append(".\"");
        }
        sb.append("], \"comments\": [");
        for (int i = 1; i <= comments; i++) {
            sb.append(i > 1 ? ", " : "").append("\"Comment ").append(i).append(".\"");
        }
        return sb.append("]}").toString();
    }

    @Test
    void suggestBoth_defaultVariantCount_returnsThreeThoughtsAndThreeComments() throws Exception {
        StubCompleter completer = new StubCompleter(replyWith(3, 3));
        SuggestionInput input = SuggestionInput.of(URL, POST, PERSONA, null, null);

        GeneratedSuggestions result =
                new SuggestionGenerator(completer, MODEL, FIXED).generate(input, SuggestionMode.BOTH);

        assertEquals(3, result.getRepostThoughts().size());
        assertEquals(3, result.getComments().size());
        assertEquals(6, result.getTotalCount());
    }

    @Test
    void suggestRepostThought_variantCountTwo_returnsTwoThoughts() throws Exception {
        StubCompleter completer = new StubCompleter(replyWith(2, 0));
        SuggestionInput input = SuggestionInput.of(URL, POST, PERSONA, 2.0d, null);

        GeneratedSuggestions result =
                new SuggestionGenerator(completer, MODEL, FIXED).generate(input, SuggestionMode.REPOST_THOUGHTS);

        assertEquals(2, result.getRepostThoughts().size());
        assertTrue(result.getComments().isEmpty());
    }

    @Test
    void suggestComment_defaultVariantCount_returnsThreeComments() throws Exception {
        StubCompleter completer = new StubCompleter(replyWith(0, 3));
        SuggestionInput input = SuggestionInput.of(URL, POST, PERSONA, null, null);

        GeneratedSuggestions result =
                new SuggestionGenerator(completer, MODEL, FIXED).generate(input, SuggestionMode.COMMENTS);

        assertEquals(3, result.getComments().size());
        assertTrue(result.getRepostThoughts().isEmpty());
    }

    @Test
    void promptBuilder_includesPersonaPostTextAndUrl() throws Exception {
        StubCompleter completer = new StubCompleter(replyWith(3, 3));
        SuggestionInput input = SuggestionInput.of(URL, POST, PERSONA, null, "No emoji.");

        new SuggestionGenerator(completer, MODEL, FIXED).generate(input, SuggestionMode.BOTH);

        String userPrompt = completer.userPrompts.get(0);
        assertTrue(userPrompt.contains(PERSONA), userPrompt);
        assertTrue(userPrompt.contains(POST), userPrompt);
        assertTrue(userPrompt.contains(URL), userPrompt);
        assertTrue(userPrompt.contains("No emoji."), userPrompt);
        assertTrue(completer.systemPrompts.get(0).contains("exactly 3 distinct"));
    }

    @Test
    void generate_stampsEveryEntityWithTheConfiguredModelAndTimestamp() throws Exception {
        StubCompleter completer = new StubCompleter(replyWith(1, 1));
        SuggestionInput input = SuggestionInput.of(URL, POST, PERSONA, 1.0d, null);

        GeneratedSuggestions result =
                new SuggestionGenerator(completer, MODEL, FIXED).generate(input, SuggestionMode.BOTH);

        assertEquals(MODEL, result.getRepostThoughts().get(0).model);
        assertEquals(MODEL, result.getComments().get(0).model);
        assertEquals(1_765_000_000_000L, result.getRepostThoughts().get(0).generatedOn);
    }

    @Test
    void suggestBoth_blankPostText_throwsValidationException() {
        StubCompleter completer = new StubCompleter(replyWith(3, 3));
        SuggestionInput input = SuggestionInput.of(URL, "   ", PERSONA, null, null);

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> new SuggestionGenerator(completer, MODEL, FIXED).generate(input, SuggestionMode.BOTH));
        assertTrue(e.getMessage().contains("Post Text"), e.getMessage());
        assertTrue(completer.userPrompts.isEmpty(), "validation must run before the outbound call");
    }

    @Test
    void suggestBoth_blankPersona_throwsValidationException() {
        StubCompleter completer = new StubCompleter(replyWith(3, 3));
        SuggestionInput input = SuggestionInput.of(URL, POST, "", null, null);

        assertThrows(IllegalArgumentException.class,
                () -> new SuggestionGenerator(completer, MODEL, FIXED).generate(input, SuggestionMode.BOTH));
        assertTrue(completer.userPrompts.isEmpty(), "validation must run before the outbound call");
    }

    @Test
    void suggestBoth_variantCountOutOfRange_throwsValidationException() {
        StubCompleter completer = new StubCompleter(replyWith(3, 3));
        SuggestionInput input = SuggestionInput.of(URL, POST, PERSONA, 9.0d, null);

        assertThrows(IllegalArgumentException.class,
                () -> new SuggestionGenerator(completer, MODEL, FIXED).generate(input, SuggestionMode.BOTH));
        assertTrue(completer.userPrompts.isEmpty(), "validation must run before the outbound call");
    }

    @Test
    void suggestBoth_fewerVariantsReturnedThanRequested_mapsWhatCameBack() throws Exception {
        StubCompleter completer = new StubCompleter(replyWith(1, 2));
        SuggestionInput input = SuggestionInput.of(URL, POST, PERSONA, null, null);

        GeneratedSuggestions result =
                new SuggestionGenerator(completer, MODEL, FIXED).generate(input, SuggestionMode.BOTH);

        assertEquals(1, result.getRepostThoughts().size());
        assertEquals(2, result.getComments().size());
    }

    @Test
    void generate_transportFailure_propagatesIoException() {
        TextCompleter failing = (system, user) -> {
            throw new IOException("connection reset");
        };
        SuggestionInput input = SuggestionInput.of(URL, POST, PERSONA, null, null);

        assertThrows(IOException.class,
                () -> new SuggestionGenerator(failing, MODEL, FIXED).generate(input, SuggestionMode.BOTH));
    }
}
