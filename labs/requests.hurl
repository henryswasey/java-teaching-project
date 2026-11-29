# Lab checks for Gatekeeper. Run with:  hurl --test labs/requests.hurl
# Needs the tool service and Gatekeeper running. Every request goes through Gatekeeper.
#
# How to read an entry: the request, then the expected status, then [Asserts].
# [Captures] saves a value for later requests. "redact" hides it from Hurl's logs.

# ---------- Log in as each test agent ----------

POST http://localhost:8080/login
{"username": "agent-alpha"}
HTTP 200
[Captures]
alpha: jsonpath "$.token" redact

POST http://localhost:8080/login
{"username": "agent-tickets-only"}
HTTP 200
[Captures]
tickets_only: jsonpath "$.token" redact

POST http://localhost:8080/login
{"username": "agent-acquired"}
HTTP 200
[Captures]
acquired: jsonpath "$.token" redact

POST http://localhost:8080/login
{"username": "agent-expired"}
HTTP 200
[Captures]
expired: jsonpath "$.token" redact


# ---------- Lab 1: happy path ----------

# A valid, approved agent reads a runbook.
GET http://localhost:8080/v2/runbooks/restart-service
Authorization: Bearer {{alpha}}
HTTP 200
[Asserts]
jsonpath "$.id" == "restart-service"


# ---------- Lab 2: launch day block ----------

# Not on the allowlist, so Gatekeeper blocks it. Gatekeeper gives this answer
# whether or not the service has built the endpoint. It has not been built yet.
POST http://localhost:8080/v2/tickets
Authorization: Bearer {{alpha}}
HTTP 403
[Asserts]
jsonpath "$.message" == "Blocked by Gatekeeper. Endpoint is not on the allowlist: POST /v2/tickets"

# The other kind of 403: listed endpoint, but this agent is not approved for the tool.
GET http://localhost:8080/v2/runbooks/restart-service
Authorization: Bearer {{tickets_only}}
HTTP 403
[Asserts]
jsonpath "$.message" == "Blocked by Gatekeeper. Agent is not approved for the tool: read_runbook"


# ---------- Lab 3: missing claim ----------

# The token is valid, but it has no accountId.
GET http://localhost:8080/v2/runbooks/restart-service
Authorization: Bearer {{acquired}}
HTTP 422
[Asserts]
jsonpath "$.message" == "missing claim: accountId (header X-Account-Id)"

# A made up account header must not fill the gap: Gatekeeper removes it.
GET http://localhost:8080/v2/runbooks/restart-service
Authorization: Bearer {{acquired}}
X-Account-Id: acct-999
HTTP 422


# ---------- Lab 4: bad tokens ----------

# No token.
GET http://localhost:8080/v2/runbooks/restart-service
HTTP 401

# One extra character on the end changes the signature.
GET http://localhost:8080/v2/runbooks/restart-service
Authorization: Bearer {{alpha}}x
HTTP 401

# Expired an hour ago.
GET http://localhost:8080/v2/runbooks/restart-service
Authorization: Bearer {{expired}}
HTTP 401
[Asserts]
header "WWW-Authenticate" contains "Jwt expired"


# ---------- Lab 5: breaking change ----------

# v1 still works, and announces its retirement.
GET http://localhost:8080/v1/runbooks/restart-service
Authorization: Bearer {{alpha}}
HTTP 200
[Asserts]
header "Deprecation" == "@1795910400"
header "Sunset" == "Mon, 31 May 2027 23:59:59 GMT"
header "Link" == "</v2/runbooks/restart-service>; rel=\"successor-version\""
jsonpath "$.owner" == "platform-team"
jsonpath "$.ownerTeam" not exists

# v2 uses the new field name and has no retirement notice.
GET http://localhost:8080/v2/runbooks/restart-service
Authorization: Bearer {{alpha}}
HTTP 200
[Asserts]
header "Deprecation" not exists
header "Sunset" not exists
jsonpath "$.ownerTeam" == "platform-team"
jsonpath "$.owner" not exists


# ---------- Lab 6: release notes ----------

# No requests. Read CHANGELOG.md, or run:  gh release list
