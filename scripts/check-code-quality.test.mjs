import assert from 'node:assert/strict';
import { execFileSync, spawnSync } from 'node:child_process';
import { mkdtempSync, mkdirSync, writeFileSync, readFileSync, rmSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';
import test from 'node:test';
import { collectChanges, compareFindings, inspectSource, runQualityCheck } from './check-code-quality.mjs';

const script = fileURLToPath(new URL('./check-code-quality.mjs', import.meta.url));
const header = `/**
 * 验证质量门禁对真实 Git 变更的识别。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 12:00
 */`;
const goodJava = `${header}\npublic class Example {\n}\n`;

function repository(run) {
    const cwd = mkdtempSync(join(tmpdir(), 'peach-quality-'));
    const git = (...args) => execFileSync('git', args, { cwd, encoding: 'utf8', stdio: ['ignore', 'pipe', 'pipe'] }).trim();
    const put = (path, text = goodJava) => {
        mkdirSync(dirname(join(cwd, path)), { recursive: true });
        writeFileSync(join(cwd, path), text);
    };
    try {
        git('init', '-q');
        git('config', 'user.name', 'Quality Test');
        git('config', 'user.email', 'quality@example.invalid');
        put('peach-test/src/main/java/Existing.java');
        put('.gitignore', 'runtime/\n');
        git('add', '.');
        git('commit', '-qm', 'initial');
        return run({ cwd, git, put });
    } finally {
        assert.ok(resolve(cwd).startsWith(resolve(tmpdir()) + '\\') || resolve(cwd).startsWith(resolve(tmpdir()) + '/'));
        rmSync(cwd, { recursive: true, force: true });
    }
}

test('changes union committed, staged, unstaged and untracked paths', () => repository(({ cwd, git, put }) => {
    const base = git('rev-parse', 'HEAD');
    put('peach-test/Committed.java'); git('add', '.'); git('commit', '-qm', 'committed');
    put('peach-test/Staged.java'); git('add', 'peach-test/Staged.java');
    put('peach-test/src/main/java/Existing.java', `${goodJava}\n`);
    put('peach-test/Untracked.java');
    put('runtime/Ignored.java', 'class Bad {}');
    const changes = collectChanges({ cwd, base });
    assert.deepEqual(changes.files, ['peach-test/Committed.java', 'peach-test/Staged.java', 'peach-test/Untracked.java', 'peach-test/src/main/java/Existing.java'].sort());
}));

test('missing explicit baseline fails instead of silently scanning zero paths', () => repository(({ cwd }) => {
    assert.throws(() => collectChanges({ cwd, base: 'missing-quality-base' }), /baseline|revision|commit/i);
}));

test('the initial push event compares tracked sources against an empty history', () => repository(({ cwd }) => {
    const changes = collectChanges({ cwd, base: '0'.repeat(40) });
    assert.equal(changes.base, null);
    assert.ok(changes.files.includes('peach-test/src/main/java/Existing.java'));
    assert.equal(runQualityCheck({ cwd, base: '0'.repeat(40) }).blocking.length, 0);
}));

test('renamed paths retain their previous source for debt comparison and deletions are omitted', () => repository(({ cwd, git, put }) => {
    put('peach-test/Delete.java', goodJava.replace('class Example', 'class Delete')); git('add', '.'); git('commit', '-qm', 'extra');
    git('mv', 'peach-test/src/main/java/Existing.java', 'peach-test/Renamed.java');
    git('rm', 'peach-test/Delete.java');
    const changes = collectChanges({ cwd, base: 'HEAD' });
    assert.deepEqual(changes.files, ['peach-test/Renamed.java']);
    assert.equal(changes.previousPaths['peach-test/Renamed.java'], 'peach-test/src/main/java/Existing.java');
}));

test('duplicate violations use multiplicity and line shifts do not create new debt', () => {
    const finding = (line) => ({ file: 'A.java', line, rule: 'java.blocks', message: `line ${line} puts a statement on the control-flow line`, severity: 'error' });
    assert.equal(compareFindings([finding(12)], [finding(3)]).length, 0);
    assert.equal(compareFindings([finding(12), finding(14)], [finding(3)]).length, 1);
});

test('diverged event tips include a fix lost from the previous baseline', () => repository(({ cwd, git, put }) => {
    const path = 'peach-test/src/main/java/Existing.java';
    put(path, 'class Example {}\n'); git('add', '.'); git('commit', '-qm', 'old debt');
    const ancestor = git('rev-parse', 'HEAD');
    put(path, goodJava); git('add', '.'); git('commit', '-qm', 'fixed baseline');
    const base = git('rev-parse', 'HEAD');
    git('checkout', '--detach', ancestor);
    put('README.md', 'A different branch tip\n'); git('add', '.'); git('commit', '-qm', 'diverged tip');
    const report = runQualityCheck({ cwd, base });
    assert.ok(report.changedFiles.includes(path));
    assert.ok(report.blocking.some(x => x.file === path));
}));

test('fixing one old whitespace issue cannot cancel a new one on another line', () => repository(({ cwd, git, put }) => {
    const path = 'peach-test/src/main/java/Existing.java';
    put(path, `${header}\nclass Example {\n    int first; \n    int second;\n}\n`); git('add', '.'); git('commit', '-qm', 'one old whitespace issue');
    put(path, `${header}\nclass Example {\n    int first;\n    int second; \n}\n`);
    const issues = runQualityCheck({ cwd, base: 'HEAD' }).blocking.filter(x => x.message === 'Trailing whitespace');
    assert.equal(issues.length, 1);
    assert.equal(issues[0].line, 9);
}));

test('new diagnostics point to the added line instead of the shifted historical line', () => repository(({ cwd, git, put }) => {
    const path = 'peach-test/src/main/java/Existing.java';
    put(path, `${header}\nclass Example {\n    int oldField; \n}\n`); git('add', '.'); git('commit', '-qm', 'one old whitespace issue');
    put(path, `${header}\nclass Example {\n    int newField; \n    int oldField; \n}\n`);
    const issues = runQualityCheck({ cwd, base: 'HEAD' }).blocking.filter(x => x.message === 'Trailing whitespace');
    assert.equal(issues.length, 1);
    assert.equal(issues[0].line, 8);
}));

test('unchanged file-wide EOF debt is not newly introduced by editing another line', () => repository(({ cwd, git, put }) => {
    const path = 'peach-test/src/main/resources/application.yml';
    put(path, 'enabled: true'); git('add', '.'); git('commit', '-qm', 'old missing newline');
    put(path, 'enabled: false');
    assert.ok(!runQualityCheck({ cwd, base: 'HEAD' }).blocking.some(x => x.message === 'File must end with a newline'));
}));

test('POM diagnostics retain their real location across multi-line comments and root edits', () => repository(({ cwd, git, put }) => {
    const path = 'peach-test/pom.xml';
    const parent = '<parent>\n<groupId>com.peach</groupId>\n<artifactId>peach-test</artifactId>\n<version>1.0.0</version>\n</parent>';
    put(path, `<project>\n${parent}\n</project>\n`); git('add', '.'); git('commit', '-qm', 'old parent contract');
    put(path, `<project xmlns="urn:test">\n${parent}\n</project>\n`);
    assert.ok(!runQualityCheck({ cwd, base: 'HEAD' }).blocking.some(x => x.rule === 'maven.revision'));
    const xml = '<project>\n<!--\ncomment\n-->\n<dependencies>\n<dependency><groupId>com.peach</groupId><artifactId>peach-demo-quickstart</artifactId></dependency>\n</dependencies>\n</project>\n';
    assert.equal(inspectSource(xml, path).find(x => x.rule === 'starter.dependency-direction').line, 6);
}));

test('a newly added tab is not hidden by another historical tab', () => repository(({ cwd, git, put }) => {
    const path = 'peach-test/src/main/java/Existing.java';
    put(path, `${header}\nclass Example {\n\tint oldField;\n    int second;\n}\n`); git('add', '.'); git('commit', '-qm', 'one old tab');
    put(path, `${header}\nclass Example {\n\tint oldField;\n\tint second;\n}\n`);
    assert.ok(runQualityCheck({ cwd, base: 'HEAD' }).blocking.some(x => x.message.includes('tab indentation') && x.line === 9));
}));

test('semantic SQL and extraction candidates stay visible without becoming automatic violations', () => {
    const xml = `<mapper><select id="find" resultType="UserDO">SELECT ID FROM T</select></mapper>`;
    assert.ok(inspectSource(xml, 'peach-test/src/main/resources/UserDao.xml').some(x => x.severity === 'review' && x.rule === 'dao.peach-dao'));
    const java = `${header}\nclass Example {\n    void run() {\n        forward();\n    }\n    private void forward() {\n        target();\n    }\n}`;
    assert.ok(inspectSource(java, 'peach-test/Example.java').some(x => x.severity === 'review' && x.rule === 'quality.method-extraction'));
    const constructor = `${header}\nclass Example {\n    private Example() {\n        throw new IllegalStateException();\n    }\n}`;
    assert.ok(!inspectSource(constructor, 'peach-test/Example.java').some(x => x.rule === 'quality.method-extraction'));
});

test('method references are counted as uses and prevent a false single-use warning', () => {
    const source = `${header}\nclass Example {\n    void run() {\n        forward();\n        tasks.forEach(this::forward);\n    }\n    private void forward() {\n        target();\n    }\n}`;
    assert.ok(!inspectSource(source, 'peach-test/Example.java').some(x => x.rule === 'quality.method-extraction'));
});

test('a short method safety contract remains reviewable without blocking correct code', () => {
    const source = `${header}\nclass Example {\n    /**\n     * 空值保持原值，非空秘密完全遮蔽。\n     */\n    public String mask(String value) {\n        return value == null ? null : "****";\n    }\n}\n`;
    const findings = inspectSource(source, 'peach-test/Example.java');
    assert.ok(findings.some(x => x.rule === 'javadoc.local-method' && x.severity === 'review'));
    assert.ok(!findings.some(x => x.severity === 'error'));
});

test('new invalid files block while unchanged historical debt remains reported', () => repository(({ cwd, git, put }) => {
    put('peach-test/Legacy.java', 'class Legacy {}\n'); git('add', '.'); git('commit', '-qm', 'legacy');
    put('peach-test/New.java', 'class New {}\n');
    const report = runQualityCheck({ cwd, base: 'HEAD' });
    assert.ok(report.blocking.some(x => x.file === 'peach-test/New.java'));
    assert.ok(!report.blocking.some(x => x.file === 'peach-test/Legacy.java'));
    assert.ok(report.findings.some(x => x.file === 'peach-test/Legacy.java'));
}));

test('strict corrected files cannot hide existing debt behind a comparison', () => repository(({ cwd, git, put }) => {
    put('peach-test/Legacy.java', 'class Legacy {}\n'); git('add', '.'); git('commit', '-qm', 'legacy');
    const report = runQualityCheck({ cwd, base: 'HEAD', files: ['peach-test/Legacy.java'] });
    assert.ok(report.blocking.some(x => x.file === 'peach-test/Legacy.java'));
}));

test('POM contracts and whitespace checks do not emit secret values', () => {
    const pom = '<project><parent><groupId>com.peach</groupId><artifactId>peach-test</artifactId><version>1.0.0</version></parent></project>\n';
    assert.ok(inspectSource(pom, 'peach-test/pom.xml').some(x => x.rule === 'maven.revision' && x.severity === 'error'));
    const source = 'password: fixture-sensitive-value\n';
    const results = inspectSource(source, 'peach-test/src/main/resources/application.yml');
    assert.ok(results.some(x => x.rule === 'security.key-source'));
    assert.ok(!JSON.stringify(results).includes('fixture-sensitive-value'));
});

test('dependency management entries are not mistaken for production quickstart dependencies', () => {
    const managed = '<project><dependencyManagement><dependencies><dependency><groupId>com.peach</groupId><artifactId>peach-demo-quickstart</artifactId></dependency></dependencies></dependencyManagement></project>\n';
    assert.ok(!inspectSource(managed, 'peach-dependencies/pom.xml').some(x => x.rule === 'starter.dependency-direction'));
    const dependency = '<project><dependencies><dependency><groupId>com.peach</groupId><artifactId>peach-demo-quickstart</artifactId></dependency></dependencies></project>\n';
    assert.ok(inspectSource(dependency, 'peach-test/pom.xml').some(x => x.rule === 'starter.dependency-direction'));
    const external = dependency.replace('com.peach', 'org.example').replace('</artifactId>', '</artifactId><scope>test</scope>');
    assert.ok(!inspectSource(external, 'peach-test/pom.xml').some(x => x.rule === 'starter.dependency-direction'));
});

test('root POM and related Nacos configuration participate in the repository scan', () => repository(({ cwd, put }) => {
    put('pom.xml', '<project/>\n');
    put('deploy/nacos/config/peach-auth.yml', 'password: fixture-value\n');
    const report = runQualityCheck({ cwd, base: 'HEAD' });
    assert.ok(report.changedFiles.includes('pom.xml'));
    assert.ok(report.findings.some(x => x.file === 'deploy/nacos/config/peach-auth.yml' && x.rule === 'security.key-source'));
}));

test('a legitimate Java build package is scanned while generated build output is excluded', () => repository(({ cwd, put }) => {
    const path = 'peach-test/src/main/java/com/peach/build/Builder.java';
    put(path, goodJava.replace('class Example', 'class Builder'));
    put('peach-test/build/generated/Generated.java', 'class Generated {}\n');
    const report = runQualityCheck({ cwd, base: 'HEAD' });
    assert.ok(report.inventory.includes(path));
    assert.ok(!report.inventory.includes('peach-test/build/generated/Generated.java'));
}));

test('CLI writes the complete report and returns failure for a new violation', () => repository(({ cwd, put }) => {
    put('peach-test/New.java', 'class New {}\n');
    const result = spawnSync(process.execPath, [script, '--base', 'HEAD'], { cwd, encoding: 'utf8' });
    assert.equal(result.status, 1, result.stderr);
    const report = JSON.parse(readFileSync(join(cwd, 'runtime/code-quality/report.json'), 'utf8'));
    assert.ok(report.blocking.length > 0);
    assert.ok(report.findings.length >= report.blocking.length);
}));

test('CLI surfaces short-wrapper review candidates in changed files without calling them deterministic errors', () => repository(({ cwd, put }) => {
    put('peach-test/Review.java', `${header}\nclass Review {\n    void run() {\n        forward();\n    }\n    private void forward() {\n        target();\n    }\n}\n`);
    const result = spawnSync(process.execPath, [script, '--base', 'HEAD'], { cwd, encoding: 'utf8' });
    assert.equal(result.status, 0, result.stderr);
    assert.match(result.stdout + result.stderr, /quality\.method-extraction/);
}));

test('CLI rejects unknown options and explicit files outside the repository', () => repository(({ cwd }) => {
    const result = spawnSync(process.execPath, [script, '--unknown'], { cwd, encoding: 'utf8' });
    assert.equal(result.status, 2);
    assert.throws(() => runQualityCheck({ cwd, files: ['../Outside.java'] }), /outside|repository/i);
}));

test('CI refuses an implicit HEAD comparison that would hide committed changes', () => repository(({ cwd }) => {
    const result = spawnSync(process.execPath, [script], { cwd, encoding: 'utf8', env: { ...process.env, GITHUB_ACTIONS: 'true', QUALITY_BASE: '' } });
    assert.equal(result.status, 2);
    assert.match(result.stderr, /QUALITY_BASE/);
}));
