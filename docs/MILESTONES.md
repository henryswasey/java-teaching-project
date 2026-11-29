# Milestones

## 2026-11-29: Build step 2, tool service

Added the version 1 runbook endpoint on port 8081, a health check through Actuator, three API tests and a GitHub Actions build. Called the running service directly and got the expected 200 and 404 results.

## 2026-11-29: Build step 1, scaffold

Generated both modules with start.spring.io, placed them under one parent build and added the changelog. `./mvnw clean verify` passed with one startup test in each module.

## 2026-11-29: Setup

Installed Java 21, created the project files and published the repo.
