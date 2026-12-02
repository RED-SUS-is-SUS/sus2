# sus2 — Minecraft 26.2 compatibility copy

This public repository is set up to import the complete `main` branch of the private source repository `RED-SUS-is-SUS/sus`, apply the verified Paper 26.2 compatibility patch, and publish the copied tree here. The original repository is not modified.

## One-time setup

1. Create a **fine-grained personal access token** on GitHub with access only to the private repository `sus` and **Contents: Read-only** permission.
2. In this repository, open **Settings → Secrets and variables → Actions → New repository secret**.
3. Name the secret `SOURCE_REPO_TOKEN` and paste the token value there. Do not put the token in a file or share it in chat.
4. Open **Actions → Import source and upgrade Paper plugin to Minecraft 26.2 → Run workflow**.

The workflow clones the source repository's `main` branch, applies the patch to the Paper plugin at `siftplugin/extracted/source/PoisonousPotatoPaper/`, checks the API and pack metadata, and force-pushes the copied branch to `sus2/main`. It preserves the source `main` history and keeps this import workflow in the destination.

## Compatibility changes

The patch changes only the 13 files required for the 26.2 compatibility update: Paper API dependency, plugin API version, resource/data pack formats, plugin status/config text, and related documentation. Java 25 and plugin version 1.7.0 remain unchanged.

A successful workflow run copies the full repository tree. A full Gradle build and live Paper 26.2 server test still need to be run separately on Java 25.
