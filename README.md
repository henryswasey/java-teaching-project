# Gatekeeper

A tiny Java mock of a company security proxy, built in the open as a teaching project. The theme is an **AI Agent Tool Gateway**: an AI agent calls tools such as `create_ticket` or `read_runbook` through Gatekeeper, and its token says which tools it is approved to use.

This is a learning exercise. **Do not use it in production.**

## Status

Build step 3 is complete: Gatekeeper forwards `/v1/` requests to the tool service and logs them. It does **not** check identity or enforce an allowlist yet. See [PROJECT_BRIEF.md](PROJECT_BRIEF.md) for the current step.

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

Leave the tool service running. In a second terminal, start Gatekeeper:

```bash
java -jar gatekeeper/target/gatekeeper-0.0.1-SNAPSHOT.jar
```

In a third terminal, call port 8080:

```bash
curl -i http://localhost:8080/v1/runbooks/restart-service
```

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
