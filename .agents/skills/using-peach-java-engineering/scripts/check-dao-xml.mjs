#!/usr/bin/env node

import { fileURLToPath } from "node:url";
import { formatDaoColumns } from "./dao-column-grid.mjs";
import { runScanCli, scanTree } from "./scan-cli.mjs";

const LIST_FRAGMENTS = ["allColumn", "allColumnAlias", "allColumnValue", "itemAllColumnValue"];
const SET_FRAGMENTS = ["allColumnSet", "itemAllColumnSet", "updateSelectiveColumn", "updateSelectiveValue"];
const STANDARD_FRAGMENTS = [
    ...LIST_FRAGMENTS,
    "allColumnSet",
    "itemAllColumnSet",
    "updateSelectiveColumn",
    "updateSelectiveValue",
    "allColumnCond",
];
const DELETE_IDS = ["del", "delById", "delByIds"];

export function checkDaoXml(xml, fileLabel = "Dao.xml") {
    return checkDaoFindings(xml, fileLabel).map(x => `${x.file}: ${x.message}`);
}

export function checkDaoFindings(xml, fileLabel = "Dao.xml") {
    const text = xml.replace(/\r\n/g, "\n").replace(/<!--[\s\S]*?-->/g, x => x.replace(/[^\n]/g, " "));
    const errors = [];
    let line = 1;
    let rule = "dao.logical-delete";
    const report = (message) => errors.push({ file: fileLabel, line, rule, message });
    const statements = elements(text, "select|update|delete|insert");
    const fragments = new Map(elements(text, "sql").map(x => [x.id, x]));
    function expand(body, visited = []) {
        return body.replace(/<include\b([^>]*?)\/?\s*>/g, (tag, attributes) => {
            const id = attribute(attributes, "refid");
            if (visited.includes(id)) {
                report(`include cycle involving ${id}`);
                return "";
            }
            if (!fragments.has(id)) {
                report("unresolved SQL include requires manual review");
                return "";
            }
            return expand(fragments.get(id).body, [...visited, id]);
        });
    }

    for (const statement of statements) {
        line = statement.startLine;
        if (statement.tag === "select") {
            let type = attribute(statement.attributes, "resultType");
            const map = attribute(statement.attributes, "resultMap");
            if (!type && map) {
                const tag = [...text.matchAll(/<resultMap\b((?:"[^"]*"|'[^']*'|[^'">])*)\/?\s*>/g)]
                    .find(x => attribute(x[1], "id") === map);
                type = tag ? attribute(tag[1], "type") : "";
            }
            if (/(?:^|\.)[\w$]+DO$/.test(type)) {
                rule = "dao.peach-dao";
                report(`${statement.id} result mapping returns DO; verify Java return contract and response fields`);
            }
        }
        rule = "dao.logical-delete";
        const expanded = expand(statement.body);
        const sql = maskSql(expanded.replace(/<[^>]+>/g, " "));
        if (!(statement.tag === "delete" && statement.id === "deleteExpired") && /\bDELETE\s+FROM\b/i.test(sql)) report("DELETE FROM is a physical delete");
        const assignments = expanded.split(/\bWHERE\b|<where\b|<trim\b[^>]*\bprefix\s*=\s*["']WHERE["']/i)[0];
        if (statement.tag === "update" && /!=\s*(?:''|""|&quot;&quot;|&apos;&apos;)/.test(assignments)) {
            rule = "mybatis.update-empty-string";
            report(`update ${statement.id} skips empty strings`);
        }
    }

    const coveredLines = new Set();
    for (const id of LIST_FRAGMENTS) {
        const found = extractSql(text, id);
        if (!found) continue;
        line = found.startLine;
        rule = "mybatis.column-grid";
        for (let line = found.startLine; line <= found.endLine; line += 1) coveredLines.add(line);
        const cells = splitCells(found.body);
        const formatted = formatDaoColumns(cells);
        if (normalizeBlock(found.body) !== formatted) {
            report(`sql ${id} is not on the four-column grid`);
        }
    }

    for (const id of SET_FRAGMENTS) {
        const found = extractSql(text, id);
        if (found && /!=\s*''/.test(found.body)) {
            line = found.startLine;
            rule = "mybatis.update-empty-string";
            report(`sql ${id} skips empty strings`);
        }
    }

    const columns = extractSql(text, "allColumn");
    const columnCells = columns ? splitCells(columns.body) : [];
    const deleteColumn = columnCells.some(x => /^IS_DELETE$/i.test(x)) ? "IS_DELETE"
        : columnCells.some(x => /^DELETED$/i.test(x)) ? "DELETED" : null;
    if (deleteColumn) {
        for (const statement of statements) {
            if (!["select", "update"].includes(statement.tag)) continue;
            line = statement.startLine;
            rule = "dao.logical-delete";
            const mandatory = withoutOptionalBlocks(expand(statement.body));
            const sql = maskSql(mandatory.replace(/<where\b[^>]*>/gi, " WHERE ")
                .replace(/<trim\b[^>]*\bprefix\s*=\s*["']WHERE["'][^>]*>/gi, " WHERE ").replace(/<[^>]+>/g, " "));
            // Search predicates, not projected columns or SET assignments. Complex branches still require review.
            const where = /\bWHERE\b([\s\S]*)/i.exec(sql)?.[1] ?? "";
            const column = `(?:[A-Za-z_][\\w]*\\.)?${deleteColumn}`;
            const filter = new RegExp(`(?:\\bCOALESCE\\s*\\(\\s*${column}\\s*,\\s*0\\s*\\)|\\b${column})\\s*=\\s*0\\b`, "i");
            const legacyBinary = new RegExp(`\\(\\s*(${column})\\s+IS\\s+NULL\\s+OR\\s+\\1\\s*(?:!=|<>|&lt;&gt;)\\s*1\\s*\\)`, "i");
            if (!filter.test(where) && !legacyBinary.test(where)) report(`${statement.id} does not exclude logically deleted rows`);
            if (DELETE_IDS.includes(statement.id) && !new RegExp(`\\b${column}\\s*=\\s*1\\b`, "i").test(sql.split(/\bWHERE\b/i)[0])) report(`${statement.id} is not a logical delete`);
        }
    }

    const insertTables = [...text.matchAll(/\bINSERT\s+INTO\s+([A-Z0-9_]+)/gi)].map((match) => match[1]);
    const singleTable = new Set(insertTables).size === 1;
    if (singleTable && statements.some(x => x.id === "selectById")) {
        const missing = STANDARD_FRAGMENTS.filter((id) => !extractSql(text, id));
        line = 1;
        rule = "mybatis.fragments";
        if (missing.length > 0) report(`missing standard sql fragments: ${missing.join(", ")}`);
    }

    const lines = text.split("\n");
    lines.forEach((line, index) => {
        if (coveredLines.has(index + 1)) return;
        const sqlLine = maskSql(line.replace(/<where\b[^>]*>/gi, " WHERE ").replace(/<[^>]+>/g, " "))
            .split(/\b(?:FROM|WHERE|ORDER\s+BY|GROUP\s+BY|HAVING|LIMIT)\b/i)[0];
        const commas = topLevelCommas(sqlLine);
        if (commas >= 5 || (commas === 4 && !sqlLine.trimEnd().endsWith(","))) {
            errors.push({ file: fileLabel, line: index + 1, rule: "mybatis.column-grid", message: `line ${index + 1} has more than four columns` });
        }
    });

    return errors;
}

export function checkDaoTree(root) {
    return scanDaoTree(root).findings.map(x => `${x.file}: ${x.message}`);
}

export function scanDaoTree(root) {
    return scanTree(root, name => name.endsWith("Dao.xml"), checkDaoFindings);
}

function extractSql(xml, id) {
    return elements(xml, "sql").find(x => x.id === id) ?? null;
}

function elements(xml, tags) {
    const pattern = new RegExp(`<(${tags})\\b((?:"[^"]*"|'[^']*'|[^'">])*)>([\\s\\S]*?)</\\1\\s*>`, "g");
    return [...xml.matchAll(pattern)].map(match => ({
        tag: match[1], id: attribute(match[2], "id"), attributes: match[2], body: match[3],
        startLine: xml.slice(0, match.index).split("\n").length,
        endLine: xml.slice(0, match.index + match[0].length).split("\n").length,
    }));
}

function attribute(text, name) {
    return new RegExp(`\\b${name}\\s*=\\s*(["'])([\\s\\S]*?)\\1`).exec(text)?.[2] ?? "";
}

function maskSql(text) {
    return text.replace(/'(?:''|\\.|[^'\\])*'|"(?:""|\\.|[^"\\])*"|\/\*[\s\S]*?\*\/|--[^\n]*/g, value => value.replace(/[^\n]/g, " "));
}

function withoutOptionalBlocks(text) {
    const tags = /<\/?(if|choose)\b(?:"[^"]*"|'[^']*'|[^'">])*>/g;
    let depth = 0;
    let start = 0;
    let cursor = 0;
    let result = "";
    let match;
    while ((match = tags.exec(text))) {
        if (match[0].startsWith("</")) {
            if (depth > 0 && --depth === 0) {
                result += text.slice(cursor, start) + " ";
                cursor = tags.lastIndex;
            }
        } else if (!match[0].endsWith("/>")) {
            if (depth++ === 0) start = match.index;
        }
    }
    return result + text.slice(cursor, depth ? start : text.length);
}

