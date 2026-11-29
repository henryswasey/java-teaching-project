# Project brief

## Goal

Build a small, working system that shows how a security proxy sits in front of a service. The learner is a technical program manager, not a Java developer, and should be able to explain each moving part and know what to ask engineers.

## Current state (as of 2026-11-29)

- **Phase:** Build step 8 complete. `v1.0.0` and `v1.1.0` are tagged and have GitHub release pages, with `v1.1.0` as Latest. Main is at `1.2.0-SNAPSHOT`. `/v1` is deprecated with a sunset of 2027-05-31.
- **Open for the start of step 9:** GitHub builds have no saved library downloads when a `pom.xml` changes (seen in four such runs on 2026-11-29, while two runs without changes restored them). Release commits change those files, so releases download everything and can hit Maven Central's rate limit. Fix: let the cache fall back to the previous one, for example with `actions/cache` and `restore-keys`, and record the decision.
- **Still owed:** Docker Compose must keep port 8081 private, because the service trusts the identity header from anyone who can reach it.
- **Next action:** Build step 9, after the learner confirms.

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
9. Add `requests.http` covering every lab scenario.
10. Add Docker Compose.

Notes for step 10: Docker Desktop must be running. Inside its container, Gatekeeper needs `SERVER_ADDRESS=0.0.0.0`. Publish it as `127.0.0.1:8080:8080`, because the login has no password. Do not publish port 8081. Set `TOOL_SERVICE_URL` to the service's container name, and load the secret from `.env`. Choose base images under the tool rule, and decide which address the service listens on.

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
