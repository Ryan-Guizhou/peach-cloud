import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import os from 'node:os';
import {execFileSync,spawnSync} from 'node:child_process';
import {fileURLToPath} from 'node:url';
const root=path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const read=p=>fs.readFileSync(path.join(root,p),'utf8');
test('standalone registry reuses data and does not require Harbor credentials',()=>{
 const compose=read('compose/devops/docker-compose.yml');
 assert.match(compose,/image: registry:3/);
 assert.match(compose,/name: peach-registry-data/);
 assert.match(compose,/OTEL_SDK_DISABLED: "true"/);
 assert.match(read('scripts/bootstrap/verify-infrastructure.sh'),/http:\/\/registry:5000\/v2\//);
 assert.doesNotMatch(read('scripts/ci/preflight.sh'),/docker login|HARBOR_/);
 assert.match(read('env/defaults.env'),/^PEACH_IMAGE_PREFIX=localhost:5000\/peach-cloud$/m);
 assert.doesNotMatch(read('Jenkinsfile'),/reconcile-runtime\.sh|HARBOR_/);
});
test('monitoring defaults to two containers and optional full stack uses Alloy',()=>{
 assert.match(read('env/defaults.env'),/^OBSERVABILITY_MODE=BASIC$/m);
 const compose=read('compose/observability/docker-compose.yml');
 assert.doesNotMatch(compose,/^  otel-collector:/m);
 assert.equal((compose.match(/profiles: \[full\]/g)||[]).length,3);
 assert.match(read('config/observability/alloy/config.alloy'),/otelcol.receiver.otlp/);
});
test('publish happens after image push and pull',()=>{
 const j=read('Jenkinsfile');
 assert.ok(j.indexOf("stage('Build and push backend images')")<j.indexOf("stage('Publish Nacos configuration')"));
 assert.ok(j.indexOf("stage('Publish Nacos configuration')")<j.indexOf("stage('Deploy applications')"));
 const p=read('scripts/deploy/publish-config.sh');
 assert.ok(p.indexOf('pull $SELECTED_SERVICES')<p.indexOf('init-nacos.sh'));
});
test('existing named volumes remain stable',()=>{
 const middleware=read('compose/middleware/docker-compose.yml');
 for(const v of ['peach-mysql-data','peach-redis-data','peach-mongo-data','peach-nacos-data','peach-rocketmq-store'])assert.ok(middleware.includes(v));
 const devops=read('compose/devops/docker-compose.yml');
 for(const v of ['peach-gitlab-config','peach-gitlab-data','peach-jenkins-data','peach-nexus-data'])assert.ok(devops.includes(v));
});
test('MinIO template is rendered only when enabled and credentials are complete',(t)=>{
 const tmp=fs.mkdtempSync(path.join(os.tmpdir(),'peach-minio-'));t.after(()=>fs.rmSync(tmp,{recursive:true,force:true}));
 const output=path.join(tmp,'store.yml'),script=path.join(root,'scripts/config/render-nacos-config.mjs'),template=path.join(root,'init/nacos/config/peach-store.yml');
 const args=[script,'--source',template,'--output',output];
 const env={...process.env,PEACH_STORAGE_PRIMARY:'minio',MINIO_ENABLED:'true',MINIO_ACCESS_KEY:'app-user',MINIO_SECRET_KEY:'app-password',MINIO_BUCKET:'peach-cloud'};
 execFileSync('node',args,{env});assert.match(fs.readFileSync(output,'utf8'),/type: MINIO/);
 assert.notEqual(spawnSync('node',args,{env:{...env,MINIO_ENABLED:'false'}}).status,0);
});

test('Nacos comparison uses the actual response file for both diff and read-back',()=>{
 const script=read('scripts/init/init-nacos.sh');
 assert.equal((script.match(/same_content "\$rendered" "\$existing_file"/g)||[]).length,2);
 assert.match(script,/read_attempt/);
 assert.doesNotMatch(script,/cmp -s "\$rendered"/);
});
