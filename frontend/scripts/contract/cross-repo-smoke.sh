#!/usr/bin/env bash
set -euo pipefail

BACKEND_DIR="${1:-${BACKEND_DIR:-$(cd "$(dirname "${BASH_SOURCE[0]}")/../../.." && pwd)}}"
COMPOSE_FILE="$BACKEND_DIR/deploy/local/docker-compose.yml"
JWT_SECRET="smoke-secret-32-bytes-minimum-value-1234567890"

if [[ ! -f "$COMPOSE_FILE" ]]; then
  echo "Backend compose file not found: $COMPOSE_FILE" >&2
  exit 1
fi

cleanup() {
  set +e
  if [[ -n "${BACKEND_PID:-}" ]]; then
    kill "$BACKEND_PID" >/dev/null 2>&1 || true
    wait "$BACKEND_PID" >/dev/null 2>&1 || true
  fi
  docker compose -f "$COMPOSE_FILE" down -v >/dev/null 2>&1 || true
}
trap cleanup EXIT

echo "[smoke] starting backend dependencies"
docker compose -f "$COMPOSE_FILE" up -d postgres kafka redis >/dev/null

echo "[smoke] waiting for postgres"
for _ in $(seq 1 60); do
  if docker compose -f "$COMPOSE_FILE" exec -T postgres pg_isready -U agentic -d agentic >/dev/null 2>&1; then
    break
  fi
  sleep 2
done

echo "[smoke] starting backend app via spring-boot:run"
(
  cd "$BACKEND_DIR"
  mvn -B -ntp -pl backend-app -am -DskipTests install >/tmp/agentic-backend-build.log 2>&1
  DB_URL='jdbc:postgresql://localhost:5432/agentic' \
  DB_USERNAME='agentic' \
  DB_PASSWORD='agentic' \
  KAFKA_BOOTSTRAP_SERVERS='localhost:9092' \
  REDIS_HOST='localhost' \
  REDIS_PORT='6379' \
  BACKEND_JWT_SECRET="$JWT_SECRET" \
  BACKEND_KAFKA_SIGNING_SECRET='smoke-kafka-signing-secret-32-bytes-123456' \
  mvn -B -ntp -f backend-app/pom.xml spring-boot:run \
    -Dspring-boot.run.jvmArguments='-Dserver.port=18080 -Dspring.profiles.active=local' \
    >/tmp/agentic-backend-smoke.log 2>&1
) &
BACKEND_PID=$!

echo "[smoke] waiting for backend health"
for _ in $(seq 1 90); do
  if curl -fsS "http://127.0.0.1:18080/actuator/health" >/dev/null 2>&1; then
    break
  fi
  sleep 2
done

JWT_TOKEN=$(JWT_SECRET="$JWT_SECRET" node - <<'NODE'
const crypto = require('node:crypto');
const b64u = (obj) => Buffer.from(JSON.stringify(obj)).toString('base64url');
const header = { alg: 'HS256', typ: 'JWT' };
const now = Math.floor(Date.now() / 1000);
const payload = {
  sub: 'smoke-user',
  org_id: '11111111-1111-1111-1111-111111111111',
  roles: ['ADMIN', 'OPERATOR', 'VIEWER'],
  aud: ['backend'],
  locale: 'en',
  iat: now,
  exp: now + 3600,
};
const secret = process.env.JWT_SECRET;
const unsigned = `${b64u(header)}.${b64u(payload)}`;
const signature = crypto.createHmac('sha256', secret).update(unsigned).digest('base64url');
process.stdout.write(`${unsigned}.${signature}`);
NODE
)

QUERY_RESPONSE=$(curl -sS -X POST "http://127.0.0.1:18080/graphql" \
  -H "content-type: application/json" \
  -H "Authorization: Bearer ${JWT_TOKEN}" \
  -H "X-Org-Id: 11111111-1111-1111-1111-111111111111" \
  -H "X-User-Id: smoke-user" \
  -H "X-GraphQL-Operation-Type: query" \
  -d '{"query":"query ViewerContext { viewerContext { userId orgId roles locale } }"}')

echo "$QUERY_RESPONSE" | grep -q 'viewerContext'

MUTATION_RESPONSE=$(curl -sS -X POST "http://127.0.0.1:18080/graphql" \
  -H "content-type: application/json" \
  -H "Authorization: Bearer ${JWT_TOKEN}" \
  -H "X-Org-Id: 11111111-1111-1111-1111-111111111111" \
  -H "X-User-Id: smoke-user" \
  -H "X-GraphQL-Operation-Type: mutation" \
  -d '{"query":"mutation SubmitExecution($input: SubmitExecutionInput!) { submitExecution(input: $input) { id state } }","variables":{"input":{"orgId":"11111111-1111-1111-1111-111111111111","projectId":"22222222-2222-2222-2222-222222222222","taskType":"SMOKE_TASK","payload":"{}"}}}')

echo "$MUTATION_RESPONSE" | grep -q 'submitExecution'

