import { readFile } from 'node:fs/promises';

const operationsPath = new URL('../../src/lib/graphql/operations.ts', import.meta.url);
const manifestPath = new URL('../../pq-manifest.json', import.meta.url);

const operations = await readFile(operationsPath, 'utf8');
const manifest = await readFile(manifestPath, 'utf8').catch(() => '{}');

const operationNames = [...operations.matchAll(/export const\s+(\w+)\s*=\s*gql`/g)].map((item) => item[1]);
const parsedManifest = JSON.parse(manifest);
const manifestNames = (parsedManifest.queries ?? []).map((item) => item.name);

const missing = operationNames.filter((item) => !manifestNames.includes(item));
if (missing.length > 0) {
  console.error(`pq-manifest is missing operations: ${missing.join(', ')}`);
  process.exit(1);
}

console.log('operation validation passed');
