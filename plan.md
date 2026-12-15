# Implementation plan — LinkedIn extension

## Summary

| | |
|---|---|
| **Extension title** | `LinkedIn` |
| **Module / jar name** | `linkedin` |
| **Version** | `1.0.0` |
| **Ecosystem** | `Social Media` |
| **Domain** | `Professional Apps` |
| **Java package** | `app.krista.extensions.socialmedia.professionalapps.linkedin` |
| **Gradle group** | `app.krista.extensions.SocialMedia.ProfessionalApps` |
| **Framework** | Krista Framework 4 — `implementationModel = Krista_4_O` + `@Containerize(baseImageVersion = "3.6.2-sp3")`, Java 21, `krista-apis` / `extension-impl-anno-processors` pinned to `1.0.127` |
| **Auth pattern** | **A** — one secured API-key field on the Setup tab |

**What it does.** A Krista workflow hands the extension a LinkedIn post URL, the text of that post, and
a free-text persona description. The extension asks a text-generation model to write engagement copy in
that persona's voice and returns **three repost-thought variants and three comment variants** so the
user can pick. It is suggestion-only — nothing is posted, reshared, or commented on LinkedIn.

## Decisions carried from your answers

| Your answer | How it lands in the build |
|---|---|
| Post source: *"No fetching - the workflow passes the post text in as an extra input alongside the URL"* | **No LinkedIn API call anywhere.** `Post Text` is a required request input next to `Post URL`. The "Get LinkedIn Post Content" use case from the analysis phase is **dropped**. |
| Generation: *inside the extension* | The extension owns the HTTP call to the model API. |
| Endpoint + model: *"Anthropic Messages API - https://api.anthropic.com/v1/messages, model claude-opus-5-5"* | Carried **verbatim**. `https://api.anthropic.com` is the Setup-tab Base URL default, `/v1/messages` is the request path, and `claude-opus-5-5` is the Model field's default value. The literal `claude-opus-5-5` also appears in the tests. |
| Persona: *one free-text field* | A single `Persona` input (`Paragraph`). No structured role/industry/tone fields. |
| Output: *"Three variants of each, so the user can pick"* | Each request returns a **list** of entities, default 3, with a `Variant Count` input (1–5) to change it. |
| Auth conflict resolution: *"Add ONE secured API-key field on the extension's Setup tab (Krista auth pattern A)"* | Pattern A, as described below. This supersedes the wizard's earlier `none`, at your explicit direction. |

## Authentication — Pattern A

The wizard's original `authentication` answer was `none`; you then confirmed Pattern A specifically so
the extension can authenticate to the Messages API. There are **no LinkedIn credentials in this build at
all** — the `none` answer remains true of the LinkedIn side, since the post text arrives as an input.

Setup-tab connection fields on the `@Extension` class:

| Field | Secured | Required | Default | Purpose |
|---|---|---|---|---|
| `API Key` | **yes** | yes | — | Sent as the `x-api-key` request header. Never logged, never echoed in a response or error message. |
| `Base URL` | no | no | `https://api.anthropic.com` | Lets an operator point at a gateway/proxy without a rebuild. |
| `Model` | no | no | `claude-opus-5-5` | Your model id, overridable per deployment. |
| `Anthropic Version` | no | no | `2023-06-01` | **Assumption — please correct if wrong.** The Messages API requires an `anthropic-version` header; `./resources` is empty so there is no supplied doc in this workspace confirming the value. It is a field rather than a constant precisely so you can change it without a rebuild. |

No username, client id, or client secret field is declared — Pattern A's rule is exactly one secured
credential plus the base URL. `Model` and `Anthropic Version` are non-credential configuration, not a
second identity.

`VALIDATE_ATTRIBUTES` rejects a save with a blank API Key. `TEST_CONNECTION` issues a minimal probe
request to the Messages API and reports success/failure without ever surfacing the key.

## Area: Setup

| Request | Inputs | Output | External endpoint | Reuse |
|---|---|---|---|---|
| Test Connection | — | `Success` (Boolean), `Message` (Text) | `POST https://api.anthropic.com/v1/messages` — minimal probe | New |
| Health Check | — | `Is Healthy` (Boolean), `Heap Used MB` (Number), `Details` (Text) | none — local check | New |

## Area: Post Engagement

All three are `QUERY_SYSTEM`. They transport over HTTP POST, but they change no system of record —
nothing is written to LinkedIn or anywhere else — so classifying them as reads is the honest mapping.
All three are exposed to AI agents (`tool = true`).

| Request | Inputs | Output entity | External endpoint | Reuse |
|---|---|---|---|---|
| **Suggest Repost Thought And Comment** *(the primary use case — both outputs in one call)* | `Post URL` (Text, req), `Post Text` (Paragraph, req), `Persona` (Paragraph, req), `Variant Count` (Number, opt, default 3), `Additional Instructions` (Paragraph, opt) | `Repost Thoughts` → `[ Entity(Repost Thought) ]`, `Comments` → `[ Entity(Post Comment) ]`, `Count` (Number) | `POST https://api.anthropic.com/v1/messages` (model `claude-opus-5-5`) | New |
| Suggest Repost Thought | same five inputs | `Repost Thoughts` → `[ Entity(Repost Thought) ]`, `Count` (Number) | same | New |
| Suggest Comment | same five inputs | `Comments` → `[ Entity(Post Comment) ]`, `Count` (Number) | same | New |