TEAM_RESPONSE=$(curl -sS -X POST "http://127.0.0.1:18080/graphql" \
  -H "content-type: application/json" \
  -H "Authorization: Bearer ${JWT_TOKEN}" \
  -H "X-Org-Id: 11111111-1111-1111-1111-111111111111" \
  -H "X-User-Id: smoke-user" \
  -H "X-GraphQL-Operation-Type: mutation" \
  -d '{"query":"mutation CreateTeam($input: CreateTeamInput!) { createTeam(input: $input) { id name } }","variables":{"input":{"orgId":"11111111-1111-1111-1111-111111111111","projectId":"22222222-2222-2222-2222-222222222222","name":"Smoke Team","defaultMode":"AUTO","riskLevel":"MEDIUM"}}}')

echo "$TEAM_RESPONSE" | grep -q 'createTeam'
TEAM_ID=$(echo "$TEAM_RESPONSE" | node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>{const j=JSON.parse(s);process.stdout.write(j.data.createTeam.id);});')

AGENT_RESPONSE=$(curl -sS -X POST "http://127.0.0.1:18080/graphql" \
  -H "content-type: application/json" \
  -H "Authorization: Bearer ${JWT_TOKEN}" \
  -H "X-Org-Id: 11111111-1111-1111-1111-111111111111" \
  -H "X-User-Id: smoke-user" \
  -H "X-GraphQL-Operation-Type: mutation" \
  -d "{\"query\":\"mutation CreateAgent(\$input: CreateAgentInput!) { createAgent(input: \$input) { id name } }\",\"variables\":{\"input\":{\"orgId\":\"11111111-1111-1111-1111-111111111111\",\"teamId\":\"${TEAM_ID}\",\"name\":\"Smoke Agent\",\"agentType\":\"BACKEND_DEV\",\"modelProfile\":\"gpt-5\",\"toolAllowlist\":[\"read.fs\",\"search.code\",\"test.run\"],\"active\":true}}}")

echo "$AGENT_RESPONSE" | grep -q 'createAgent'
AGENT_ID=$(echo "$AGENT_RESPONSE" | node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>{const j=JSON.parse(s);process.stdout.write(j.data.createAgent.id);});')

TASK_RESPONSE=$(curl -sS -X POST "http://127.0.0.1:18080/graphql" \
  -H "content-type: application/json" \
  -H "Authorization: Bearer ${JWT_TOKEN}" \
  -H "X-Org-Id: 11111111-1111-1111-1111-111111111111" \
  -H "X-User-Id: smoke-user" \
  -H "X-GraphQL-Operation-Type: mutation" \
  -d "{\"query\":\"mutation CreateTask(\$input: CreateTaskInput!) { createTask(input: \$input) { id status } }\",\"variables\":{\"input\":{\"orgId\":\"11111111-1111-1111-1111-111111111111\",\"projectId\":\"22222222-2222-2222-2222-222222222222\",\"teamId\":\"${TEAM_ID}\",\"title\":\"Smoke Task\",\"description\":\"backend integration\",\"mode\":\"AUTO\",\"riskLevel\":\"MEDIUM\",\"requiresApproval\":false}}}")

echo "$TASK_RESPONSE" | grep -q 'createTask'
TASK_ID=$(echo "$TASK_RESPONSE" | node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>{const j=JSON.parse(s);process.stdout.write(j.data.createTask.id);});')

ASSIGN_RESPONSE=$(curl -sS -X POST "http://127.0.0.1:18080/graphql" \
  -H "content-type: application/json" \
  -H "Authorization: Bearer ${JWT_TOKEN}" \
  -H "X-Org-Id: 11111111-1111-1111-1111-111111111111" \
  -H "X-User-Id: smoke-user" \
  -H "X-GraphQL-Operation-Type: mutation" \
  -d "{\"query\":\"mutation AssignTask(\$input: AssignTaskInput!) { assignTask(input: \$input) { id assigneeAgentId } }\",\"variables\":{\"input\":{\"taskId\":\"${TASK_ID}\",\"agentId\":\"${AGENT_ID}\"}}}")

echo "$ASSIGN_RESPONSE" | grep -q 'assignTask'

RUN_RESPONSE=$(curl -sS -X POST "http://127.0.0.1:18080/graphql" \
  -H "content-type: application/json" \
  -H "Authorization: Bearer ${JWT_TOKEN}" \
  -H "X-Org-Id: 11111111-1111-1111-1111-111111111111" \
  -H "X-User-Id: smoke-user" \
  -H "X-GraphQL-Operation-Type: mutation" \
  -d "{\"query\":\"mutation RunTask(\$input: RunTaskInput!) { runTask(input: \$input) { id status } }\",\"variables\":{\"input\":{\"taskId\":\"${TASK_ID}\"}}}")

echo "$RUN_RESPONSE" | grep -q 'runTask'

PLAN_RESPONSE=$(curl -sS -X POST "http://127.0.0.1:18080/graphql" \
  -H "content-type: application/json" \
  -H "Authorization: Bearer ${JWT_TOKEN}" \
  -H "X-Org-Id: 11111111-1111-1111-1111-111111111111" \
  -H "X-User-Id: smoke-user" \
  -H "X-GraphQL-Operation-Type: query" \
  -d "{\"query\":\"query ExecutionPlan(\$taskId: ID!) { executionPlan(taskId: \$taskId) { id taskId planVersion steps { id stepNo title } } }\",\"variables\":{\"taskId\":\"${TASK_ID}\"}}")

echo "$PLAN_RESPONSE" | grep -q 'executionPlan'

echo "[smoke] backend + frontend contract smoke passed"
