# Supported Requests

The LinkedIn extension exposes **5 catalog requests** across **2 areas**. Each links to its detailed
page. Every request is callable by the Krista AI agent (`tool = true`).

## Post Engagement
| Request | Type | Description |
|---|---|---|
| [Suggest Repost Thought And Comment](pages/SuggestRepostThoughtAndComment.md) | QUERY_SYSTEM | Both repost thoughts and comments for one post, in a given persona. |
| [Suggest Repost Thought](pages/SuggestRepostThought.md) | QUERY_SYSTEM | Repost commentary only, in a given persona. |
| [Suggest Comment](pages/SuggestComment.md) | QUERY_SYSTEM | Comments only, in a given persona. |

## Setup
| Request | Type | Description |
|---|---|---|
| [Test Connection](pages/TestConnection.md) | QUERY_SYSTEM | Validate the API Key and reachability of the text-generation service. |
| [Health Check](pages/HealthCheck.md) | QUERY_SYSTEM | Check configuration and JVM health without an outbound call. |

## Why everything is QUERY_SYSTEM

These requests transport over HTTP POST, but they change no system of record — nothing is written to
LinkedIn or anywhere else, and no suggestion is published. They are reads that derive new text, so they
are classified as queries.

## Shared inputs

All three Post Engagement requests take the same five inputs: **Post URL**, **Post Text**, **Persona**,
**Variant Count** (optional, default 3) and **Additional Instructions** (optional). They differ only in
what they return. See [Entities](pages/entities.md) for the output shapes.
