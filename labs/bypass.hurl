# The bypass: calling the tool service directly, around Gatekeeper.
# Run with:  hurl --test labs/bypass.hurl
#
# These pass only when the service runs directly on your computer. Once Docker
# Compose keeps port 8081 private, this file is expected to FAIL to connect.

# Without an account header, the service refuses.
GET http://localhost:8081/v2/runbooks/restart-service
HTTP 422

# With a made up header, the service believes it. This is the risk, not a feature.
GET http://localhost:8081/v2/runbooks/restart-service
X-Account-Id: acct-999
HTTP 200
