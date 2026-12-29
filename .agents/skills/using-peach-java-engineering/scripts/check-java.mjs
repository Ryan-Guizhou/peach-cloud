import { fileURLToPath } from "node:url";
import { runScanCli, scanTree } from "./scan-cli.mjs";

const CREATE_TIME = /@CreateTime\s+\d{4}\/\d{1,2}\/\d{1,2}\s+\d{1,2}:\d{2}/;
const THIN_SUMMARY = /^(?:[\w.]+)?(?:相关)?(?:工具类|异常类|异常|枚举类|枚举|实体类|实体|数据对象|数据访问|接口|常量类)$/;

export function checkJava(source, fileLabel = "File.java") {
    return checkJavaFindings(source, fileLabel).map(x => `${x.file}: ${x.message}`);
}

export function checkJavaFindings(source, fileLabel = "File.java", resolveSource) {
    const text = source.replace(/\r\n/g, "\n");
    const errors = [];
    let location = 0;
    let rule = "format.editorconfig";
    const report = (message, severity = "error") => errors.push({ file: fileLabel, line: text.slice(0, location).split("\n").length, rule, severity, message });
    let lineStart = 0;
    for (const line of text.split("\n")) {
        if (/^[ \t]*\t/.test(line)) {
            location = lineStart;
            report("uses tab indentation");
        }
        lineStart += line.length + 1;
    }

    const masked = maskNonCode(text);
    const declarations = maskAnnotations(masked);
    const attachments = maskAnnotations(text, masked);
    const types = findTypes(declarations);
    const fields = findFields(declarations);
    for (const type of types) {
        location = type.start;
        rule = "javadoc.type-header";
        const doc = javadocBefore(attachments, type.start);
        for (const problem of typeHeaderProblems(doc?.body, type.name)) report(`${type.kind} ${type.name} ${problem}`);
    }

    for (const method of findMethods(declarations, masked)) {
        location = method.start;
        rule = method.abstract ? "javadoc.interface-method" : "javadoc.local-method";
        const doc = javadocBefore(attachments, method.start);
        const label = `${method.name}(${method.params})`;
        if (method.physicalLines > 200) {
            rule = "java.method-shape";
            report(`${label} exceeds 200 body lines`);
            rule = method.abstract ? "javadoc.interface-method" : "javadoc.local-method";
        }
        if (method.override) {
            if (doc) report(`${label} copies javadoc onto an override`);
            continue;
        }
        if (method.abstract) {
            if (!doc) {
                report(`${label} interface method is missing javadoc`);
                continue;
            }
            for (const name of method.paramNames) {
                if (!new RegExp(`@param\\s+${name}\\b`).test(doc.body)) report(`${label} is missing @param ${name}`);
            }
            if (method.returns && !/@return\b/.test(doc.body)) report(`${label} is missing @return`);
            continue;
        }
        if (method.bodyLines > 2 && !doc) report(`${label} is longer than two lines and has no javadoc`);
        if (method.bodyLines <= 2 && doc) report(`${label} has javadoc for a one or two line body; verify that it explains a contract rather than restating the name`, "review");
    }

    const entityFile = /(?:DO|DTO|VO|QO)\.java$/.test(fileLabel.replaceAll("\\", "/"));
    for (const field of fields) {
        location = field.start;
        rule = "javadoc.constant";
        if (field.ignored) continue;
        const documented = Boolean(javadocBefore(attachments, field.start));
        if (field.constant && !documented) report(`constant ${field.name} is missing javadoc`);
        if (!field.constant && documented && entityFile) report(`field ${field.name} has javadoc`);
        if (/@(?:[\w.]+\.)?(Autowired|Resource|Inject)\b/.test(text.slice(field.segment, field.start))) {
            rule = "java.injection";
            report(`field ${field.name} uses field injection`);
        }
    }

    for (const issue of checkMissingBraces(declarations)) {
        location = issue.start;
        rule = "java.blocks";
        report(issue.message);
    }
    for (const issue of checkModels(text, declarations, types, fields, resolveSource)) {
        location = issue.start;
        rule = issue.rule;
        report(issue.message);
    }
    return errors;
}

