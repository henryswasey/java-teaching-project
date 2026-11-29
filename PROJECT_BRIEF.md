# Project brief

## Goal

Build a small, working system that shows how a security proxy sits in front of a service. The learner is a technical program manager, not a Java developer, and should be able to explain each moving part and know what to ask engineers.

## Current state (as of 2026-11-29)

- **Phase:** All ten build steps are complete. Docker Compose publishes only Gatekeeper. `v1.1.0` is the latest release, and main is at `1.2.0-SNAPSHOT`.
- **To confirm:** the build cache now has a fallback. Check that the next build after a `pom.xml` change reports a restored cache.
- **Known limit:** containers on the same network can still call the service with a made up identity header.
- **Measured:** rebuilding, testing and restarting Gatekeeper, then passing all lab checks, took 16.5 seconds on the development Mac, with no code change. Review and approval time is not included.
- **Next action:** Lab scenario 2, after the learner confirms. Lab 1 is written up in `labs/01-happy-path.md`.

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

## Lab scenarios

1. Happy path.
2. Launch day block: a new endpoint missing from the allowlist (403). The planned endpoint is `POST /v2/tickets` with tool `create_ticket`. The service does not have it yet, so build and prove it during the lab.
3. Missing claim (422).
4. Tampered or expired token (401).
5. Breaking change and consumer migration.
6. Release notes and semantic versioning.

Each ends with a three line "Say it like a TPM" summary.

## Notes for the labs

1. Run one lab per session turn, with Docker Compose by default.
2. Lab 1: build the request path from the code and tests, and mark anything inferred. Draft the request flow diagram here and reuse it in the extras.
3. Lab 2: port 8081 is private under Docker, so prove the new endpoint exists with a service test or `docker compose exec`. It takes two deploys: the service, then Gatekeeper. Afterwards, move the "not on the allowlist" check in `labs/requests.hurl` to another unlisted path. It ships as 1.2.0, which is also the first real test of the build cache fallback.
4. Lab 4: also change the token's payload (for example `accountId`) and encode it again. The saved check only adds a character to the signature.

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
11. Who updates the base images, and how often?
12. Can one request be followed from the gateway to the service? Neither log line records a shared request ID today.
13. What does the gateway add to or change in responses, such as caching headers?
