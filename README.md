# Gatekeeper

A tiny Java mock of a company security proxy, built in the open as a teaching project. The theme is an **AI Agent Tool Gateway**: an AI agent calls tools such as `create_ticket` or `read_runbook` through Gatekeeper, and its token says which tools it is approved to use.

This is a learning exercise. **Do not use it in production.**

## Status

Build step 4 is complete: Gatekeeper issues mock login tokens, rejects bad or expired ones, forwards `/v1/` requests and logs each one. It does **not** enforce an allowlist or check claims yet. See [PROJECT_BRIEF.md](PROJECT_BRIEF.md) for the current step.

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
curl http://localhost:8081/v1/runbooks/restart-service
```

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
| `agent-acquired` | A valid token with no `accountId` |
| `agent-expired` | A token that is already expired |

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
