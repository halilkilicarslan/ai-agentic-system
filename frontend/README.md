# Agentic System Frontend

Control-plane SPA for Agentic backend (v3.2/v3.3 aligned).

## UI Stack

- `shadcn-vue@2.4.3`
- `tailwindcss@4.1.18`
- `Vue 3 + Vite + TypeScript`

## Local

1. `npm ci`
2. `npm run pq:manifest`
3. `npm run dev`

Default backend proxy target: `http://localhost:18080`.

Auth mode:
- `VITE_AUTH_MODE=dev-jwt` (default)
- `VITE_AUTH_MODE=oidc` with `VITE_OIDC_ISSUER` and `VITE_OIDC_CLIENT_ID`

## Header Contract

Every GraphQL request sends:

- `Authorization: Bearer <token>`
- `X-Org-Id`
- `X-User-Id`
- `X-GraphQL-Operation-Type`
- `X-Correlation-Id`
- `X-PQ-Hash` (required in staging/prod or when `VITE_REQUIRE_PQ=true`)

## RBAC

- `VIEWER`: read-only screens
- `OPERATOR`: execution/legal-hold actions
- `ADMIN`: provider policy + PQ publish/switch + all operator actions

## Quality Gates

- `npm run lint`
- `npm run test`
- `npm run e2e`
- `npm run contract:check`
- `npm run pq:manifest`
- `bash scripts/contract/cross-repo-smoke.sh ..`
