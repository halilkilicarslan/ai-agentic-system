import { createHash } from 'node:crypto';
import { readFile, writeFile } from 'node:fs/promises';

const operationsPath = new URL('../../src/lib/graphql/operations.ts', import.meta.url);
const outputPath = new URL('../../pq-manifest.json', import.meta.url);

const content = await readFile(operationsPath, 'utf8');
const regex = /export const\s+(\w+)\s*=\s*gql`([\s\S]*?)`;/g;

const queries = [];
let match;
while ((match = regex.exec(content)) !== null) {
  const name = match[1];
  const body = match[2].trim();
  const operationType = body.startsWith('mutation') ? 'mutation' : 'query';
  const hash = createHash('sha256').update(`${name}:${body}`).digest('hex');
  queries.push({ name, hash, operationType });
}
queries.sort((a, b) => a.name.localeCompare(b.name));

const buildId = Number(process.env.BUILD_ID ?? `${Date.now()}`);
const manifest = {
  schema_version: '1.0.0',
  build_id: buildId,
  generated_at: new Date().toISOString(),
  queries,
  signature: process.env.PQ_SIGNATURE ?? 'unsigned-local',
  kid: process.env.PQ_KID ?? 'dev-kid',
};

await writeFile(outputPath, `${JSON.stringify(manifest, null, 2)}\n`, 'utf8');
console.log(`wrote ${queries.length} queries to pq-manifest.json`);
