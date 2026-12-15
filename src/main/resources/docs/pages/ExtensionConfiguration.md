# Configuration

The extension is configured through the **Setup** tab in Krista. Configuration is stored per-invoker —
each invoker keeps its own independent connection and settings.

## Setup tab fields

| Field | Required | Default | Description |
|-------|----------|---------|-------------|
| API Key | Yes | -- | The text-generation service API key. Stored as a secured value and sent as the `x-api-key` request header. Never written to a log or returned in a response. |
| Base URL | No | `https://api.anthropic.com` | Root address of the text-generation service. Requests go to `<Base URL>/v1/messages`. A trailing slash is trimmed automatically. |
| Model | No | `claude-opus-5-5` | The model id used to write the suggestions. |
| Anthropic Version | No | `2023-06-01` | Value of the `anthropic-version` request header. |

There are **no LinkedIn credentials** on this tab. The calling workflow supplies the post text, so the
extension never calls LinkedIn.

## Required vs optional

The extension validates these fields on save:

1. **API Key** — must be present and non-empty.
2. **Base URL** — must start with `https://`. Leave it blank to use the default.
3. **Model** — must not be blank if supplied. Leave it blank to use the default.

All other fields use the defaults above if omitted.

## Notes

- Changing any field takes effect on the next request; no restart is needed.
- To point at an internal gateway in front of the text-generation service, set **Base URL** to that
  gateway. The `/v1/messages` path and the `x-api-key` / `anthropic-version` headers are unchanged.
- Each request can override how many suggestions come back (**Variant Count**), but not the model or
  the endpoint — those are deployment-level settings.
- After changing anything here, run [Test Connection](pages/TestConnection.md).