The two single-purpose requests exist so a workflow that only needs one kind of copy doesn't pay for
generating the other. All three share one prompt builder, one HTTP client, and one transformer layer.

### Entities

Both are typed `@Entity` classes with a transformer mapping the model's JSON response onto them — no
raw `FreeForm` passthrough anywhere in this build.

**`Repost Thought`** — `Id` (Text, primary key), `Variant Number` (Number), `Thought` (Paragraph),
`Post URL` (Text), `Persona` (Text), `Character Count` (Number), `Model` (Text), `Generated On` (Date).

**`Post Comment`** — `Id` (Text, primary key), `Variant Number` (Number), `Comment` (Paragraph),
`Post URL` (Text), `Persona` (Text), `Character Count` (Number), `Model` (Text), `Generated On` (Date).

`supportStore = false` on both — these are freshly generated suggestions, not records to be stored and
searched. `Character Count` is computed locally by the transformer, so a workflow can filter variants by
length without a second call.

## Capabilities

| Capability | Enabled | Why |
|---|---|---|
| Entity search | No | Suggestions are generated on demand; there is no system of record to query. |
| Webhooks / `WAIT_FOR_EVENT` | No | Nothing pushes events to this extension. |
| MCP (`tool = true`) | **Yes** | The three Post Engagement requests are exactly what an AI agent should be able to call. Say the word if you'd rather they weren't agent-callable. |
| Solutions tab | No | Not requested. |
| File handling | No | Text in, text out. |

## Business logic to be written (no stub bodies)

- HTTP client with retry/backoff on `429` and `5xx`, and a request timeout.
- Prompt builder assembling persona + post text + post URL + any additional instructions, asking for
  exactly *N* variants of each in a strict JSON envelope.
- Transformer mapping the model's JSON into the two entity types, tolerant of the model returning fewer
  variants than requested.
- Input validation: `Post URL` must be a syntactically valid URL, `Post Text` and `Persona` non-blank,
  `Variant Count` within 1–5.
- Centralised error mapping (`401` → auth failure, `429` → retryable, `4xx` → validation, `5xx` →
  system) feeding the audited try/catch → `ExtensionResponse` pattern.
- Secret handling: the API key is read from the secured attribute at call time and is never logged.

## Tests

Pure-Java unit tests per `krista-extension-testing` — prompt-builder assembly, transformer mapping
(including malformed JSON and short-count responses), all four validation rules, error-code mapping, and
an assertion that the API key never appears in any log line, message, or error output. The per-request
test list is in `implementation-plan.json`.

## Domain reuse

`domain-catalog.json` returned **`found: false`** for `Social Media` / `Professional Apps` — the
ecosystem/domain is brand new and has never been through a global-catalog publish, so **there was
nothing to reuse and nothing to confirm with you**. Every request and entity above is marked `new`.

Looking the other way: entity names were deliberately kept vendor-neutral — `Repost Thought` and
`Post Comment`, not `LinkedIn Repost Thought` — so the next extension in this domain (an X/Threads/
Mastodon integration, say) can reuse them rather than duplicating the concept.

## ⚠ Placeholder IDs — must be replaced before deploy

Because this ecosystem/domain is new and unregistered, the build will mint **stable placeholder UUIDs**.
They compile and the jar builds, but the extension **will not bind to the real Krista catalog** until
these are swapped for the registered values:

| Placeholder | Where it appears |
|---|---|
| `@Domain(id = "catEntryDomain_<placeholder-uuid>")` | every Area class and every `@Entity` class |
| `@Domain(ecosystemId = "catEntryEcosystem_<placeholder-uuid>")` | every Area class and every `@Entity` class |
| `@Domain(ecosystemVersion = "<placeholder-uuid>")` | every Area class and every `@Entity` class |

`@CatalogRequest` ids (`localDomainRequest_…`) and `@Entity` ids (`localDomainEntity_…`) are **local to
this extension** and correctly generated here — they need no replacement. They will be derived as
UUID v5 of `"linkedin.<area>.<method>"` so they stay stable across releases.

## Also worth flagging

- **`anthropic-version: 2023-06-01`** is the one value in this plan that came from neither you nor the
  workspace. It is a Setup field with that default so it can be changed without a rebuild — correct it
  now if you know it should differ.
- **Scope is suggestion-only.** No publish/repost/comment action is planned, matching your requirement.
  If you later want the extension to actually post, that needs LinkedIn credentials and a different auth
  pattern — a separate conversation.
- **The build stops at the jar** (`build/libs/linkedin-1.0.0.jar`). Binding the domain and deploying to a
  Krista appliance need the registered IDs above and are out of scope.
