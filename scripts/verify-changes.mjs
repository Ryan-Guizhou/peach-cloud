#!/usr/bin/env node
import { spawnSync } from 'node:child_process';

const commands = [
  ['node', ['scripts/check-utf8.mjs']],
  ['node', ['scripts/check-agent-governance.mjs']],
  ['node', ['.agents/skills/using-peach-java-engineering/scripts/validate-rules.mjs']],
  ['node', ['--test', '.agents/skills/using-peach-java-engineering/tests/rules.test.mjs', '.agents/skills/using-peach-java-engineering/tests/scanner-regression.test.mjs', 'scripts/check-code-quality.test.mjs']],
  ['node', ['scripts/check-code-quality.mjs']],
  ['node', ['scripts/check-starter-layout.mjs']],
  ['node', ['scripts/check-spring-configuration-metadata.mjs']],
  ['node', ['scripts/check-redis-legacy-deps.mjs']],
  ['node', ['scripts/check-spring-wiring.mjs']],
  ['node', ['scripts/check-readme-sync.mjs']],
  ['node', ['scripts/check-docs.mjs']],
  ['node', ['scripts/sync-database-sql.mjs', '--check']],
  ['node', ['--test', 'scripts/sync-database-sql.test.mjs']],
  ['git', ['diff', '--check']],
];

for (const [cmd, args] of commands) {
  console.log(`\n[verify] ${cmd} ${args.join(' ')}`);
  const result = spawnSync(cmd, args, { stdio: 'inherit', shell: false });
  if (result.status !== 0) process.exit(result.status ?? 1);
}

console.log('\n[verify] repository gates passed. Run the affected Maven/npm behavior checks when source behavior changed.');
