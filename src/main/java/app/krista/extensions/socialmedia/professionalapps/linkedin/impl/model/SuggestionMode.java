package app.krista.extensions.socialmedia.professionalapps.linkedin.impl.model;

/** Which kinds of engagement copy a request wants generated. */
public enum SuggestionMode {

    /** Both repost thoughts and comments (Suggest Repost Thought And Comment). */
    BOTH(true, true),
    /** Repost thoughts only (Suggest Repost Thought). */
    REPOST_THOUGHTS(true, false),
    /** Comments only (Suggest Comment). */
    COMMENTS(false, true);

    private final boolean repostThoughts;
    private final boolean comments;

    SuggestionMode(boolean repostThoughts, boolean comments) {
        this.repostThoughts = repostThoughts;
        this.comments = comments;
    }

    public boolean includesRepostThoughts() {
        return repostThoughts;
    }

    public boolean includesComments() {
        return comments;
    }
}