export function checkJavaTree(root) {
    return scanJavaTree(root).findings.map(x => `${x.file}: ${x.message}`);
}

export function scanJavaTree(root) {
    return scanTree(root, name => name.endsWith(".java") && name !== "package-info.java", checkJavaFindings, javaSourceResolver);
}

function maskNonCode(text) {
    let out = "";
    let index = 0;
    while (index < text.length) {
        const rest = text.slice(index);
        if (rest.startsWith("\"\"\"")) {
            const end = text.indexOf("\"\"\"", index + 3);
            const stop = end === -1 ? text.length : end + 3;
            out += blank(text.slice(index, stop));
            index = stop;
            continue;
        }
        const char = text[index];
        if (char === "\"" || char === "'") {
            let cursor = index + 1;
            while (cursor < text.length) {
                if (text[cursor] === "\\") {
                    cursor += 2;
                    continue;
                }
                if (text[cursor] === char) {
                    cursor += 1;
                    break;
                }
                if (text[cursor] === "\n") break;
                cursor += 1;
            }
            out += blank(text.slice(index, cursor));
            index = cursor;
            continue;
        }
        if (rest.startsWith("//")) {
            const end = text.indexOf("\n", index);
            const stop = end === -1 ? text.length : end;
            out += blank(text.slice(index, stop));
            index = stop;
            continue;
        }
        if (rest.startsWith("/*")) {
            const end = text.indexOf("*/", index + 2);
            const stop = end === -1 ? text.length : end + 2;
            out += blank(text.slice(index, stop));
            index = stop;
            continue;
        }
        out += char;
        index += 1;
    }
    return out;
}

function blank(value) {
    return value.replace(/[^\n]/g, " ");
}

function findTypes(masked) {
    const found = [];
    const pattern = /(?:^|\n)([ \t]*)(?:(?:public|protected|private|static|final|abstract|sealed|non-sealed)\s+)*(class|interface|enum|record|@interface)\s+([A-Za-z0-9_]+)/g;
    let match;
    while ((match = pattern.exec(masked))) {
        found.push({
            start: match.index + (match[0].startsWith("\n") ? 1 : 0),
            kind: match[2] === "@interface" ? "annotation" : match[2],
            name: match[3],
            open: masked.indexOf("{", pattern.lastIndex),
        });
    }
    for (const type of found) type.end = matchingBrace(masked, type.open);
    return found;
}

function findMethods(masked, annotationCode = masked) {
    const methods = [];
    for (const member of members(masked)) {
        if (member.char === ";" && member.type.kind !== "interface" && !/\babstract\b/.test(member.content)) continue;
        const method = signatureBefore(masked, member.index);
        if (!method || method.start < member.segment) continue;
        const prefix = masked.slice(member.segment, masked.lastIndexOf(method.name, member.index)).trim();
        if (prefix.includes("=") || prefix.includes("->") || /\b(class|interface|enum|record|new)\b/.test(prefix)) continue;
        const head = prefix.replace(/\b(public|protected|private|static|final|synchronized|native|default|abstract)\b/g, "").trim();
        if (!head && method.name !== member.type.name) continue;
        if (prefix.endsWith(".")) continue;
        method.start = member.start;
        method.owner = member.type.start;
        method.bodyStart = member.char === "{" ? member.index + 1 : member.index;
        method.end = member.end;
        method.private = /^\s*private\b/.test(member.content);
        method.annotated = /@/.test(annotationCode.slice(member.segment, member.start));
        method.override = /@(?:[\w.]+\.)?Override\b/.test(annotationCode.slice(member.segment, member.index));
        method.abstract = member.type.kind === "interface" || member.char === ";";
        const body = member.char === "{" ? masked.slice(member.index + 1, member.end) : "";
        method.bodyLines = body.split("\n").filter(line => line.trim()).length;
        method.physicalLines = Math.max(0, body.split("\n").length - 2);
        methods.push(method);
    }
    return methods;
}

