# Suggest Repost Thought And Comment

## Overview
Produces both kinds of engagement copy for one LinkedIn post in a single call: repost thoughts (the
commentary you add when resharing) and comments (what you leave underneath the post), all written in
the persona you describe. This is the request to use when you want the full set of options in one go —
the two single-purpose requests exist only for workflows that need just one kind.

## Request Details
- **Area**: Post Engagement
- **Type**: QUERY_SYSTEM
- **External API**: `POST https://api.anthropic.com/v1/messages` (model `claude-opus-5-5`; both are
  configurable on the Setup tab)
- **Ask Agent (MCP)**: Enabled (callable by the Krista AI agent)

## Input Parameters
| Parameter | Type | Required | Description |
|---|---|---|---|
| Post URL | Text | Yes | The web address of the LinkedIn post. Must be an absolute `http`/`https` URL. It is carried onto every suggestion for traceability; it is not fetched. |
| Post Text | Paragraph | Yes | The body of the post. This is what the suggestions are written from. Maximum 20,000 characters. |
| Persona | Paragraph | Yes | Free-text description of the voice to write in — role, tone, viewpoint, anything that shapes the writing. Maximum 4,000 characters. |
| Variant Count | Number | No | How many of each kind to produce. Defaults to **3**; must be between 1 and 5. |
| Additional Instructions | Paragraph | No | Extra guidance applied to every variant, e.g. a length limit or a topic to avoid. Maximum 2,000 characters. |

## Output Parameters
| Parameter | Type | Description |
|---|---|---|
| Repost Thoughts | [ Entity(Repost Thought) ] | One entry per repost-thought variant. |
| Comments | [ Entity(Post Comment) ] | One entry per comment variant. |
| Count | Number | Total suggestions returned, across both lists. With the default Variant Count this is 6. |

Each item in **Repost Thoughts** and **Comments** carries the suggestion text plus the post URL, the
persona, a character count, the model used and a generation timestamp — see
[Entities](pages/entities.md) for the full field tables.

## Example
**Input**:
Post URL=`https://www.linkedin.com/posts/janedoe_activity-7100000000000000000-AbCd`,
Post Text=`We finished migrating our data platform this quarter — six months, zero downtime.`,
Persona=`A pragmatic data-engineering leader who writes plainly and is sceptical of hype.`

**Output**: `Count` = 6, with three entries in `Repost Thoughts` (variant numbers 1-3, each taking a
different angle — one on the zero-downtime claim, one on what six months of planning actually buys, one
on the team behind it) and three entries in `Comments` (variant numbers 1-3, each responding directly to
the post and inviting a reply).

## Validation Rules
| Validation | Error Message | Resolution |
|---|---|---|
| Post URL present | `Post URL is required. Please provide a value for Post URL.` | Supply the post's web address. |
| Post URL absolute | `Post URL must be an absolute http or https URL.` | Use the full address, not a path fragment. |
| Post Text present | `Post Text is required. Please provide a value for Post Text.` | Paste the post body into the request. |
| Post Text length | `Post Text is too long (N characters).` | Trim the body to 20,000 characters or fewer. |
| Persona present | `Persona is required. Please provide a value for Persona.` | Describe the voice to write in. |
| Variant Count range | `Variant Count must be between 1 and 5 (received N).` | Use 1-5, or leave it blank for 3. |

All validation runs **before** the outbound call, so an invalid request never consumes a generation
call.

## Business Rules
1. Each variant is asked to take a genuinely different angle, not a reworded copy of another.
2. If the service returns fewer variants than requested, whatever came back is returned — a short
   answer is not treated as a failure. `Count` reflects what actually arrived.
3. If it returns more than requested, the surplus is dropped so you get exactly what you asked for.
4. The suggestions are generated from **Post Text** only. The extension does not open **Post URL**, so
   a post whose meaning lives in an image or an attached article will produce weaker copy unless you
   describe it in Post Text or Additional Instructions.
5. Nothing is published. The output is text for you to review.

## Error Handling
- **Rejected API key** — the key on the Setup tab was refused. Re-check it; see
  [Authentication](pages/Authentication.md).
- **Model not available** — the key does not have access to the configured **Model**. Change the Model
  field or use a key that does.
- **Rate limited** — the account is being throttled. The extension retries transient failures
  automatically with backoff; if every attempt is throttled, retry in a few moments.
- **Unexpected response format** — the service did not return the expected JSON. Retry; if it persists,
  simplify Additional Instructions, which is the input most likely to derail the response format.

## Related Requests
- [Suggest Repost Thought](pages/SuggestRepostThought.md) — repost copy only.
- [Suggest Comment](pages/SuggestComment.md) — comments only.
