# Decisions

Newest first.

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
