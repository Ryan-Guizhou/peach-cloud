import { readdirSync, readFileSync } from "node:fs";
import { dirname, isAbsolute, join, relative, resolve, sep } from "node:path";
import { fileURLToPath } from "node:url";

export const repoRoot = resolve(dirname(fileURLToPath(import.meta.url)), "../../../..");

export function scanTree(root, accept, check, createResolver) {
    const files = [];
    function walk(dir) {
        for (const entry of readdirSync(dir, { withFileTypes: true }).sort((a, b) => a.name.localeCompare(b.name))) {
            if (["target", "node_modules", ".git", ".idea"].includes(entry.name) || entry.isSymbolicLink()) continue;
            const path = join(dir, entry.name);
            if (entry.isDirectory()) walk(path);
            else if (accept(entry.name)) files.push(path);
        }
    }
    walk(root);
    const resolveSource = createResolver?.(files, file => readFileSync(file, "utf8"));
    return { files: files.length, findings: files.flatMap(file =>
        check(readFileSync(file, "utf8"), relative(root, file).replaceAll("\\", "/"), resolveSource)) };
}

export function runScanCli({ kind, scan }) {
    const args = process.argv.slice(2);
    if (args.includes("--help")) {
        console.log("Usage: node check-" + (kind === "java" ? "java" : "dao-xml") + ".mjs [--audit] [--json] [directories...]\nReport all findings; use node scripts/check-code-quality.mjs for the Git change gate. Exit 0: no deterministic errors, 1: errors, 2: invocation error.");
        return;
    }
    try {
        const unknown = args.filter(x => x.startsWith("--") && !["--audit", "--json"].includes(x));
        if (unknown.length) throw new Error("Unknown option: " + unknown[0]);
        const requested = args.filter(x => !x.startsWith("--"));
        const roots = [...new Set((requested.length ? requested : [repoRoot]).map(x => resolve(x)))];
        const selected = roots.filter((root, i) => !roots.some((other, j) => i !== j && inside(other, root)));
        const findings = [];
        let files = 0;
        for (const root of selected) {
            const result = scan(root);
            files += result.files;
            findings.push(...result.findings.map(item => ({ ...item,
                file: relative(repoRoot, resolve(root, item.file)).replaceAll("\\", "/") })));
        }
        const report = { mode: "audit", roots: selected.map(x => relative(repoRoot, x).replaceAll("\\", "/") || "."),
            files, total: findings.length, findings };
        if (args.includes("--json")) console.log(JSON.stringify(report, null, 2));
        else {
            console.log(kind + " audit: " + files + " files, " + findings.length + " findings");
            for (const item of findings) console.log(item.file + ":" + item.line + " [" + item.rule + "] " + item.message);
        }
        process.exitCode = findings.some(x => x.severity !== "review") ? 1 : 0;
    } catch (error) {
        console.error(kind + " scan failed: " + error.message);
        process.exitCode = 2;
    }
}

function inside(parent, child) {
    const path = relative(parent, child);
    return path === "" || (path !== ".." && !path.startsWith(".." + sep) && !isAbsolute(path));
}
