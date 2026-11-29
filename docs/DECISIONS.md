# Decisions

Newest first.

## 2026-11-29: Docker Compose

| Option for building images | Verdict |
|---|---|
| A Dockerfile that copies the JAR built by Maven onto a Java 21 runtime image | Chosen. Short and easy to explain |
| A multi-stage Dockerfile that also runs the Maven build | Passed over. One command, but slower, and it downloads libraries again |
| `./mvnw spring-boot:build-image` | Passed over. No Dockerfile, but it hides the steps and needs a separate builder image |
| Jib | Passed over. Another build plugin to learn |

1. Base image: `eclipse-temurin:21-jre`, pinned by digest, so it changes only on purpose. Updating it, including for security fixes, is then a deliberate task.
2. Containers run as a user that is not root.
3. Only Gatekeeper publishes a port, on 127.0.0.1. Inside containers it listens on 0.0.0.0. The service also listens on all addresses of its container, and is private because its port is not published.
4. The secret comes from `.env`, which Git and the image build both ignore. It is passed to Gatekeeper as an environment variable, which is acceptable for teaching. People who can control Docker can read it.
5. `.env.example` is blank, so copying it unchanged cannot start Gatekeeper with a published secret.
6. Only the tool service has a health check. Gatekeeper has no health endpoint, so the lab checks retry while it starts.

## 2026-11-29: Tool for lab checks

| Option | Verdict |
|---|---|
| Hurl 8.1.0 (Apache-2.0, from Homebrew) | Chosen. Requests and expected results in one readable file, and it reports pass or fail |
| A bash and curl script | Passed over. No install, but the checking code would be custom and harder to read |
| `requests.http` with an editor extension | Passed over. No suitable extension was installed, and automatic checks depend on the extension |

1. The file is `labs/requests.hurl` rather than the `requests.http` named in the project spec.
2. Direct calls to the service are in a separate file, because they should stop working once port 8081 is private.
3. Saved tokens are marked `redact`, which hid them in Hurl's most detailed log.

## 2026-11-29: Build cache

| Option | Verdict |
|---|---|
| `actions/cache` with `restore-keys` | Chosen. After a build file change it falls back to the most recent cache |
| The cache setting built into `actions/setup-java` | Replaced. In four runs where a `pom.xml` changed, it restored no library cache |

This reduces how much a release build downloads. It does not remove the chance of a rate limit.

## 2026-11-29: Releases and API versions

1. `v1.0.0` is the system with only `/v1`. Adding `/v2` beside it is `v1.1.0`, because existing callers keep working. `v2.0.0` will be the release that removes `/v1`. This differs from the original project spec, which gave `/v2` the number `v2.0.0`.
2. A release is tagged only after the GitHub build passes on that commit.
3. Maven's version matches the tag at release time and ends in `-SNAPSHOT` in between. It is set with the Maven Versions plugin.
4. JAR files have fixed names, so run commands do not change between releases.
5. `/v1` is deprecated on 2026-11-29 with a sunset of 2027-05-31, about six months of overlap. Header formats follow RFC 9745 (Deprecation) and RFC 8594 (Sunset), and `Link` with `successor-version` points to the replacement.
6. The headers are added in one interceptor, so errors under `/v1` carry them too.
7. Release notes come from the changelog section as it was at the tag, so the two cannot disagree.
8. If a release build fails for an outside reason, rerun it on the same commit. Never tag a commit without a passing build.

## 2026-11-29: Identity headers

| Option | Verdict |
|---|---|
| A Gateway global filter that removes, then adds, the headers | Chosen. It runs only for forwarded requests and can read the verified token |
| Gateway's built in add and remove header settings in YAML | Passed over. Taking values from token claims needs code |

1. `X-Account-Id` comes from `accountId`, and `X-Agent-Id` from `sub`.
2. Caller supplied copies are always removed, including when the token has no `accountId`. The filter sets its run order explicitly, because its default order tied with Gateway's sending step.
3. The service requires only `X-Account-Id`. It checks this in one interceptor, so later API versions are covered too.
4. The 422 body is written explicitly, because Spring leaves error messages out by default.
5. Not changed: this step does not remove the `Authorization` header before forwarding. Whether a service should receive the token is a question for a real proxy team.

## 2026-11-29: Allowlist

| Option | Verdict |
|---|---|
| A small filter inside Spring Security that reads `allowlist.yml` | Chosen. One place holds the rules and gives each 403 its reason |
| Gateway route predicates as the allowlist | Passed over. An unlisted path would get 404, with no reason, and tool approval would live elsewhere |
| Spring Security path rules written in Java | Passed over. Changing the list would mean changing code |

1. Deny by default. A request needs a listed method and path, and the agent's `scopes` claim must include that entry's tool.
2. Spring Boot reads the file into typed settings, so there is no custom file parsing. A half written entry stops startup.
3. The token check runs first, so a caller without a valid token learns nothing about the list.
4. Method names are converted to capitals, because a lowercase entry would silently never match.
5. The file is packaged in the JAR. A change needs a reviewed commit, a rebuild and a restart.

## 2026-11-29: Tokens and login

1. Claims: `sub`, `accountId`, `scopes` (the tools an agent is approved to use) and `exp`. The name `scopes` follows the project spec. Spring Security reads `scope` or `scp` as permissions by default, so using `scopes` for permissions would need extra setup.
2. Every token must have `exp`. Spring Security's default checks reject expired tokens but accept a token with no expiry, so Gatekeeper adds that rule.
3. The default 60 second allowance for clock differences stays.
4. Gatekeeper fails closed: it will not start without a secret of at least 32 bytes.
5. CSRF protection is off, because callers send bearer tokens that a browser does not attach by itself.
6. The mock login has no password, so Gatekeeper listens only on 127.0.0.1 unless `SERVER_ADDRESS` is set.

## 2026-11-29: Toolchain

| Need | Choice | Passed over | Why |
|---|---|---|---|
| Java | Java 21 from Homebrew | Newer Java releases | The project spec names 21 |
| Framework | Spring Boot 4.1.3 with Spring Cloud 2025.1.5 | Boot 3.x (open source support ended 2026-06-30), 4.0.x (ends 2026-12-31), 4.2.0 (released this month) | Supported and compatible according to start.spring.io. Test built on 2026-11-29 |
| Project setup | start.spring.io, with its Maven wrapper | Hand written build files, a separate Maven install | It picks matching package names |
| Proxy | Spring Cloud Gateway, WebFlux version | Its Web MVC version, Kong, Envoy | The spec names it, and its filters are clear to teach |
| Tokens | Nimbus through Spring Security | jjwt | Built in support for checking tokens |
| Mock login | One endpoint inside Gatekeeper | mock-oauth2-server, Spring Authorization Server | Less to set up and explain |

## 2026-11-29: Scope and repo

1. Theme: AI Agent Tool Gateway. It ties a security proxy to AI governance.
2. The repo is public, to build in the open. MIT license.
3. Gatekeeper must remove caller supplied identity headers, and port 8081 stays private in Docker Compose. Without both, a caller could fake an identity.
4. Adding `/v2` while `/v1` still works breaks no existing caller, so under semantic versioning it is a minor release. Removing `/v1` is the major release. Final release numbers are decided at build step 7.
