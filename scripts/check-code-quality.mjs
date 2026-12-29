#!/usr/bin/env node
import { execFileSync } from 'node:child_process';
import { existsSync, lstatSync, mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { dirname, isAbsolute, join, relative, resolve, sep } from 'node:path';
import { fileURLToPath } from 'node:url';
import { checkJavaFindings, inspectJava, javaSourceResolver } from '../.agents/skills/using-peach-java-engineering/scripts/check-java.mjs';
import { checkDaoFindings } from '../.agents/skills/using-peach-java-engineering/scripts/check-dao-xml.mjs';

function git(cwd, args) {
    return execFileSync('git', args, { cwd, encoding: 'utf8', stdio: ['ignore', 'pipe', 'pipe'], maxBuffer: 32 * 1024 * 1024 });
}

function repoPath(cwd, path) {
    const normalized = relative(resolve(cwd), resolve(cwd, path));
    if (normalized === '..' || normalized.startsWith(`..${sep}`) || isAbsolute(normalized)) throw new Error('Requested path is outside the repository');
    return normalized.replaceAll('\\', '/');
}

function isBackend(file) {
    const modulePath = file.split(/\/src\/(?:main|test)\//)[0];
    return /^peach-[^/]+\//.test(file) && !/^(peach-cloud-front|peach-manual)\//.test(file)
        && !/(?:^|\/)(target|node_modules|build|\.git|\.idea)\//.test(modulePath + '/') && !file.endsWith('/.flattened-pom.xml');
}

function isSource(file) {
    if (file === 'pom.xml') return true;
    if (/^(deploy\/nacos\/config|deploy-pipline\/init\/nacos\/config)\//.test(file)) return /\.(yml|yaml|properties)$/.test(file);
    return isBackend(file) && (file.endsWith('.java') || file.endsWith('Dao.xml') || file.endsWith('/pom.xml') || /\.(yml|yaml|properties)$/.test(file));
}

export function collectChanges({ cwd = process.cwd(), base = 'HEAD' } = {}) {
    if (/^0{40,64}$/.test(base)) {
        git(cwd, ['rev-parse', '--verify', 'HEAD^{commit}']);
        const files = git(cwd, ['ls-files', '--cached', '--others', '--exclude-standard', '-z']).split('\0').filter(Boolean)
            .filter(file => existsSync(join(cwd, file)) && !lstatSync(join(cwd, file)).isSymbolicLink()).sort();
        return { base: null, files, previousPaths: {} };
    }
    let commit;
    try {
        commit = git(cwd, ['rev-parse', '--verify', `${base}^{commit}`]).trim();
    } catch {
        throw new Error(`Quality baseline is not a valid commit: ${base}`);
    }
    const outputs = [
        git(cwd, ['diff', '--name-only', '-z', '--diff-filter=ACMRT', commit, 'HEAD']),
        git(cwd, ['diff', '--cached', '--name-only', '-z', '--diff-filter=ACMRT']),
        git(cwd, ['diff', '--name-only', '-z', '--diff-filter=ACMRT']),
        git(cwd, ['ls-files', '--others', '--exclude-standard', '-z']),
    ];
    const files = [...new Set(outputs.flatMap(x => x.split('\0').filter(Boolean)))]
        .filter(file => existsSync(join(cwd, file)) && !lstatSync(join(cwd, file)).isSymbolicLink()).sort();
    const statuses = git(cwd, ['diff', '--name-status', '-z', '--find-renames', commit]).split('\0').filter(Boolean);
    const previousPaths = {};
    for (let i = 0; i < statuses.length;) {
        const status = statuses[i++];
        const old = statuses[i++];
        if (status.startsWith('R') || status.startsWith('C')) previousPaths[statuses[i++]] = old;
    }
    return { base: commit, files, previousPaths };
}

function findingKey(item) {
    return `${item.rule}\0${item.message.replace(/\bline \d+\b/g, 'line #')}`;
}

export function compareFindings(current, previous, mapLine) {
    const counts = new Map();
    for (const item of previous.filter(x => x.severity === 'error')) {
        const key = `${item.anchor === 'file' ? 'file\0' : mapLine ? item.line + '\0' : ''}${findingKey(item)}`;
        counts.set(key, (counts.get(key) ?? 0) + 1);
    }
    return current.filter(item => {
        if (item.severity !== 'error') return false;
        const previousLine = item.anchor === 'file' ? item.line : mapLine ? mapLine(item.line) : item.line;
        if (previousLine === undefined) return true;
        const key = `${item.anchor === 'file' ? 'file\0' : mapLine ? previousLine + '\0' : ''}${findingKey(item)}`;
        if (!counts.get(key)) return true;
        counts.set(key, counts.get(key) - 1);
        return false;
    });
}

function previousLineMapper(patch) {
    const hunks = [...patch.matchAll(/^@@ -(\d+)(?:,(\d+))? \+(\d+)(?:,(\d+))? @@/gm)].map(match => ({
        oldStart: Number(match[1]), oldCount: match[2] === undefined ? 1 : Number(match[2]),
        newStart: Number(match[3]), newCount: match[4] === undefined ? 1 : Number(match[4]),
    }));
    return line => {
        let offset = 0;
        for (const hunk of hunks) {
            const start = hunk.newStart + (hunk.newCount === 0 ? 1 : 0);
            if (line < start) return line + offset;
            if (hunk.newCount > 0 && line < hunk.newStart + hunk.newCount) return undefined;
            const oldNext = hunk.oldStart + (hunk.oldCount || 1);
            const newNext = hunk.newStart + (hunk.newCount || 1);
            offset = oldNext - newNext;
        }
        return line + offset;
    };
}

export function inspectSource(source, file, resolveSource) {
    const findings = [];
    const add = (rule, message, line = 1, severity = 'error', anchor = 'line') => findings.push({ file, line, rule, severity, anchor, message });
    if (file.endsWith('.java')) findings.push(...checkJavaFindings(source, file, resolveSource).map(x => ({ ...x, severity: x.severity ?? 'error' })));
    else if (file.endsWith('Dao.xml')) {
        findings.push(...checkDaoFindings(source, file).map(x => ({ ...x,
            severity: x.rule === 'dao.peach-dao' || x.rule === 'mybatis.fragments'
                || (x.rule === 'dao.logical-delete' && !x.message.includes('physical delete')) ? 'review' : 'error' })));
    }
    if (source.startsWith('\uFEFF')) add('quality.encoding-and-jdk', 'UTF-8 BOM is not allowed', 1, 'error', 'file');
    if (source.includes('\r')) add('quality.encoding-and-jdk', 'Use LF line endings', 1, 'error', 'file');
    if (source && !source.endsWith('\n')) add('quality.encoding-and-jdk', 'File must end with a newline', source.split('\n').length, 'error', 'file');
    source.split(/\r?\n/).forEach((line, i) => {
        if (/[ \t]+$/.test(line)) add('quality.encoding-and-jdk', 'Trailing whitespace', i + 1);
        if (/\.(yml|yaml|properties)$/.test(file) && /^\s*(?:password|secret|private-key|access-key|secret-key)\s*[:=]\s*\S/.test(line)
                && !/[:=]\s*["']?\$\{/.test(line) && !/^\s*#/.test(line)) {
            add('security.key-source', 'Literal sensitive configuration requires review; value omitted', i + 1, 'review');
        }
    });
    if (file === 'pom.xml' || file.endsWith('/pom.xml')) {
        const xml = source.replace(/<!--[\s\S]*?-->/g, block => block.replace(/[^\n]/g, ' '));
        const parentMatch = /<parent>([\s\S]*?)<\/parent>/.exec(xml);
        const parent = parentMatch?.[1];
        if (parent && /<groupId>\s*com\.peach\s*<\/groupId>/.test(parent) && !/<version>\s*\$\{revision\}\s*<\/version>/.test(parent)) {
            const offset = parentMatch.index + Math.max(0, parentMatch[0].indexOf('<version>'));
            add('maven.revision', 'Internal parent version must use ${revision}', xml.slice(0, offset).split('\n').length);
        }
        const actualDependencies = xml.replace(/<dependencyManagement>[\s\S]*?<\/dependencyManagement>/g, block => block.replace(/[^\n]/g, ' '));
        for (const match of actualDependencies.matchAll(/<dependency>([\s\S]*?)<\/dependency>/g)) {
            if (/<groupId>\s*com\.peach\s*<\/groupId>/.test(match[1]) && !/<scope>\s*test\s*<\/scope>/.test(match[1])
                    && /<artifactId>\s*[^<]*-quickstart\s*<\/artifactId>/.test(match[1])) {
                add('starter.dependency-direction', 'Production dependencies must not include a quickstart', xml.slice(0, match.index).split('\n').length);
            }
        }
    }
    if (file.endsWith('.java')) {
        const parsed = inspectJava(source);
        for (const match of parsed.masked.matchAll(/\bimport\s+javax\.(persistence|validation|servlet)\./g)) {
            add('java.baseline', 'Persistence, validation and Servlet APIs must use jakarta', parsed.text.slice(0, match.index).split('\n').length);
        }
        for (const method of parsed.methods) {
            if (!method.private || method.annotated || method.bodyLines > 3 || parsed.types.some(x => x.name === method.name)) continue;
            if (parsed.methods.filter(x => x.name === method.name).length !== 1) continue;
            const calls = [...parsed.masked.matchAll(new RegExp(`\\b${method.name}\\s*\\(`, 'g'))].length - 1;
            const references = [...parsed.masked.matchAll(new RegExp(`::\\s*${method.name}\\b`, 'g'))].length;
            if (calls + references <= 1) add('quality.method-extraction', `Private method ${method.name} has ${calls + references} direct uses and at most three code lines; review its purpose before removing or inlining`, parsed.text.slice(0, method.start).split('\n').length, 'review');
        }
    }
    return findings;
}

export function runQualityCheck({ cwd = process.cwd(), base = process.env.QUALITY_BASE || 'HEAD', files, audit = false } = {}) {
    // Resolve every requested path before filesystem reads or Git comparisons.
    const strictFiles = files?.map(file => repoPath(cwd, file));
    const changes = collectChanges({ cwd, base });
    const tracked = git(cwd, ['ls-files', '--cached', '--others', '--exclude-standard', '-z']).split('\0').filter(Boolean);
    const sources = [...new Set(tracked)].filter(isSource)
        .filter(file => existsSync(join(cwd, file)) && !lstatSync(join(cwd, file)).isSymbolicLink()).sort();
    const findings = [];
    const perFile = new Map();
    const resolveSource = javaSourceResolver(sources, file => readFileSync(join(cwd, file), 'utf8'));
    let previousResolver;
    function resolvePrevious(name) {
        if (!previousResolver) {
            const paths = git(cwd, ['ls-tree', '-r', '--name-only', '-z', changes.base]).split('\0').filter(isSource);
            previousResolver = javaSourceResolver(paths, path => git(cwd, ['show', changes.base + ':' + path]));
        }
        return previousResolver(name);
    }
    for (const file of sources) {
        const text = readFileSync(join(cwd, file), { encoding: 'utf8' });
        const items = inspectSource(text, file, resolveSource);
        findings.push(...items);
        perFile.set(file, items);
    }
    const blocking = [];
    const selected = strictFiles ?? changes.files.filter(isSource);
    for (const file of selected) {
        if (!isSource(file) || !perFile.has(file)) throw new Error(`Strict/changed source path is missing or unsupported: ${file}`);
        const current = perFile.get(file);
        if (strictFiles) blocking.push(...current.filter(x => x.severity === 'error'));
        else {
            const previousPath = changes.previousPaths[file] ?? file;
            // Missing paths are new files; other Git failures must remain fatal.
            const entries = changes.base ? git(cwd, ['ls-tree', '-z', changes.base, '--', previousPath]).split('\0').filter(Boolean) : [];
            const previous = entries.length ? inspectSource(git(cwd, ['show', `${changes.base}:${previousPath}`]), file, resolvePrevious) : [];
            const patch = entries.length ? git(cwd, ['diff', '--no-ext-diff', '--no-color', '--unified=0', '--find-renames', changes.base, '--', ...new Set([previousPath, file])]) : '';
            blocking.push(...compareFindings(current, previous, previousLineMapper(patch)));
        }
    }
    return { schemaVersion: 1, mode: audit ? 'audit' : strictFiles ? 'strict' : 'changes', base: changes.base,
        scannedFiles: sources.length, inventory: sources, changedFiles: changes.files.filter(isSource), strictFiles: strictFiles ?? [],
        counts: { errors: findings.filter(x => x.severity === 'error').length, review: findings.filter(x => x.severity === 'review').length, blocking: blocking.length },
        blocking, findings };
}

function main() {
    try {
        const args = process.argv.slice(2);
        let base = process.env.QUALITY_BASE || 'HEAD';
        let audit = false;
        let json = false;
        let files;
        if (process.env.GITHUB_ACTIONS === 'true' && !process.env.QUALITY_BASE && !args.includes('--base')) {
            throw new Error('CI must provide QUALITY_BASE or --base; implicit HEAD would hide committed changes');
        }
        for (let i = 0; i < args.length; i += 1) {
            if (args[i] === '--base' && args[i + 1] && !args[i + 1].startsWith('--')) base = args[++i];
            else if (args[i] === '--audit') audit = true;
            else if (args[i] === '--json') json = true;
            else if (args[i] === '--files') {
                files = [];
                while (args[i + 1] && !args[i + 1].startsWith('--')) files.push(args[++i]);
                if (!files.length) throw new Error('--files requires at least one repository path');
            } else throw new Error(`Unknown or incomplete option: ${args[i]}`);
        }
        const report = runQualityCheck({ base, files, audit });
        const output = resolve('runtime/code-quality/report.json');
        mkdirSync(dirname(output), { recursive: true });
        writeFileSync(output, JSON.stringify(report, null, 2) + '\n');
        if (json) console.log(JSON.stringify(report));
        else {
            console.log(`[code-quality] ${report.mode}: ${report.scannedFiles} source/config files; ${report.counts.errors} total errors, ${report.counts.review} review candidates, ${report.counts.blocking} blocking findings.`);
            for (const finding of report.blocking.slice(0, 100)) console.error(`${finding.file}:${finding.line} [${finding.rule}] ${finding.message}`);
            const selected = new Set(report.mode === 'strict' ? report.strictFiles : report.changedFiles);
            const review = report.findings.filter(x => x.severity === 'review' && selected.has(x.file));
            for (const finding of review.slice(0, 30)) console.warn(`[review] ${finding.file}:${finding.line} [${finding.rule}] ${finding.message}`);
            if (review.length) console.log(`[code-quality] ${review.length} manual-review candidates in selected files; showing at most 30. Review these before claiming the changed code is compliant.`);
            console.log('[code-quality] Complete current-worktree report: runtime/code-quality/report.json. Historical debt and semantic candidates are visible; neither is proof of correctness.');
        }
        process.exitCode = audit ? 0 : report.blocking.length ? 1 : 0;
    } catch (error) {
        console.error(`[code-quality] Failed: ${error.message}`);
        process.exitCode = 2;
    }
}

if (process.argv[1] && resolve(process.argv[1]) === fileURLToPath(import.meta.url)) main();
