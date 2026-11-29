# Changelog

All notable changes are recorded here. The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and releases use [Semantic Versioning](https://semver.org/).

## [Unreleased]

### Added

- Repeatable lab checks in `labs/`, run with Hurl.
- Docker Compose setup that publishes only Gatekeeper, and only to this computer.

### Security

- The sample secret in `.env.example` is now blank. The old sample value was long enough for Gatekeeper to accept if copied unchanged.

## [1.1.0] - 2026-11-29

Adds `/v2` and deprecates `/v1`. Existing `/v1` callers keep working.

### Added

- `GET /v2/runbooks/{id}`, with a route and an allowlist entry in Gatekeeper.

### Changed

- In `/v2`, the field `owner` is renamed to `ownerTeam`. `/v1` is unchanged, so existing callers keep working.

### Deprecated

- `/v1`, as of 2026-11-29, with a planned sunset of 2027-05-31. Responses from the service carry `Deprecation`, `Sunset` and `Link` headers. To move, call `/v2` and read `ownerTeam` instead of `owner`.

## [1.0.0] - 2026-11-29

First release: one API version, `/v1`, behind Gatekeeper.

### Added

- Project skeleton: a parent Maven build with two modules, `gatekeeper` and `service`.
- Maven wrapper, so everyone builds with the same Maven version.
- Tool service on port 8081 with `GET /v1/runbooks/{id}` and a health check.
- GitHub Actions workflow that builds and tests each push.
- Gatekeeper on port 8080 with one route that forwards `/v1/**` to the tool service.
- Request log line with user, method, path, status, decision and reason.
- Mock `POST /login` that returns a signed token (JWT) for three test users.
- Token checks: requests without a valid, unexpired token get 401.
- Allowlist in `allowlist.yml`: unlisted requests, and agents not approved for a tool, get 403 with the reason.
- Test user `agent-tickets-only`.
- Gatekeeper removes caller supplied identity headers and adds `X-Account-Id` and `X-Agent-Id` from the verified token.
- The tool service returns 422 "missing claim" when `X-Account-Id` is missing. The health check does not need it.

[Unreleased]: https://github.com/henryswasey/java-teaching-project/compare/v1.1.0...HEAD
[1.1.0]: https://github.com/henryswasey/java-teaching-project/compare/v1.0.0...v1.1.0
[1.0.0]: https://github.com/henryswasey/java-teaching-project/releases/tag/v1.0.0