function* members(code) {
    for (const type of findTypes(code)) {
        let segment = type.open + 1;
        for (let index = segment; index < type.end; index += 1) {
            const char = code[index];
            if (char !== "{" && char !== ";") continue;
            const content = code.slice(segment, index);
            const start = segment + Math.max(0, content.search(/\S/));
            const end = char === "{" ? matchingBrace(code, index) : index;
            yield { type, char, content, start, segment, index, end };
            if (char === "{" && content.includes("=")) index = end;
            else {
                index = end;
                segment = end + 1;
            }
        }
    }
}

function signatureBefore(text, end) {
    const closeParen = closeParenBefore(text, end);
    if (closeParen < 0) return null;
    const openParen = matchingParen(text, closeParen);
    if (openParen < 0) return null;
    const name = identifierBefore(text, openParen);
    if (!name || ["if", "for", "while", "switch", "catch", "do", "try", "else", "synchronized", "new"].includes(name.name)) return null;
    if (/\b(?:record|class|interface|enum|new)\s*$/.test(text.slice(0, name.start))) return null;
    const start = declarationStart(text, name.start);
    const params = text.slice(openParen + 1, closeParen);
    return {
        start,
        name: name.name,
        params: compactParams(params),
        paramNames: paramNames(params),
        returns: returnsValue(text.slice(start, name.start)),
        override: /@Override\b/.test(text.slice(start, name.start)),
    };
}

function closeParenBefore(text, end) {
    let cursor = end;
    while (cursor > 0 && /\s/.test(text[cursor - 1])) cursor -= 1;
    if (text[cursor - 1] === ")") return cursor - 1;
    const thrown = text.slice(0, cursor).match(/\bthrows\s+[\w.,\s<>]+\s*$/);
    if (!thrown) return -1;
    cursor -= thrown[0].length;
    while (cursor > 0 && /\s/.test(text[cursor - 1])) cursor -= 1;
    return text[cursor - 1] === ")" ? cursor - 1 : -1;
}

function matchingParen(text, close) {
    let depth = 0;
    for (let index = close; index >= 0; index -= 1) {
        if (text[index] === ")") depth += 1;
        else if (text[index] === "(") {
            depth -= 1;
            if (depth === 0) return index;
        }
    }
    return -1;
}

function identifierBefore(text, index) {
    let cursor = index;
    while (cursor > 0 && /\s/.test(text[cursor - 1])) cursor -= 1;
    let start = cursor;
    while (start > 0 && /[\w$]/.test(text[start - 1])) start -= 1;
    if (start === cursor) return null;
    return { start, name: text.slice(start, cursor) };
}

function declarationStart(text, nameStart) {
    let lineStart = text.lastIndexOf("\n", Math.max(0, nameStart) - 1) + 1;
    while (lineStart > 0) {
        const previousEnd = lineStart - 1;
        const previousStart = text.lastIndexOf("\n", previousEnd - 1) + 1;
        const previous = text.slice(previousStart, previousEnd).trim();
        if (!previous.startsWith("@")) break;
        lineStart = previousStart;
    }
    return lineStart;
}

function findFields(masked) {
    const fields = [];
    for (const member of members(masked)) {
        if (member.char !== ";") continue;
        const declaration = member.content;
        const equalsAt = declaration.indexOf("=");
        const head = (equalsAt < 0 ? declaration : declaration.slice(0, equalsAt)).trim();
        if (/[(){};]/.test(head)) continue;
        const match = /^((?:(?:public|protected|private|static|final|transient|volatile)\s+)*)([\w$.<>?,\[\]\s]+?)\s+([A-Za-z_$][\w$]*)$/.exec(head);
        if (!match || /\b(class|interface|enum|record|import|package)\b/.test(match[2])) continue;
        const name = match[3];
        const constant = member.type.kind === "interface" || (/\bstatic\b/.test(match[1]) && /\bfinal\b/.test(match[1]));
        fields.push({
            start: member.start,
            segment: member.segment,
            owner: member.type.start,
            name,
            constant,
            modifiers: match[1],
            type: match[2].trim(),
            initializer: equalsAt < 0 ? "" : declaration.slice(equalsAt + 1).trim(),
            ignored: name === "serialVersionUID" || /^(log|logger)$/i.test(name) || /\bLogger\b/.test(match[2]),
        });
    }
    return fields;
}

