# Authentication

The LinkedIn extension authenticates with **a pre-issued API key** (Krista authentication pattern A).
An administrator pastes the key once into the Setup tab; there is no sign-in flow, no consent screen,
and no Authentication tab to complete.

## What is authenticated — and what is not

| System | Credential needed | Why |
|---|---|---|
| The text-generation service | **API Key** (this page) | It writes the suggested copy. This is the only outbound call the extension makes. |
| LinkedIn | **None** | The extension never calls LinkedIn. Your workflow passes the post text in as a request input. |

Because the extension never contacts LinkedIn, it needs no LinkedIn app registration, no LinkedIn OAuth
scopes, and no LinkedIn account.

## Obtaining credentials

1. Sign in to the console of the text-generation service configured in **Base URL** (by default,
   Anthropic's console at `https://console.anthropic.com`).
2. Create an API key for the workspace that has access to the configured **Model**
   (`claude-opus-5-5` by default).
3. Copy the key into the **API Key** field on the Setup tab and save. See
   [Configuration](pages/ExtensionConfiguration.md) for every field on that tab.

## Required scopes / permissions

| Scope / Permission | Why it's needed |
|---|---|
| Access to the configured Model via the Messages endpoint (`POST <Base URL>/v1/messages`) | Every request in the [Post Engagement](pages/supported-requests.md) area, plus the Test Connection probe, calls this one endpoint. |

There is only one mode of authentication and one permission to grant, so there is nothing further to
configure.

## How the key is protected

- The field is declared secured, so Krista stores it encrypted and masks it in the UI.
- The key is attached as the `x-api-key` header at call time and is never logged. HTTP wire and header
  logging are switched off in the extension's `log4j2.xml` specifically so a header can never leak into
  a log file.
- Error messages returned to a workflow carry the service's explanation but never the key itself.

## Verifying

Run **Test Connection** in the Setup area. It issues one real, minimal request (a one-token probe)
against the configured endpoint, so a pass proves the API Key, the Model id and the Anthropic Version
header are all accepted — not merely that the appliance has network access. A failure returns an
actionable message, for example that the key was rejected or that the model is not available to this
account. See [Test Connection](pages/TestConnection.md).
