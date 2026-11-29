# Project brief

## Goal

Build a small, working system that shows how a security proxy sits in front of a service. The learner is a technical program manager, not a Java developer, and should be able to explain each moving part and know what to ask engineers.

## Current state (as of 2026-11-29)

- **Phase:** Build step 4 complete. Gatekeeper issues mock tokens, returns 401 for bad or expired ones, forwards `/v1/**` and logs each request with its decision. No allowlist or claim checks yet.
- **Open for step 5:** the request log must record the allowlist decision and reason.
- **Open for step 6:** the service's error messages are not included in responses. The 422 response must return "missing claim" on purpose, with a test for the text.
- **Open for step 6:** `agent-acquired` currently gets through, by design, until claim checks exist.
- **Next action:** Build step 5, after the learner confirms.

## Design

| Part | Port | Job |
|---|---|---|
| Gatekeeper | 8080 | Mock login, token check, endpoint allowlist, identity headers, request log |
| Tool service | 8081 | `/v1` and `/v2` of one resource, trusts the headers that Gatekeeper sets |

Two rules the design must keep:

1. Gatekeeper removes any identity header sent by the caller before it adds its own.
2. In Docker Compose, port 8081 is not published, so callers cannot go around Gatekeeper.

## Build steps

1. Scaffold two Maven modules (`gatekeeper`, `service`) and `CHANGELOG.md`.
2. Build the tool service with `/v1` and a health endpoint. Call it directly. Then add a GitHub Actions build.
3. Build Gatekeeper with one route to the service.
4. Add the mock `/login` and token validation (401).
5. Add `allowlist.yml` (403).
6. Copy claims into headers, and return 422 when a claim is missing.
7. Add `/v2` with one breaking change, plus deprecation headers on `/v1`. Settle release numbers here, and tag `v1.0.0` before adding `/v2`.
8. Publish releases with changelog entries that map features to versions.
9. Add `requests.http` covering every lab scenario.

Also: Docker Compose to start both apps.

## Lab scenarios

1. Happy path.
2. Launch day block: a new endpoint missing from the allowlist (403).
3. Missing claim (422).
4. Tampered or expired token (401).
5. Breaking change and consumer migration.
6. Release notes and semantic versioning.

Each ends with a three line "Say it like a TPM" summary.

## Extras

Glossary and request flow diagram in the README, five quiz questions with hidden answers, and a list of questions to ask a proxy team.