export function typeHeaderProblems(body, typeName) {
    if (!body) return ["is missing its file header"];
    const problems = [];
    if (!/@Author Mr Shu/.test(body)) problems.push("header must use @Author Mr Shu");
    if (!/@Version 1\.0\.0/.test(body)) problems.push("header must use @Version 1.0.0");
    if (!CREATE_TIME.test(body)) problems.push("header must use @CreateTime yyyy/M/d HH:mm");
    if (/@(?:Description|author|version|since)\b/.test(body)) problems.push("header keeps a retired javadoc tag");
    if (/<\/?[a-zA-Z]/.test(body)) problems.push("header uses HTML");
    if (isThinSummary(javadocProse(body))) problems.push("header only translates the type name");
    return problems;
}

export function inspectJava(source) {
    const text = source.replace(/\r\n/g, "\n");
    const masked = maskNonCode(text);
    const declarations = maskAnnotations(masked);
    const attachments = maskAnnotations(text, masked);
    const attach = (item) => ({ ...item, doc: javadocBefore(attachments, item.start) });
    return {
        text,
        masked,
        types: findTypes(declarations).map(attach),
        methods: findMethods(declarations, masked).map(attach),
        fields: findFields(declarations).map(attach),
    };
}

function javadocProse(body) {
    return body.split("\n").map((line) => line
        .replace(/^\s*\/\*\*\s?/, "")
        .replace(/\*\/\s*$/, "")
        .replace(/^\s*\*\s?/, "")
        .trim()).filter((line) => line && !line.startsWith("@"));
}

function isThinSummary(lines) {
    const plain = lines.join(" ")
        .replace(/\{@\w+\s+([^}]*)\}/g, "$1")
        .replace(/<[^>]+>/g, " ")
        .replace(/\s+/g, " ")
        .trim();
    const sentences = plain.split(/[。；;]/).map((sentence) => sentence.trim()).filter(Boolean);
    return sentences.length === 0 || sentences.every((sentence) => thinClause(sentence));
}

function thinClause(sentence) {
    const head = sentence.replace(/（[^）]*）/g, "").replace(/\([^)]*\)/g, "").trim();
    if (THIN_SUMMARY.test(head)) return true;
    return false;
}

function javadocBefore(text, index) {
    let cursor = index;
    const skipSpace = () => {
        while (cursor > 0 && /\s/.test(text[cursor - 1])) cursor -= 1;
    };
    skipSpace();
    while (cursor > 0) {
        const lineStart = text.lastIndexOf("\n", cursor - 1) + 1;
        if (text.slice(lineStart, cursor).trimStart().startsWith("//")) {
            cursor = lineStart;
            skipSpace();
            continue;
        }
        const annotation = text.slice(0, cursor).match(/@[\w.]+(?:\([^()\n]*\))?$/);
        if (!annotation) break;
        cursor -= annotation[0].length;
        skipSpace();
    }
    if (!text.slice(0, cursor).endsWith("*/")) return null;
    const end = cursor;
    const open = text.lastIndexOf("/**", end - 2);
    if (open < 0) return null;
    const body = text.slice(open, end);
    if (body.indexOf("*/") !== body.length - 2) return null;
    return { start: open, end, body };
}

function matchingBrace(text, open) {
    let depth = 0;
    for (let index = open; index < text.length; index += 1) {
        if (text[index] === "{") depth += 1;
        else if (text[index] === "}") {
            depth -= 1;
            if (depth === 0) return index;
        }
    }
    return text.length;
}

function compactParams(params) {
    return params.replace(/\s+/g, " ").trim();
}

function paramNames(params) {
    const names = [];
    let current = "";
    let depth = 0;
    for (const char of params) {
        if (char === "<" || char === "(" || char === "[") depth += 1;
        else if (char === ">" || char === ")" || char === "]") depth = Math.max(0, depth - 1);
        if (char === "," && depth === 0) {
            pushParam(names, current);
            current = "";
            continue;
        }
        current += char;
    }
    pushParam(names, current);
    return names;
}

