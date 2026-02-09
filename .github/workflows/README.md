# CI/CD Workflows

- `ci-build.yml`: compile + unit tests
- `ci-contracts.yml`: GraphQL/Kafka contract gates
- `ci-integration.yml`: migration lint + Testcontainers integration
- `ci-security.yml`: dependency and secret scanning
- `cd-staging.yml`: staging deploy (lint + flyway migrate + apply + smoke + rollback)
