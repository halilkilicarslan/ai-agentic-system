import { access, readFile } from 'node:fs/promises';

const pinnedPath = new URL('../../contracts/backend/schema.graphqls', import.meta.url);
const backendSchemaPath = process.env.BACKEND_SCHEMA_PATH;

const pinned = await readFile(pinnedPath, 'utf8');

if (!backendSchemaPath) {
  console.warn('BACKEND_SCHEMA_PATH not set. Skipping live schema drift check and using pinned snapshot only.');
  if (!pinned.includes('type Query')) {
    console.error('pinned schema is invalid');
    process.exit(1);
  }
  process.exit(0);
}

const backendUrl = new URL(`file://${backendSchemaPath}`);
await access(backendUrl);
const latest = await readFile(backendUrl, 'utf8');

if (pinned !== latest) {
  console.error('schema drift detected between pinned and backend schema');
  process.exit(1);
}

console.log('schema drift check passed');
