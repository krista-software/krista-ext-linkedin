package app.krista.extensions.socialmedia.professionalapps.linkedin.catalog.entities;

import app.krista.extension.impl.anno.Attribute;
import app.krista.extension.impl.anno.Domain;
import app.krista.extension.impl.anno.Entity;
import app.krista.extension.impl.anno.Field;
import app.krista.extension.impl.anno.Searchable;
import app.krista.extension.impl.anno.ToString;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * One suggested repost thought — the short commentary a user would add above a post when resharing it.
 *
 * <p>Deliberately named for the business concept rather than the provider, so another extension in the
 * Professional Apps domain can reuse it rather than duplicating it.
 *
 * <p>{@code supportStore = false}: suggestions are generated on demand and are not a system of record,
 * so there is nothing to store or search.
 */
@Searchable
@Domain(id = "catEntryDomain_5890473e-5719-4bc1-970f-3bf36d4336c2",
        name = "Professional Apps",
        ecosystemId = "catEntryEcosystem_0666db5b-aeff-408c-9b44-f6a2b7bd81a7",
        ecosystemName = "Social Media",
        ecosystemVersion = "62948a81-d402-4973-8b28-5e39c3456db9")
@Entity(name = "Repost Thought",
        id = "localDomainEntity_2c85a470-6f19-4db3-9e24-8a37c01b5fd6",
        primaryKey = "Id",
        supportStore = false,
        description = "A suggested repost commentary written in the requested persona's voice.")
public class RepostThought {

    @Searchable
    @Field.Text(name = "Id", required = false, description = "Unique identifier for this suggestion.")
    public String id;

    @Field(name = "Variant Number", type = "Number", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    public Double variantNumber;

    @ToString
    @Field(name = "Thought", type = "Paragraph", required = false, attributes = {}, options = {})
    public String thought;

    @Searchable
    @Field.Text(name = "Post URL", required = false,
            description = "The LinkedIn post this suggestion was written for.",
            attributes = {@Attribute(name = "visualWidth", value = "L")}, options = {})
    public String postUrl;

    @Field.Text(name = "Persona", required = false,
            description = "The persona description the suggestion was written in.",
            attributes = {@Attribute(name = "visualWidth", value = "L")}, options = {})
    public String persona;

    @Field(name = "Character Count", type = "Number", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    public Double characterCount;

    @Field.Text(name = "Model", required = false,
            description = "The text-generation model that produced this suggestion.",
            attributes = {@Attribute(name = "visualWidth", value = "M")}, options = {})
    public String model;

    @Field.Date(name = "Generated On", required = false, includeTimeOfDay = true,
            allowPast = true, allowToday = true, allowFuture = false,
            description = "When the suggestion was generated.",
            attributes = {@Attribute(name = "visualWidth", value = "S"),
                          @Attribute(name = "dateFormat", value = "'MMM DD, yyyy h:mm:ss a'")}, options = {})
    public Long generatedOn;

    /** Insertion-ordered field map, keyed by the {@code @Field} display names. Entity store only. */
    public Map<String, Object> toFields() {
        Map<String, Object> fieldMap = new LinkedHashMap<>();
        fieldMap.put("Id", id);
        fieldMap.put("Variant Number", variantNumber);
        fieldMap.put("Thought", thought);
        fieldMap.put("Post URL", postUrl);
        fieldMap.put("Persona", persona);
        fieldMap.put("Character Count", characterCount);
        fieldMap.put("Model", model);
        fieldMap.put("Generated On", generatedOn);
        return fieldMap;
    }
}
