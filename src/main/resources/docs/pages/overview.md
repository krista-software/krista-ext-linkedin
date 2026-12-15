# Overview

The LinkedIn extension helps someone engage with LinkedIn content in their own voice. Give it the web
address of a LinkedIn post, the text of that post, and a description of the persona you want to sound
like, and it returns ready-to-use engagement copy — repost thoughts and comments — written to match
that persona.

It is **suggestion-only**. The extension never posts, reshares or comments on anyone's behalf, and it
holds no LinkedIn credentials. You review what it produces and decide what to publish yourself.

## Use cases

- **Reshare a post in your own voice** — get three repost thoughts to choose from, each taking a
  different angle on the post, instead of writing from a blank page.
- **Reply as a consistent persona** — get three comment options that read like the person described in
  the Persona field, not like generic marketing copy.
- **Keep a team on-message** — store a persona description once in a workflow and reuse it so everyone
  reposting the same announcement sounds coherent.

## What you can do

The extension exposes **5 requests** across **2 areas** — see
[Supported Requests](pages/supported-requests.md) for the full list, or the sidebar for each request's
detailed page.

## How the post reaches the extension

The extension **does not fetch the post from LinkedIn**. Your workflow supplies both the post URL and
the post text as inputs. The URL is carried through onto every suggestion so you can trace which post a
piece of copy belongs to; the text is what the suggestions are actually written from.

This is why there are no LinkedIn credentials anywhere in the Setup tab — the only outbound call this
extension makes is to the text-generation service that writes the copy.

## Before you start

1. Obtain a text-generation API key — see [Authentication](pages/Authentication.md).
2. Configure the Setup tab — see [Configuration](pages/ExtensionConfiguration.md).
3. Run **Test Connection** (Setup area) to verify connectivity — see
   [Test Connection](pages/TestConnection.md).
