# 0002 Server-rendered Spring MVC with Thymeleaf and H2

Status: accepted (2026-12-08)

## Context

The application is a small data-entry tool: forms with many fields, an overview list, detail
pages, storage in a database.

## Decision

- Spring Boot 4 with Spring MVC and Thymeleaf templates; forms work without JavaScript.
- Layers per feature: `web` → `service` → `repository` → `domain`, `dto` for form and view
  objects. Enforced by `src/test/java/de/example/notes/ArchitectureTest.java`.
- H2 as a file database (`./data/`, git-ignored); tests use an in-memory database.

## Rejected alternatives

- A single-page frontend (React/Angular) with a REST API: more moving parts than a form tool needs.
- Vaadin: GUI fully in Java, but a large framework to learn for a few forms.

## Consequences

- H2 is for development and evaluation, not for production patient data. A production database is
  a separate decision.
