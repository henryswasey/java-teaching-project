# Lab 1: Happy path

An approved AI agent logs in, reads a runbook through Gatekeeper and gets it back.

## Run it

You need Docker running and a `.env` file (see the [README](../README.md#run-with-docker-compose)). Build and start:

```bash
./mvnw clean verify
```

```bash
docker compose up -d --build --wait
```

Log in. The retry options wait for Gatekeeper to finish starting.

```bash
TOKEN=$(curl -s --retry 20 --retry-all-errors --retry-delay 1 -X POST http://localhost:8080/login -H 'Content-Type: application/json' -d '{"username":"agent-alpha"}' | cut -d '"' -f 4)
```

Call the runbook. Expect 200.

```bash
curl -i http://localhost:8080/v2/runbooks/restart-service -H "Authorization: Bearer $TOKEN"
```

See what both apps recorded:

```bash
docker compose logs --tail 20 | grep -E 'RequestLogFilter|RequiredIdentityInterceptor'
```

## The request path

```mermaid
sequenceDiagram
    participant A as AI agent
    participant G as Gatekeeper port 8080
    participant S as Tool service port 8081, private

    A->>G: POST /login with a username
    G-->>A: Signed token (JWT)

    A->>G: GET /v2/runbooks/restart-service with the token
    Note over G: 1. Start the request log
    Note over G: 2. Check the token signature and expiry, else 401
    Note over G: 3. Check the allowlist and the agent's tool, else 403
    Note over G: 4. Match the route
    Note over G: 5. Remove caller identity headers, add them from the token
    G->>S: Same request, with X-Account-Id and X-Agent-Id
    Note over S: 6. Require X-Account-Id, else 422
    Note over S: 7. Controller finds the runbook, else 404
    S-->>G: 200 with the runbook as JSON
    Note over G: 8. Write the log line as the response goes out
    G-->>A: 200 with the runbook
```

| Stop | What happens | Code |
|---|---|---|
| Login | Builds and signs a token for a test user. No password: this is a mock | [LoginController](../gatekeeper/src/main/java/com/example/gatekeeper/gatekeeper/LoginController.java) |
| 1 and 8 | Wraps the whole request, so blocked requests are logged too | [RequestLogFilter](../gatekeeper/src/main/java/com/example/gatekeeper/gatekeeper/RequestLogFilter.java) |
| 2 | Verifies the token with the shared secret. It does not call the login again | [JwtConfig](../gatekeeper/src/main/java/com/example/gatekeeper/gatekeeper/JwtConfig.java), [SecurityConfig](../gatekeeper/src/main/java/com/example/gatekeeper/gatekeeper/SecurityConfig.java) |
| 3 | Is this method and path listed, and is the agent approved for its tool? | [AllowlistFilter](../gatekeeper/src/main/java/com/example/gatekeeper/gatekeeper/AllowlistFilter.java), [allowlist.yml](../gatekeeper/src/main/resources/allowlist.yml) |
| 4 | `/v1/**` and `/v2/**` go to the tool service | [application.yaml](../gatekeeper/src/main/resources/application.yaml) |
| 5 | Only the verified token decides the identity headers | [IdentityHeadersFilter](../gatekeeper/src/main/java/com/example/gatekeeper/gatekeeper/IdentityHeadersFilter.java) |
| 6 | The service trusts the header and does not check the token | [RequiredIdentityInterceptor](../service/src/main/java/com/example/gatekeeper/service/RequiredIdentityInterceptor.java) |
| 7 | Builds the version 2 response from the runbook data | [RunbookV2Controller](../service/src/main/java/com/example/gatekeeper/service/RunbookV2Controller.java) |

For `/v1` requests, the service also adds retirement headers just before stop 6.

## What the evidence shows, and what it does not

1. Gatekeeper's line names the agent, method, path, status and decision.
2. The service's line shows the account and agent it received. It does not record the path.
3. The two apps share no request ID. Matching their lines relies on time and agent name, which would be unreliable with many requests at once.
4. The combined log output is grouped by app, so read the timestamps. Log times here are in UTC.
5. The service writes its line when the request arrives. Gatekeeper writes its line when the response goes out.
6. Gatekeeper forwards the `Authorization` header, so the service receives the token too. A test records this. Whether the service should get it is a question for a proxy team.
7. Gatekeeper changes responses too. In this run the reply carried security and caching headers such as `Cache-Control: no-cache, no-store` that the tool service has no code to set. They are likely Spring Security's defaults.

## Say it like a TPM

1. The agent logs in, then presents a signed token to Gatekeeper on each request.
2. Gatekeeper checks the token and what the agent may do, then tells the service who is calling.
3. The service trusts that message, so we must control who can reach it and be able to trace each request.
