# Entities

Data structures returned by the requests. Request output tables link here instead of repeating the
full field list.

Both entities are generated on demand rather than read from a system of record, so neither is stored or
searchable — each result exists only in the response of the request that produced it. They are named
for the business concept, not the provider, so another extension in the Professional Apps domain can
reuse them.

## Repost Thought

One suggested repost commentary — the short note a user adds above a post when resharing it. Primary
key is **Id**, a value generated per suggestion. Returned by
[Suggest Repost Thought And Comment](pages/SuggestRepostThoughtAndComment.md) and
[Suggest Repost Thought](pages/SuggestRepostThought.md).

| Field | Type | Description |
|---|---|---|
| Id | Text | Primary key. Unique identifier for this suggestion. |
| Variant Number | Number | Position in the returned set, starting at 1. |
| Thought | Paragraph | The suggested repost commentary. This is the field you publish. |
| Post URL | Text | The LinkedIn post this suggestion was written for, echoed from the request. |
| Persona | Text | The persona description the suggestion was written in, echoed from the request. |
| Character Count | Number | Length of **Thought** in characters, computed locally — lets a workflow filter variants by length without a second call. |
| Model | Text | The text-generation model that produced this suggestion. |
| Generated On | Date | When the suggestion was generated. |

## Post Comment

One suggested comment — the reply a user leaves underneath a post. Primary key is **Id**, a value
generated per suggestion. Returned by
[Suggest Repost Thought And Comment](pages/SuggestRepostThoughtAndComment.md) and
[Suggest Comment](pages/SuggestComment.md).

| Field | Type | Description |
|---|---|---|
| Id | Text | Primary key. Unique identifier for this suggestion. |
| Variant Number | Number | Position in the returned set, starting at 1. |
| Comment | Paragraph | The suggested comment. This is the field you publish. |
| Post URL | Text | The LinkedIn post this suggestion was written for, echoed from the request. |
| Persona | Text | The persona description the suggestion was written in, echoed from the request. |
| Character Count | Number | Length of **Comment** in characters, computed locally. |
| Model | Text | The text-generation model that produced this suggestion. |
| Generated On | Date | When the suggestion was generated. |
