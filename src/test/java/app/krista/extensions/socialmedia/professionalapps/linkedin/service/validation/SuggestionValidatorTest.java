package app.krista.extensions.socialmedia.professionalapps.linkedin.service.validation;

import app.krista.extensions.socialmedia.professionalapps.linkedin.impl.model.SuggestionInput;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SuggestionValidatorTest {

    private static final String URL = "https://www.linkedin.com/posts/janedoe_activity-7100000000000000000-AbCd";
    private static final String POST = "We shipped our data platform migration this quarter.";
    private static final String PERSONA = "A pragmatic engineering leader who writes plainly.";

    private static SuggestionInput input(String url, String post, String persona, int count, String extra) {
        return new SuggestionInput(url, post, persona, count, extra);
    }

    @Test
    void validate_completeInput_passes() {
        assertDoesNotThrow(() -> SuggestionValidator.validate(input(URL, POST, PERSONA, 3, null)));
    }

    @Test
    void validate_blankPostUrl_throwsWithFieldName() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> SuggestionValidator.validate(input("   ", POST, PERSONA, 3, null)));
        assertTrue(e.getMessage().contains("Post URL"), e.getMessage());
    }

    @Test
    void validate_relativePostUrl_throwsWithExample() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> SuggestionValidator.validate(input("/posts/janedoe", POST, PERSONA, 3, null)));
        assertTrue(e.getMessage().contains("absolute http or https"), e.getMessage());
        assertTrue(e.getMessage().contains("Example:"), e.getMessage());
    }

    @Test
    void validate_nonHttpScheme_throws() {
        assertThrows(IllegalArgumentException.class,
                () -> SuggestionValidator.validate(input("ftp://example.com/post", POST, PERSONA, 3, null)));
    }

    @Test
    void validate_blankPostText_throwsWithFieldName() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> SuggestionValidator.validate(input(URL, "  ", PERSONA, 3, null)));
        assertTrue(e.getMessage().contains("Post Text"), e.getMessage());
    }

    @Test
    void validate_oversizedPostText_throws() {
        String huge = "x".repeat(SuggestionValidator.MAX_POST_TEXT_CHARS + 1);
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> SuggestionValidator.validate(input(URL, huge, PERSONA, 3, null)));
        assertTrue(e.getMessage().contains("too long"), e.getMessage());
    }

    @Test
    void validate_blankPersona_throwsWithFieldName() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> SuggestionValidator.validate(input(URL, POST, null, 3, null)));
        assertTrue(e.getMessage().contains("Persona"), e.getMessage());
    }

    @Test
    void validate_variantCountZero_throwsWithRange() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> SuggestionValidator.validate(input(URL, POST, PERSONA, 0, null)));
        assertTrue(e.getMessage().contains("between 1 and 5"), e.getMessage());
    }

    @Test
    void validate_variantCountAboveMaximum_throws() {
        assertThrows(IllegalArgumentException.class,
                () -> SuggestionValidator.validate(input(URL, POST, PERSONA, 6, null)));
    }

    @Test
    void validate_variantCountAtBothBounds_passes() {
        assertDoesNotThrow(() -> SuggestionValidator.validate(input(URL, POST, PERSONA, 1, null)));
        assertDoesNotThrow(() -> SuggestionValidator.validate(input(URL, POST, PERSONA, 5, null)));
    }

    @Test
    void validate_oversizedAdditionalInstructions_throws() {
        String huge = "y".repeat(SuggestionValidator.MAX_INSTRUCTIONS_CHARS + 1);
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> SuggestionValidator.validate(input(URL, POST, PERSONA, 3, huge)));
        assertTrue(e.getMessage().contains("Additional Instructions"), e.getMessage());
    }

    @Test
    void of_blankVariantCount_appliesTheDefaultOfThree() {
        SuggestionInput built = SuggestionInput.of(URL, POST, PERSONA, null, null);
        assertDoesNotThrow(() -> SuggestionValidator.validate(built));
        assertTrue(built.getVariantCount() == SuggestionInput.DEFAULT_VARIANT_COUNT);
    }
}
