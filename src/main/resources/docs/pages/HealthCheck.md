# Health Check

## Overview
Reports whether the extension is configured and how much JVM heap it is using, without calling the
text-generation service. Use it for monitoring and liveness checks where you do not want to spend a
generation call on every poll — use [Test Connection](pages/TestConnection.md) when you need to prove
the credentials actually work.

## Request Details
- **Area**: Setup
- **Type**: QUERY_SYSTEM
- **External API**: none — local configuration and JVM check only
- **Ask Agent (MCP)**: Enabled (callable by the Krista AI agent)

## Input Parameters
This request takes no inputs.

## Output Parameters
| Parameter | Type | Description |
|---|---|---|
| Is Healthy | Boolean | `true` when an API Key is configured. `false` means the Setup tab is incomplete. |
| Heap Used MB | Number | Heap memory currently used by the extension's JVM, in megabytes. |
| Details | Text | On success, the endpoint and model the extension is configured for. Otherwise, what is missing. |

## Example
**Input**: none

**Output**: `Is Healthy` = `true`, `Heap Used MB` = `84`, `Details` = `Configured for
https://api.anthropic.com/v1/messages using model claude-opus-5-5.`

## Error Handling
- **`Is Healthy = false`** with `API Key is not configured. Complete the Setup tab.` — no key is saved
  yet; see [Configuration](pages/ExtensionConfiguration.md).

Because this request makes no outbound call, it cannot report an authentication or network problem — a
healthy result here only means the extension is loaded and configured.

## Related Requests
- [Test Connection](pages/TestConnection.md) — proves the credentials and endpoint actually work.
