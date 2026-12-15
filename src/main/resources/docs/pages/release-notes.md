# Release Notes

- **Developer Name** : Krista Extension Builder
- **Krista Service APIs Java** : 1.0.127
- **Global Catalog Version** : Not Available

## v1.0.0 (December 2026)

First release — persona-driven LinkedIn engagement suggestions.

### New Features
* **Suggest Repost Thought And Comment** returns three repost-thought variants and three comment
  variants for a LinkedIn post in a single call, each written in a free-text persona you supply. The
  variant count is adjustable from 1 to 5.
* **Suggest Repost Thought** and **Suggest Comment** generate just one kind of copy, for workflows that
  never need the other.
* Both outputs are typed entities (**Repost Thought**, **Post Comment**) carrying the suggestion text
  plus the post URL, the persona, a locally computed character count, the model used and a generation
  timestamp — so a workflow can filter or branch on them without re-parsing text.
* **Test Connection** issues a real one-token probe against the configured endpoint, so a pass proves
  the API Key, the Model id and the Anthropic Version header are all accepted — not just that the
  appliance has network access.
* **Health Check** reports configuration state and JVM heap with no outbound call, for cheap polling.
* All five requests are exposed to the Krista AI agent (`tool = true`).

### Resolved Bugs
* Not Available — first release.

### Dependency Updates
* Not Available — first release.

### Known Issues
* Suggestions are written from the **Post Text** input only. A post whose meaning lives in an image, a
  video or a linked article will produce weaker copy unless that context is described in Post Text or
  Additional Instructions.
* The `anthropic-version` header value ships as `2023-06-01`. It is a Setup-tab field rather than a
  compiled-in constant so it can be corrected without a rebuild.

### Limitations and Caveats
* **Suggestion-only.** The extension never posts, reshares or comments on LinkedIn. It returns text for
  a person to review and publish.
* **No LinkedIn credentials and no LinkedIn API call.** The calling workflow supplies the post text
  alongside the URL; the extension does not fetch the post.
* Requires an API key for the configured text-generation service, with access to the configured model.
  See [Authentication](pages/Authentication.md).
* Generated copy is not deterministic — the same inputs will produce different wording on each call.
