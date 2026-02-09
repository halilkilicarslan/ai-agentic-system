# ADR-001: Multi-Module Backend Architecture

## Status
Accepted

## Context
Backend is greenfield and must support strict contracts, migrations, and staged rollout.

## Decision
Use Maven multi-module structure:
- contracts
- domain
- adapters
- app
- e2e-tests

## Consequences
- Clear boundaries for testing and ownership.
- CI can run contract and domain checks independently.
- Additional coordination is needed for cross-module refactors.
