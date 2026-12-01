# AGENTS.md

Guidance for AI coding agents (Factory Droid and others) working in this repository.

## Project

Spring PetClinic: a Spring Boot MVC application (Java 17, Maven, Thymeleaf, Spring Data JPA).

- Controllers, entities and repositories live together by feature under
  `src/main/java/org/springframework/samples/petclinic/` (`owner/`, `vet/`, `system/`).
- Templates: `src/main/resources/templates/`. SQL schema and seed data: `src/main/resources/db/<database>/`.
- Tests: `src/test/java/...` (MockMvc controller tests, JPA tests, Testcontainers integration tests).

## Commands

- Format code (required, the build validates formatting): `./mvnw spring-javaformat:apply`
- Unit and slice tests: `./mvnw -B test`
- Full build: `./mvnw -B package`
- Never write plain-HTTP URLs (the insecure scheme) in any file; the nohttp checkstyle rule fails the build. Use https URLs or a bare host such as localhost:8080.

## Runtime and observability

The evaluation environment runs with `docker-compose.eval.yml` (profiles `postgres,eval`).

- Service name `petclinic`, environment `eval`, version = short git SHA of the deployed commit.
- Errors and releases: Sentry project for PetClinic, release `petclinic@<short-sha>`.
- Traces, logs and metrics: Datadog, `service:petclinic env:eval`.
- Business metrics: `petclinic.owner.search` (tag `outcome`: found/empty), `petclinic.visit.submitted`,
  `petclinic.visit.booked`.
- Logs are JSON (logstash format) and carry trace ids.

## How to work on incidents

1. Gather evidence first: the alert, error events, logs, metrics, and the deploys/commits around the start time.
2. Identify the commit that introduced the problem and explain the causal chain in the PR description.
3. Make the smallest safe fix. Prefer fixing forward; if you revert, explain why.
4. Add or update a test that fails before the fix and passes after it.
5. Run `./mvnw spring-javaformat:apply` and `./mvnw -B test` before finishing.
6. Do not change unrelated code, dependencies, CI workflows, or this file.

## How to work on issues

- Restate the acceptance criteria, then implement them with tests.
- If an issue is ambiguous, state your assumptions in the PR description instead of guessing silently.
