# Gatekeeper

A tiny Java mock of a company security proxy, built in the open as a teaching project. The theme is an **AI Agent Tool Gateway**: an AI agent calls tools such as `create_ticket` or `read_runbook` through Gatekeeper, and its token says which tools it is approved to use.

This is a learning exercise. **Do not use it in production.**

## Status

Latest release: [`v1.1.0`](https://github.com/henryswasey/java-teaching-project/releases/tag/v1.1.0). See the [changelog](CHANGELOG.md) for what shipped in each version.

Build step 7 is complete: Gatekeeper issues mock login tokens, rejects bad or expired ones, blocks anything not on the allowlist, passes the caller's identity to the service as headers and logs each request. The service returns 422 if the account is missing. The API has two versions, `/v1` (deprecated) and `/v2`. See [PROJECT_BRIEF.md](PROJECT_BRIEF.md) for the current step.

## Build

You need Java 21. The Maven wrapper downloads the build tool for you.

```bash
./mvnw clean verify
```

## Try the tool service

Build first, then start the service:

```bash
java -jar service/target/service.jar
```

In a second terminal:

```bash
curl http://localhost:8081/v1/runbooks/restart-service -H 'X-Account-Id: acct-100'
```

Without that header the service returns 422. It trusts the header without checking it, so **anyone who can reach port 8081 can claim any account**. Only Gatekeeper should be able to reach it.

```bash
curl http://localhost:8081/actuator/health
```

Press Ctrl+C in the first terminal to stop it.

## Try it through Gatekeeper

Leave the tool service running. In a second terminal, set a random signing secret and start Gatekeeper. It refuses to start without one.

```bash
GATEKEEPER_JWT_SECRET="$(openssl rand -hex 32)" java -jar gatekeeper/target/gatekeeper.jar
```

Start it only once. `Port 8080 was already in use` usually means a copy is already running.

In a third terminal, log in as a pretend agent and keep the token:

```bash
TOKEN=$(curl -s -X POST http://localhost:8080/login -H 'Content-Type: application/json' -d '{"username":"agent-alpha"}' | cut -d '"' -f 4)
```

```bash
curl -i http://localhost:8080/v1/runbooks/restart-service -H "Authorization: Bearer $TOKEN"
```

The mock login asks for **no password**, so Gatekeeper only accepts calls from your own computer by default.

| Test user | What it shows |
|---|---|
| `agent-alpha` | A complete token |
| `agent-tickets-only` | A valid token that is not approved for `read_runbook` (403) |
| `agent-acquired` | A valid token with no `accountId` (422 from the service) |
| `agent-expired` | A token that is already expired |

### The allowlist

[`allowlist.yml`](gatekeeper/src/main/resources/allowlist.yml) lists each permitted method and path, plus the tool an agent needs. Anything else gets 403 with the reason. The file is packaged inside the JAR, so a change takes effect after you rebuild and restart Gatekeeper.

## Run with Docker Compose

This starts both apps in containers. Only Gatekeeper is reachable from your computer. You need Docker running.

Once, create a local secret. This replaces any `.env` file you already have:

```bash
printf 'GATEKEEPER_JWT_SECRET=%s\n' "$(openssl rand -hex 32)" > .env
```

Build the JARs, then start the containers. Stop any copies started with `java -jar` first.

```bash
./mvnw clean verify
```

```bash
docker compose up -d --build --wait
```

Read Gatekeeper's request log with `docker compose logs gatekeeper`. Stop everything with:

```bash
docker compose down
```

| Check | With `java -jar` | With Docker Compose |
|---|---|---|
| `hurl --test labs/requests.hurl` | Passes | Passes (add `--retry 20` if run right after startup) |
| `hurl --test labs/bypass.hurl` | Passes: the bypass works | Fails to connect: port 8081 is private |

A private port is **not** full protection. Any container on the same network can still call the service with a made up `X-Account-Id`. A real system needs another control, such as network policy, mutual TLS or the service checking the token itself.

## Run the lab checks

The checks use [Hurl](https://hurl.dev), which sends requests and compares each response with what is expected. On a Mac, install it with `brew install hurl`.

With both apps running, from the project folder:

```bash
hurl --test labs/requests.hurl
```

| File | What it checks |
|---|---|
| [`labs/requests.hurl`](labs/requests.hurl) | Labs 1 to 5, all through Gatekeeper |
| [`labs/bypass.hurl`](labs/bypass.hurl) | Direct calls to the service. Expected to fail to connect once port 8081 is private |

Lab 6 is about release notes: see the [changelog](CHANGELOG.md).

Guided walkthroughs: [Lab 1, happy path](labs/01-happy-path.md).

## API versions

| Version | Status | Field naming the owner |
|---|---|---|
| `/v1/runbooks/{id}` | Deprecated on 2026-11-29. Planned sunset 2027-05-31 | `owner` |
| `/v2/runbooks/{id}` | Current | `ownerTeam` |

Every `/v1` response from the tool service carries `Deprecation`, `Sunset` and `Link` headers. Responses that Gatekeeper rejects itself (401 and 403) do not reach the service, so they do not carry them.

## Contents

| File | What it holds |
|---|---|
| [PROJECT_BRIEF.md](PROJECT_BRIEF.md) | Current state, plan and next action |
| [docs/DECISIONS.md](docs/DECISIONS.md) | Decisions and the options that were passed over |
| `gatekeeper/` | The security proxy module |
| `service/` | The tool service module |
| `labs/` | Repeatable checks for the lab scenarios |
| `Dockerfile`, `compose.yaml` | Run both apps in containers |
| [CHANGELOG.md](CHANGELOG.md) | Changes by release |
| [docs/MILESTONES.md](docs/MILESTONES.md) | Completed work |
| [AGENTS.md](AGENTS.md) | Rules for AI coding agents working in this repo |

## License

[MIT](LICENSE)
