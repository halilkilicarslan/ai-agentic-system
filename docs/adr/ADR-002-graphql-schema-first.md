# ADR-002: GraphQL Schema-First

## Status
Accepted

## Context
The platform requires strict compatibility checks and explicit API evolution policy.

## Decision
Use schema-first GraphQL as source of truth. Runtime wiring and resolvers map to SDL.

## Consequences
- Enables schema gate checks and release discipline.
- Requires explicit scalar wiring and resolver alignment.
