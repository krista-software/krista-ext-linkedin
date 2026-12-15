# Test Connection

## Overview
Confirms that the extension can actually reach and authenticate against the configured text-generation
service. It issues one real, minimal request rather than merely checking that a key is present, so a
pass proves the API Key, the Model id and the Anthropic Version header are all accepted together.

## Request Details
- **Area**: Setup
- **Type**: QUERY_SYSTEM
- **External API**: `POST https://api.anthropic.com/v1/messages` — a one-token probe
- **Ask Agent (MCP)**: Enabled (callable by the Krista AI agent)

## Input Parameters
This request takes no inputs. It reads the configuration already saved on the Setup tab.

## Output Parameters
| Parameter | Type | Description |
|---|---|---|
| Success | Boolean | `true` if the probe was accepted. |
| Message | Text | On success, the endpoint and model that answered. On failure, an actionable reason. Never contains the API Key. |

## Example
**Input**: none

**Output**: `Success` = `true`, `Message` = `Connected to https://api.anthropic.com/v1/messages using
model claude-opus-5-5.`

## Error Handling
- **`API Key is not configured`** — the Setup tab has no key saved. Enter one and save; see
  [Configuration](pages/ExtensionConfiguration.md).
- **Rejected API key** — the key was refused by the service. Re-check it against
  [Authentication](pages/Authentication.md).
- **Model not available** — the key does not have access to the configured Model. Change the Model
  field or use a key that does.
- **Rate limited** — the account is being throttled; retry in a few moments.

This request returns `Success = false` with a message rather than failing the whole call, so a workflow
can branch on the result. The full exception is written to the extension log for diagnosis; only the
friendly message is returned.

## Related Requests
- [Health Check](pages/HealthCheck.md) — configuration and JVM health with no outbound call.