function pushParam(names, value) {
    const token = value.replace(/\s+/g, " ").trim();
    if (!token) return;
    const name = token.split(" ").at(-1).replace(/^(\.\.\.|&)+/, "").replace(/\[].*$/, "");
    if (/^[A-Za-z_][\w]*$/.test(name)) names.push(name);
}

function returnsValue(head) {
    const type = head
        .replace(/@[\w.]+(?:\([^()\n]*\))?/g, " ")
        .replace(/\b(public|protected|private|static|final|synchronized|native|default|abstract)\b/g, " ")
        .replace(/<[^<>]*>/g, " ")
        .replace(/\s+/g, " ")
        .trim();
    return type !== "" && type !== "void";
}

function maskAnnotations(text, code = text) {
    const pattern = /@([\w.]+)/g;
    let result = "";
    let cursor = 0;
    let match;
    while ((match = pattern.exec(code))) {
        if (match[1] === "interface") continue;
        let next = pattern.lastIndex;
        while (next < code.length && /\s/.test(code[next])) next += 1;
        const end = code[next] === "(" ? matchingForward(code, next, "(", ")") + 1 : pattern.lastIndex;
        result += text.slice(cursor, match.index) + blank(text.slice(match.index, end));
        cursor = end;
        pattern.lastIndex = end;
    }
    return result + text.slice(cursor);
}

function matchingForward(text, open, left, right) {
    let depth = 0;
    for (let index = open; index < text.length; index += 1) {
        if (text[index] === left) depth += 1;
        else if (text[index] === right && --depth === 0) return index;
    }
    return text.length - 1;
}

function checkMissingBraces(code) {
    const errors = [];
    const pattern = /\b(if|for|while|catch|else|do|try|finally)\b/g;
    let match;
    while ((match = pattern.exec(code))) {
        const keyword = match[1];
        let next = pattern.lastIndex;
        while (next < code.length && /\s/.test(code[next])) next += 1;
        if (["if", "for", "while", "catch"].includes(keyword) || (keyword === "try" && code[next] === "(")) {
            if (code[next] !== "(") continue;
            next = matchingForward(code, next, "(", ")") + 1;
            while (next < code.length && /\s/.test(code[next])) next += 1;
            if (keyword === "while" && code[next] === ";") {
                let previous = match.index - 1;
                while (previous >= 0 && /\s/.test(code[previous])) previous -= 1;
                if (code[previous] === "}") {
                    let depth = 1;
                    let open = previous - 1;
                    for (; open >= 0 && depth; open -= 1) {
                        if (code[open] === "}") depth += 1;
                        else if (code[open] === "{") depth -= 1;
                    }
                    if (/\bdo\s*$/.test(code.slice(0, open + 1))) continue;
                }
            }
        } else if (keyword === "else" && /^if\b/.test(code.slice(next))) continue;
        if (code[next] !== "{") errors.push({ start: match.index, message: `${keyword} body requires braces` });
        else {
            let body = next + 1;
            while (body < code.length && /\s/.test(code[body])) body += 1;
            if (code[body] !== "}" && code.lastIndexOf("\n", body) === code.lastIndexOf("\n", next)) {
                errors.push({ start: match.index, message: `line ${code.slice(0, match.index).split("\n").length} puts a statement on the control-flow line` });
            }
        }
    }
    return errors;
}

// 仅按源码根下的全限定名定位父类，重复定义和缺少源码均不视为继承证据。
export function javaSourceResolver(files, read) {
    const index = new Map();
    for (const file of files) {
        const match = file.replaceAll("\\", "/").match(/(?:^|\/)src\/main\/java\/(.+)\.java$/);
        if (!match) continue;
        const name = match[1].replaceAll("/", ".");
        index.set(name, index.has(name) ? null : file);
    }
    const cache = new Map();
    return name => {
        const file = index.get(name);
        if (!file) return undefined;
        if (!cache.has(name)) cache.set(name, read(file));
        return cache.get(name);
    };
}

