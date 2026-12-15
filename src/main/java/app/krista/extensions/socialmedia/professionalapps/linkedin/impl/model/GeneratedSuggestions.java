package app.krista.extensions.socialmedia.professionalapps.linkedin.impl.model;

import app.krista.extensions.socialmedia.professionalapps.linkedin.catalog.entities.PostComment;
import app.krista.extensions.socialmedia.professionalapps.linkedin.catalog.entities.RepostThought;

import java.util.Collections;
import java.util.List;

/** The generated entities for one request. Never null lists. */
public final class GeneratedSuggestions {

    private final List<RepostThought> repostThoughts;
    private final List<PostComment> comments;

    public GeneratedSuggestions(List<RepostThought> repostThoughts, List<PostComment> comments) {
        this.repostThoughts = repostThoughts == null ? List.of() : Collections.unmodifiableList(repostThoughts);
        this.comments = comments == null ? List.of() : Collections.unmodifiableList(comments);
    }

    public List<RepostThought> getRepostThoughts() {
        return repostThoughts;
    }

    public List<PostComment> getComments() {
        return comments;
    }

    /** Total number of suggestions produced, across both kinds. */
    public int getTotalCount() {
        return repostThoughts.size() + comments.size();
    }
}
