#!/usr/bin/env node

import { readdirSync, readFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";
import { parseYaml } from "./yaml-subset.mjs";

const root = join(dirname(fileURLToPath(import.meta.url)), "..");
const rulesDir = join(root, "rules");
const idPattern = /^[a-z0-9]+(?:\.[a-z0-9-]+)+$/;

export function validateRules() {
    const errors = [];
    const manifest = parseYaml(readFileSync(join(rulesDir, "manifest.yaml"), "utf8"));
    const listed = manifest.files;
    if (!Array.isArray(listed) || listed.length === 0) errors.push("manifest.files must be a non-empty list");
    const present = readdirSync(rulesDir).filter((name) => name.endsWith(".yaml") && name !== "manifest.yaml").sort();
    const expected = [...listed].sort();
    if (JSON.stringify(expected) !== JSON.stringify(present)) {
        errors.push(`manifest files differ from rules directory: ${expected.join(", ")} vs ${present.join(", ")}`);
    }

    const seen = new Set();
    for (const fileName of listed ?? []) {
        let document;
        try {
            document = parseYaml(readFileSync(join(rulesDir, fileName), "utf8"));
        } catch (error) {
            errors.push(`${fileName}: ${error.message}`);
            continue;
        }
        if (!Array.isArray(document.rules) || document.rules.length === 0) {
            errors.push(`${fileName}: rules must be a non-empty list`);
            continue;
        }
        for (const rule of document.rules) {
            const label = `${fileName}:${rule.id ?? "?"}`;
            if (!idPattern.test(rule.id ?? "")) errors.push(`${label}: id is missing or invalid`);
            if (seen.has(rule.id)) errors.push(`${label}: duplicate id`);
            seen.add(rule.id);
            if (!["required", "historical"].includes(rule.severity)) errors.push(`${label}: severity must be required or historical`);
            for (const field of ["summary", "requirement"]) {
                if (typeof rule[field] !== "string" || rule[field].trim() === "") errors.push(`${label}: ${field} is empty`);
            }
            if (rule.severity === "required") {
                for (const field of ["good", "bad"]) {
                    if (typeof rule[field] !== "string" || rule[field].trim() === "") errors.push(`${label}: ${field} is empty`);
                }
            }
            if (rule.appliesTo !== undefined && !Array.isArray(rule.appliesTo)) errors.push(`${label}: appliesTo must be a list`);
        }
    }
    return errors;
}

if (process.argv[1] && fileURLToPath(import.meta.url) === process.argv[1]) {
    const errors = validateRules();
    if (errors.length > 0) {
        for (const error of errors) console.error(error);
        process.exit(1);
    }
    console.log("rules ok");
}
