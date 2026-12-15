# Suggest Repost Thought

## Overview
Produces repost thoughts only — the short commentary you add above a LinkedIn post when you reshare it,
written in the persona you describe. Use this when your workflow will never need the comment copy, so
it doesn't pay to generate it.

## Request Details
- **Area**: Post Engagement
- **Type**: QUERY_SYSTEM
- **External API**: `POST https://api.anthropic.com/v1/messages` (model `claude-opus-5-5`; both are
  configurable on the Setup tab)
- **Ask Agent (MCP)**: Enabled (callable by the Krista AI agent)

## Input Parameters
| Parameter | Type | Required | Description |
|---|---|---|---|
| Post URL | Text | Yes | The web address of the LinkedIn post. Must be an absolute `http`/`https` URL. Carried onto every suggestion; not fetched. |
| Post Text | Paragraph | Yes | The body of the post. This is what the suggestions are written from. Maximum 20,000 characters. |
| Persona | Paragraph | Yes | Free-text description of the voice to write in. Maximum 4,000 characters. |
| Variant Count | Number | No | How many thoughts to produce. Defaults to **3**; must be between 1 and 5. |
| Additional Instructions | Paragraph | No | Extra guidance applied to every variant. Maximum 2,000 characters. |

## Output Parameters
| Parameter | Type | Description |
|---|---|---|
| Repost Thoughts | [ Entity(Repost Thought) ] | One entry per variant. |
| Count | Number | Number of repost thoughts returned. |

Each item in **Repost Thoughts** carries the suggestion text plus the post URL, the persona, a character
count, the model used and a generation timestamp — see [Entities](pages/entities.md) for the full field
table.

## Example
**Input**:
Post URL=`https://www.linkedin.com/posts/janedoe_activity-7100000000000000000-AbCd`,
Post Text=`We finished migrating our data platform this quarter — six months, zero downtime.`,
Persona=`A pragmatic data-engineering leader who writes plainly and is sceptical of hype.`,
Variant Count=`2`

**Output**: `Count` = 2, with two entries in `Repost Thoughts` (variant numbers 1 and 2), each 1-3
sentences adding the persona's own perspective rather than summarising the post.

## Validation Rules
| Validation | Error Message | Resolution |
|---|---|---|
| Post URL present and absolute | `Post URL is required...` / `Post URL must be an absolute http or https URL.` | Supply the full post address. |
| Post Text present | `Post Text is required. Please provide a value for Post Text.` | Paste the post body into the request. |
| Persona present | `Persona is required. Please provide a value for Persona.` | Describe the voice to write in. |
| Variant Count range | `Variant Count must be between 1 and 5 (received N).` | Use 1-5, or leave it blank for 3. |

Validation runs before the outbound call, so an invalid request never consumes a generation call.

## Business Rules
1. Each thought is asked to take a different angle on the post, not reword another variant.
2. Fewer variants than requested is not an error; `Count` reflects what actually arrived.
3. Suggestions are written from **Post Text** only — the extension never opens **Post URL**.
4. Nothing is published; the output is text for you to review.

## Error Handling
- **Rejected API key** — re-check the Setup tab; see [Authentication](pages/Authentication.md).
- **Model not available** — the key cannot use the configured Model.
- **Rate limited** — transient failures are retried automatically with backoff; retry shortly if every
  attempt is throttled.
- **Unexpected response format** — retry; simplify Additional Instructions if it persists.

## Related Requests
- [Suggest Repost Thought And Comment](pages/SuggestRepostThoughtAndComment.md) — both kinds in one call.
- [Suggest Comment](pages/SuggestComment.md) — comments only.
