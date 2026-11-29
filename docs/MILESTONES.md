# Milestones

## 2026-11-29: Lab 1, happy path

Traced a successful request through both apps with Docker Compose, checked the order of the checks against the code and wrote the walkthrough with a sequence diagram.

## 2026-11-29: Build step 10, Docker Compose

Added the Dockerfile and Compose file. With the containers running, 14 lab requests passed through Gatekeeper, direct calls from the Mac to port 8081 failed to connect, and a call from inside the network with a made up account header still got 200. Blanked the sample secret.

## 2026-11-29: Build step 9, lab checks

Added Hurl checks for labs 1 to 5 and for the direct bypass. With both apps running, 14 lab requests and 2 bypass requests passed. A deliberately wrong expectation failed, and no token appeared in the detailed log. Also changed the build cache to fall back to the most recent one.

## 2026-11-29: Build step 8, release 1.1.0

Released `v1.1.0` and published release pages for both versions. The first GitHub build of the release commit failed because Maven Central refused downloads with status 429. A rerun of the same commit passed, and only then was it tagged.

## 2026-11-29: Build step 7, second API version

Tagged `v1.0.0` after its GitHub build passed. Added `/v2` with the renamed `ownerTeam` field and deprecation headers on `/v1`, with seven new tests. Checked both versions through Gatekeeper on the running apps.

## 2026-11-29: Build step 6, identity headers

Added identity headers in Gatekeeper and the 422 check in the service, with five new tests. On the running apps, a fake account header sent through Gatekeeper was replaced, the agent with no account got 422, and a direct call to the service with a fake header got 200.

## 2026-11-29: Build step 5, allowlist

Added `allowlist.yml` and a 403 response that states the reason. Updated four tests that now get 403 for unlisted paths and added six tests. On the running app, one allowed request got 200, three blocked ones got 403, and a request with no token got 401.

## 2026-11-29: Build step 4, login and token checks

Added the mock login, token validation, the caller and decision in the request log, and 11 security tests. On the running app, a good token got 200, and missing, expired and altered tokens got 401.

## 2026-11-29: Build step 3, first route

Added one Gateway route, a request log filter and two routing tests that use a stand-in service. A call through port 8080 returned the same runbook as a direct call to 8081, and Gatekeeper logged it.

## 2026-11-29: Build step 2, tool service

Added the version 1 runbook endpoint on port 8081, a health check through Actuator, three API tests and a GitHub Actions build. Called the running service directly and got the expected 200 and 404 results.

## 2026-11-29: Build step 1, scaffold

Generated both modules with start.spring.io, placed them under one parent build and added the changelog. `./mvnw clean verify` passed with one startup test in each module.

## 2026-11-29: Setup

Installed Java 21, created the project files and published the repo.