function inheritsPeachEntity(code, head, resolveSource) {
    const seen = new Set();
    while (true) {
        const parent = head.match(/\bclass\s+\w+\s+extends\s+([\w.]+)/)?.[1];
        if (!parent) return false;
        const pkg = code.match(/\bpackage\s+([\w.]+)\s*;/)?.[1];
        const imports = [...code.matchAll(/\bimport\s+([\w.]+)\s*;/g)].map(match => match[1]);
        const qualified = parent.includes(".") ? parent :
            imports.find(name => name.endsWith("." + parent)) ?? (pkg ? pkg + "." + parent : parent);
        if (qualified === "com.peach.common.PeachEntity") return true;
        if (seen.has(qualified)) return false;
        seen.add(qualified);
        const source = resolveSource?.(qualified);
        if (!source) return false;
        code = maskAnnotations(maskNonCode(source));
        const packageName = code.match(/\bpackage\s+([\w.]+)\s*;/)?.[1];
        const type = findTypes(code).find(item => item.kind === "class" && packageName + "." + item.name === qualified);
        if (!type) return false;
        head = code.slice(type.start, type.open);
    }
}

function checkModels(text, code, types, fields, resolveSource) {
    const errors = [];
    const report = (rule, item, message) => errors.push({ rule, start: item.start, message });
    for (const type of types) {
        if (!/(?:DO|DTO|VO|QO)$/.test(type.name) || type.name === "PeachDO") continue;
        const head = code.slice(type.start, type.open);
        const own = fields.filter(field => field.owner === type.start);
        if (/DTO$/.test(type.name) && /\bextends\s+[\w.]*DO\b/.test(head)) report("model.dto", type, `${type.name} DTO must not extend DO`);
        if (/QO$/.test(type.name) && !inheritsPeachEntity(code, head, resolveSource)) report("model.qo", type, `${type.name} QO must extend PeachEntity`);
        if (!/\bextends\b/.test(head) && !/\bSerializable\b/.test(head)) report("java.serial-version", type, `${type.name} model is missing Serializable`);
        const serial = own.find(field => field.name === "serialVersionUID");
        if (!serial) report("java.serial-version", type, `${type.name} is missing its own serialVersionUID`);
        else if (!/@(?:java\.io\.)?Serial\b/.test(text.slice(serial.segment, serial.start)) || !serial.constant || serial.type !== "long" || /^[-+]?[01][lL]?$/.test(serial.initializer)) {
            report("java.serial-version", serial, `${type.name} serialVersionUID requires @Serial static final long and a nontrivial value`);
        }
        const boundary = Math.max(code.lastIndexOf(";", type.start - 1), code.lastIndexOf("{", type.start - 1), code.lastIndexOf("}", type.start - 1));
        if (!schemaAnnotation(text.slice(boundary + 1, type.start))) report("swagger.model-and-controller", type, `${type.name} is missing Chinese @Schema(description)`);
        for (const field of own.filter(field => !field.constant && !field.ignored)) {
            if (!schemaAnnotation(text.slice(field.segment, field.start))) report("swagger.model-and-controller", field, `field ${field.name} is missing Chinese @Schema(description)`);
            if (/DTO$/.test(type.name) && /^(createdTime|creatorId|modifyTime|modifierId)$/.test(field.name)) report("model.dto", field, `${type.name} DTO contains server-owned audit field ${field.name}`);
        }
    }
    return errors;
}

function schemaAnnotation(text) {
    const code = maskNonCode(text);
    const pattern = /@(?:[\w.]+\.)?Schema\s*\(/g;
    let match;
    while ((match = pattern.exec(code))) {
        const end = matchingForward(code, pattern.lastIndex - 1, "(", ")");
        if (/\bdescription\s*=\s*"[^"\n]*[\u4e00-\u9fff]/.test(text.slice(match.index, end + 1))) return true;
    }
    return false;
}

if (process.argv[1] && fileURLToPath(import.meta.url) === process.argv[1]) {
    runScanCli({ kind: "java", scan: scanJavaTree });
}
