# Project brief

## Goal

Build a small, working system that shows how a security proxy sits in front of a service. The learner is a technical program manager, not a Java developer, and should be able to explain each moving part and know what to ask engineers.

## Current state (as of 2026-11-29)

- **Phase:** Build step 9 complete. Lab checks in `labs/` pass against the running apps. `v1.1.0` is the latest release, and main is at `1.2.0-SNAPSHOT`.
- **Still owed:** Docker Compose must keep port 8081 private, because the service trusts the identity header from anyone who can reach it.
- **Next action:** Build step 10, after the learner confirms.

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
7. Tag `v1.0.0`. Add `/v2` with one breaking change, plus deprecation headers on `/v1`.
8. Release `v1.1.0` and publish GitHub releases for both tags, with changelog entries that map features to versions. `v2.0.0` is saved for the release that removes `/v1`.
9. Add repeatable lab checks (`labs/requests.hurl`).
10. Add Docker Compose.

Notes for step 10: Docker Desktop must be running. Inside its container, Gatekeeper needs `SERVER_ADDRESS=0.0.0.0`. Publish it as `127.0.0.1:8080:8080`, because the login has no password. Do not publish port 8081. Set `TOOL_SERVICE_URL` to the service's container name, and load the secret from `.env`. Choose base images under the tool rule, and decide which address the service listens on.

## Lab scenarios

1. Happy path.
2. Launch day block: a new endpoint missing from the allowlist (403). The planned endpoint is `POST /v2/tickets` with tool `create_ticket`. The service does not have it yet, so build and prove it during the lab.
3. Missing claim (422).
4. Tampered or expired token (401).
5. Breaking change and consumer migration.
6. Release notes and semantic versioning.

Each ends with a three line "Say it like a TPM" summary.

## Extras

Glossary and request flow diagram in the README, five quiz questions with hidden answers, and a list of questions to ask a proxy team.

### Questions collected so far

1. Who owns allowlist requests, and how long do they take?
2. Who approves an agent's access to a tool?
3. How do consumers learn about changes?
4. How are token claims governed when a new data source arrives?
5. Where should a missing claim be caught: when the token is issued, at the gateway or in the service?
6. Does a service need the forwarded `Authorization` header?
7. Which `ERROR` lines in the logs are expected?
8. What is the plan for changing the signing secret (key rotation)?
9. What is the release cadence and rollback plan?
10. What stops another system on the same network from calling the service with a made up identity header? Examples of controls: network policy, mutual TLS, or the service checking the token itself.