function splitCells(body) {
    const cells = [];
    let current = "";
    let depth = 0;
    for (const ch of body) {
        if (ch === "{" || ch === "(") depth += 1;
        else if (ch === "}" || ch === ")") depth = Math.max(0, depth - 1);
        if (ch === "," && depth === 0) {
            pushCell(cells, current);
            current = "";
            continue;
        }
        current += ch;
    }
    pushCell(cells, current);
    return cells;
}

function pushCell(cells, value) {
    const cell = value.replace(/\s+/g, " ").trim();
    if (cell) cells.push(cell);
}

function normalizeBlock(body) {
    const lines = body.replace(/\r\n/g, "\n").replace(/^\n+/, "").replace(/\n+$/, "").split("\n").map((line) => line.trimEnd());
    while (lines.length > 0 && lines.at(-1) === "") lines.pop();
    return lines.join("\n");
}

function topLevelCommas(line) {
    let depth = 0;
    let quoted = false;
    let count = 0;
    for (let index = 0; index < line.length; index += 1) {
        const ch = line[index];
        if (ch === '"' && line[index - 1] !== "\\") quoted = !quoted;
        if (quoted) continue;
        if (ch === "{" || ch === "(") depth += 1;
        else if (ch === "}" || ch === ")") depth = Math.max(0, depth - 1);
        else if (ch === "," && depth === 0) count += 1;
    }
    return count;
}

if (process.argv[1] && fileURLToPath(import.meta.url) === process.argv[1]) {
    runScanCli({ kind: "dao", scan: scanDaoTree });
}
