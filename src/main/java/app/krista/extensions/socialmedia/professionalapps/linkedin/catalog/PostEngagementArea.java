package app.krista.extensions.socialmedia.professionalapps.linkedin.catalog;

import app.krista.extension.executor.ExtensionResponse;
import app.krista.extension.executor.ExtensionResponse.Error.ExceptionType;
import app.krista.extension.executor.Invoker;
import app.krista.extension.impl.anno.Attribute;
import app.krista.extension.impl.anno.CatalogRequest;
import app.krista.extension.impl.anno.Domain;
import app.krista.extension.impl.anno.Field;
import app.krista.extensions.socialmedia.professionalapps.linkedin.catalog.extresp.ExtensionResponseFactory;
import app.krista.extensions.socialmedia.professionalapps.linkedin.catalog.extresp.TelemetryHelper;
import app.krista.extensions.socialmedia.professionalapps.linkedin.impl.model.GeneratedSuggestions;
import app.krista.extensions.socialmedia.professionalapps.linkedin.impl.model.SuggestionInput;
import app.krista.extensions.socialmedia.professionalapps.linkedin.impl.model.SuggestionMode;
import app.krista.extensions.socialmedia.professionalapps.linkedin.service.SuggestionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.inject.Inject;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Post Engagement area — suggest engagement copy for a LinkedIn post, written in a given persona.
 *
 * <p>The post is NOT fetched from LinkedIn: the calling workflow supplies both the post URL and the
 * post text, so this extension holds no LinkedIn credentials and makes no call to LinkedIn.
 *
 * <p>All three requests are {@code QUERY_SYSTEM}. They transport over HTTP POST, but they change no
 * system of record — nothing is written to LinkedIn or anywhere else — so they are reads.
 *
 * <p>Each method is a thin delegator; the try/catch → classification → telemetry boilerplate lives in
 * {@link #audited}, and the real pipeline lives in the framework-free {@code SuggestionGenerator}.
 */
@Domain(id = "catEntryDomain_5890473e-5719-4bc1-970f-3bf36d4336c2",
        name = "Professional Apps",
        ecosystemId = "catEntryEcosystem_0666db5b-aeff-408c-9b44-f6a2b7bd81a7",
        ecosystemName = "Social Media",
        ecosystemVersion = "62948a81-d402-4973-8b28-5e39c3456db9")
public class PostEngagementArea {

    private static final Logger LOG = LoggerFactory.getLogger(PostEngagementArea.class);
    private static final String TELEMETRY_PREFIX = "linkedin";

    static final String OUT_REPOST_THOUGHTS = "Repost Thoughts";
    static final String OUT_COMMENTS = "Comments";
    static final String OUT_COUNT = "Count";

    private final SuggestionService service;
    private final TelemetryHelper telemetry;
    private final String invokerId;

    @Inject
    public PostEngagementArea(SuggestionService service, TelemetryHelper telemetry, Invoker invoker) {
        this.service = service;
        this.telemetry = telemetry;
        this.invokerId = invoker.getInvokerId();
    }

    // ---------------------------------------------------------------------------------------------
    // The primary use case: both outputs in one call.
    // ---------------------------------------------------------------------------------------------
    @CatalogRequest(
            id = "localDomainRequest_a71c35d9-4e82-4f16-b0a7-5c93e86d21f4",
            name = "Suggest Repost Thought And Comment",
            description = "Suggest repost thoughts and comments for a LinkedIn post, written in a given persona",
            area = "Post Engagement",
            type = CatalogRequest.Type.QUERY_SYSTEM,
            tool = true)
    @Field.Desc(name = OUT_REPOST_THOUGHTS, type = "[ Entity(Repost Thought) ]", required = false)
    @Field.Desc(name = OUT_COMMENTS, type = "[ Entity(Post Comment) ]", required = false)
    @Field(name = OUT_COUNT, type = "Number", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    public ExtensionResponse suggestRepostThoughtAndComment(
            @Field.Text(name = "Post URL", required = true,
                    description = "The web address of the LinkedIn post.",
                    attributes = {@Attribute(name = "visualWidth", value = "L")}, options = {}) String postUrl,
            @Field(name = "Post Text", type = "Paragraph", required = true,
                    attributes = {}, options = {}) String postText,
            @Field(name = "Persona", type = "Paragraph", required = true,
                    attributes = {}, options = {}) String persona,
            @Field(name = "Variant Count", type = "Number", required = false,
                    attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {}) Double variantCount,
            @Field(name = "Additional Instructions", type = "Paragraph", required = false,
                    attributes = {}, options = {}) String additionalInstructions) {

        return audited("SuggestRepostThoughtAndComment", () -> {
            SuggestionInput input =
                    SuggestionInput.of(postUrl, postText, persona, variantCount, additionalInstructions);
            GeneratedSuggestions suggestions = service.generate(input, SuggestionMode.BOTH);

            Map<String, Object> out = new LinkedHashMap<>();
            out.put(OUT_REPOST_THOUGHTS, suggestions.getRepostThoughts());
            out.put(OUT_COMMENTS, suggestions.getComments());
            out.put(OUT_COUNT, (double) suggestions.getTotalCount());
            return ExtensionResponseFactory.ok(out);
        });
    }

    // ---------------------------------------------------------------------------------------------
    // Repost thoughts only — for a workflow that does not need comments.
    // ---------------------------------------------------------------------------------------------
    @CatalogRequest(
            id = "localDomainRequest_d4e07b61-9a25-4c38-8f71-6b02ad9c35e7",
            name = "Suggest Repost Thought",
            description = "Suggest repost commentary for a LinkedIn post, written in a given persona",
            area = "Post Engagement",
            type = CatalogRequest.Type.QUERY_SYSTEM,
            tool = true)
    @Field.Desc(name = OUT_REPOST_THOUGHTS, type = "[ Entity(Repost Thought) ]", required = false)
    @Field(name = OUT_COUNT, type = "Number", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    public ExtensionResponse suggestRepostThought(
            @Field.Text(name = "Post URL", required = true,
                    description = "The web address of the LinkedIn post.",
                    attributes = {@Attribute(name = "visualWidth", value = "L")}, options = {}) String postUrl,
            @Field(name = "Post Text", type = "Paragraph", required = true,
                    attributes = {}, options = {}) String postText,
            @Field(name = "Persona", type = "Paragraph", required = true,
                    attributes = {}, options = {}) String persona,
            @Field(name = "Variant Count", type = "Number", required = false,
                    attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {}) Double variantCount,
            @Field(name = "Additional Instructions", type = "Paragraph", required = false,
                    attributes = {}, options = {}) String additionalInstructions) {

        return audited("SuggestRepostThought", () -> {
            SuggestionInput input =
                    SuggestionInput.of(postUrl, postText, persona, variantCount, additionalInstructions);
            GeneratedSuggestions suggestions = service.generate(input, SuggestionMode.REPOST_THOUGHTS);

            Map<String, Object> out = new LinkedHashMap<>();
            out.put(OUT_REPOST_THOUGHTS, suggestions.getRepostThoughts());
            out.put(OUT_COUNT, (double) suggestions.getRepostThoughts().size());
            return ExtensionResponseFactory.ok(out);
        });
    }

    // ---------------------------------------------------------------------------------------------
    // Comments only — for a workflow that does not need repost copy.
    // ---------------------------------------------------------------------------------------------
    @CatalogRequest(
            id = "localDomainRequest_18f6c2b0-3d74-49ae-a5c6-7e81b4f90d23",
            name = "Suggest Comment",
            description = "Suggest comments to leave on a LinkedIn post, written in a given persona",
            area = "Post Engagement",
            type = CatalogRequest.Type.QUERY_SYSTEM,
            tool = true)
    @Field.Desc(name = OUT_COMMENTS, type = "[ Entity(Post Comment) ]", required = false)
    @Field(name = OUT_COUNT, type = "Number", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    public ExtensionResponse suggestComment(
            @Field.Text(name = "Post URL", required = true,
                    description = "The web address of the LinkedIn post.",
                    attributes = {@Attribute(name = "visualWidth", value = "L")}, options = {}) String postUrl,
            @Field(name = "Post Text", type = "Paragraph", required = true,
                    attributes = {}, options = {}) String postText,
            @Field(name = "Persona", type = "Paragraph", required = true,
                    attributes = {}, options = {}) String persona,
            @Field(name = "Variant Count", type = "Number", required = false,
                    attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {}) Double variantCount,
            @Field(name = "Additional Instructions", type = "Paragraph", required = false,
                    attributes = {}, options = {}) String additionalInstructions) {

        return audited("SuggestComment", () -> {
            SuggestionInput input =
                    SuggestionInput.of(postUrl, postText, persona, variantCount, additionalInstructions);
            GeneratedSuggestions suggestions = service.generate(input, SuggestionMode.COMMENTS);

            Map<String, Object> out = new LinkedHashMap<>();
            out.put(OUT_COMMENTS, suggestions.getComments());
            out.put(OUT_COUNT, (double) suggestions.getComments().size());
            return ExtensionResponseFactory.ok(out);
        });
    }

    // ---------------------------------------------------------------------------------------------
    // The uniform audited wrapper: timing, telemetry, and try/catch -> AUTH / INPUT / SYSTEM.
    // ---------------------------------------------------------------------------------------------
    @FunctionalInterface
    interface CheckedSupplier<T> {
        T get() throws Exception;
    }

    private ExtensionResponse audited(String name, CheckedSupplier<ExtensionResponse> action) {
        String operation = TELEMETRY_PREFIX + "." + name;
        long startTime = telemetry.start(operation);
        LOG.info("Catalog '{}' started for invoker {}", name, invokerId);
        try {
            ExtensionResponse response = action.get();
            LOG.info("Catalog '{}' ok in {}ms for invoker {}",
                    name, System.currentTimeMillis() - startTime, invokerId);
            telemetry.recordSuccess(operation, startTime, Map.of());
            return response;
        } catch (SecurityException e) {
            LOG.error("Catalog '{}' AUTH failure for invoker {}: {}", name, invokerId, e.getMessage());
            telemetry.recordError(operation, startTime, e, Map.of());
            return ExtensionResponseFactory.failure(e.getMessage(), ExceptionType.AUTHENTICATION_ERROR);
        } catch (IllegalArgumentException e) {
            LOG.warn("Catalog '{}' INPUT failure for invoker {}: {}", name, invokerId, e.getMessage());
            telemetry.recordError(operation, startTime, e, Map.of());
            return ExtensionResponseFactory.failure(e.getMessage(), ExceptionType.INPUT_ERROR);
        } catch (Exception e) {
            LOG.error("Catalog '{}' SYSTEM failure for invoker {}", name, invokerId, e);
            telemetry.recordError(operation, startTime, e, Map.of());
            String message = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            return ExtensionResponseFactory.failure(message, ExceptionType.SYSTEM_ERROR);
        }
    }
}
