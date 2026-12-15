package app.krista.extensions.socialmedia.professionalapps.linkedin.impl.prompt;

import app.krista.extensions.socialmedia.professionalapps.linkedin.impl.model.SuggestionInput;
import app.krista.extensions.socialmedia.professionalapps.linkedin.impl.model.SuggestionMode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SuggestionPromptBuilderTest {

    private static final String URL = "https://www.linkedin.com/posts/janedoe_activity-7100000000000000000-AbCd";
    private static final String POST = "We shipped our data platform migration this quarter.";
    private static final String PERSONA = "A pragmatic engineering leader who writes plainly.";

    @Test
    void systemPrompt_bothMode_asksForBothKeysAndTheRequestedCount() {
        String prompt = SuggestionPromptBuilder.buildSystemPrompt(SuggestionMode.BOTH, 3);

        assertTrue(prompt.contains(SuggestionPromptBuilder.KEY_REPOST_THOUGHTS), prompt);
        assertTrue(prompt.contains(SuggestionPromptBuilder.KEY_COMMENTS), prompt);
        assertTrue(prompt.contains("exactly 3 distinct"), prompt);
    }

    @Test
    void systemPrompt_repostThoughtsMode_omitsTheCommentsKey() {
        String prompt = SuggestionPromptBuilder.buildSystemPrompt(SuggestionMode.REPOST_THOUGHTS, 2);

        assertTrue(prompt.contains(SuggestionPromptBuilder.KEY_REPOST_THOUGHTS), prompt);
        assertFalse(prompt.contains("\"" + SuggestionPromptBuilder.KEY_COMMENTS + "\""), prompt);
    }

    @Test
    void systemPrompt_commentsMode_omitsTheRepostThoughtsKey() {
        String prompt = SuggestionPromptBuilder.buildSystemPrompt(SuggestionMode.COMMENTS, 4);

        assertTrue(prompt.contains(SuggestionPromptBuilder.KEY_COMMENTS), prompt);
        assertFalse(prompt.contains("\"" + SuggestionPromptBuilder.KEY_REPOST_THOUGHTS + "\""), prompt);
    }

    @Test
    void systemPrompt_forbidsMarkdownFencesAndCommentary() {
        String prompt = SuggestionPromptBuilder.buildSystemPrompt(SuggestionMode.BOTH, 3);
        assertTrue(prompt.contains("no markdown fences"), prompt);
    }

    @Test
    void userPrompt_includesPersonaPostTextAndUrl() {
        SuggestionInput input = new SuggestionInput(URL, POST, PERSONA, 3, null);

        String prompt = SuggestionPromptBuilder.buildUserPrompt(input);

        assertTrue(prompt.contains(PERSONA), prompt);
        assertTrue(prompt.contains(POST), prompt);
        assertTrue(prompt.contains(URL), prompt);
    }

    @Test
    void userPrompt_omitsTheInstructionsSectionWhenBlank() {
        SuggestionInput input = new SuggestionInput(URL, POST, PERSONA, 3, "   ");

        String prompt = SuggestionPromptBuilder.buildUserPrompt(input);

        assertFalse(prompt.contains("ADDITIONAL INSTRUCTIONS"), prompt);
    }

    @Test
    void userPrompt_includesTheInstructionsSectionWhenSupplied() {
        SuggestionInput input = new SuggestionInput(URL, POST, PERSONA, 3, "Keep it under 300 characters.");

        String prompt = SuggestionPromptBuilder.buildUserPrompt(input);

        assertTrue(prompt.contains("ADDITIONAL INSTRUCTIONS"), prompt);
        assertTrue(prompt.contains("Keep it under 300 characters."), prompt);
    }
}
