# Gatekeeper

A tiny Java mock of a company security proxy, built in the open as a teaching project. The theme is an **AI Agent Tool Gateway**: an AI agent calls tools such as `create_ticket` or `read_runbook` through Gatekeeper, and its token says which tools it is approved to use.

This is a learning exercise. **Do not use it in production.**

## Status

Build step 6 is complete: Gatekeeper issues mock login tokens, rejects bad or expired ones, blocks anything not on the allowlist, passes the caller's identity to the service as headers and logs each request. The service returns 422 if the account is missing. See [PROJECT_BRIEF.md](PROJECT_BRIEF.md) for the current step.

## Build

You need Java 21. The Maven wrapper downloads the build tool for you.

```bash
./mvnw clean verify
```

## Try the tool service

Build first, then start the service:

```bash
java -jar service/target/service-0.0.1-SNAPSHOT.jar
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
export GATEKEEPER_JWT_SECRET="$(openssl rand -hex 32)"
```

```bash
java -jar gatekeeper/target/gatekeeper-0.0.1-SNAPSHOT.jar
```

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

## Contents

| File | What it holds |
|---|---|
| [PROJECT_BRIEF.md](PROJECT_BRIEF.md) | Current state, plan and next action |
| [docs/DECISIONS.md](docs/DECISIONS.md) | Decisions and the options that were passed over |
| `gatekeeper/` | The security proxy module |
| `service/` | The tool service module |
| [CHANGELOG.md](CHANGELOG.md) | Changes by release |
| [docs/MILESTONES.md](docs/MILESTONES.md) | Completed work |
| [AGENTS.md](AGENTS.md) | Rules for AI coding agents working in this repo |

## License

[MIT](LICENSE)
