export function parseYaml(input) {
    const lines = input.replace(/^\uFEFF/, "").replace(/\r\n/g, "\n").split("\n");
    let index = 0;

    function fail(line, message) {
        throw new Error(`line ${line + 1}: ${message}`);
    }

    function indentOf(line) {
        const matched = line.match(/^ */);
        return matched[0].length;
    }

    function isSkippable(line) {
        const trimmed = line.trim();
        return trimmed === "" || trimmed.startsWith("#");
    }

    function nextContent() {
        while (index < lines.length && isSkippable(lines[index])) index += 1;
        return index;
    }

    function parseScalar(raw, lineNumber) {
        const value = raw.trim();
        if (value.startsWith("\"")) {
            if (!value.endsWith("\"") || value.length < 2) fail(lineNumber, "unterminated string");
            return value.slice(1, -1);
        }
        if (value.startsWith("'")) {
            if (!value.endsWith("'") || value.length < 2) fail(lineNumber, "unterminated string");
            return value.slice(1, -1);
        }
        return value;
    }

    function parseBlock(keyIndent, headerLine) {
        const content = [];
        while (index < lines.length) {
            const line = lines[index];
            if (line.trim() === "") {
                content.push("");
                index += 1;
                continue;
            }
            if (indentOf(line) <= keyIndent) break;
            content.push(line);
            index += 1;
        }
        while (content.length > 0 && content[content.length - 1] === "") content.pop();
        if (content.length === 0) return "";
        const contentIndent = Math.min(...content.filter((line) => line !== "").map(indentOf));
        if (contentIndent <= keyIndent) fail(headerLine, "block scalar is not indented");
        return content.map((line) => (line === "" ? "" : line.slice(contentIndent))).join("\n");
    }

    function parseMapping(expectedIndent) {
        const result = {};
        while (true) {
            const cursor = nextContent();
            if (cursor >= lines.length) break;
            const line = lines[cursor];
            const indent = indentOf(line);
            if (indent < expectedIndent) break;
            if (indent !== expectedIndent) fail(cursor, `expected indent ${expectedIndent}`);
            if (line.trimStart().startsWith("- ")) break;
            index = cursor + 1;
            const colon = line.indexOf(":");
            if (colon === -1) fail(cursor, "expected key");
            const key = line.slice(indent, colon).trim();
            const rest = line.slice(colon + 1).trim();
            if (rest === "|") result[key] = parseBlock(indent, cursor);
            else if (rest === "") result[key] = parseNode(indent);
            else result[key] = parseScalar(rest, cursor);
        }
        return result;
    }

    function parseSequence(expectedIndent) {
        const result = [];
        while (true) {
            const cursor = nextContent();
            if (cursor >= lines.length) break;
            const line = lines[cursor];
            const indent = indentOf(line);
            if (indent < expectedIndent) break;
            if (indent !== expectedIndent || !line.trimStart().startsWith("- ")) break;
            index = cursor + 1;
            const rest = line.trimStart().slice(2).trim();
            if (rest === "") {
                result.push(parseNode(indent));
            } else if (rest.endsWith(":")) {
                const key = rest.slice(0, -1).trim();
                const value = parseNode(indent);
                result.push({ [key]: value });
            } else if (/^[^ "][^:]*:/.test(rest) && !rest.startsWith("\"") && !rest.startsWith("'")) {
                const colon = rest.indexOf(":");
                const key = rest.slice(0, colon).trim();
                const inline = rest.slice(colon + 1).trim();
                const item = {};
                if (inline === "|") item[key] = parseBlock(indent, cursor);
                else if (inline === "") item[key] = parseNode(indent + 2);
                else item[key] = parseScalar(inline, cursor);
                const more = parseMapping(indent + 2);
                result.push({ ...item, ...more });
            } else {
                result.push(parseScalar(rest, cursor));
            }
        }
        return result;
    }

    function parseNode(parentIndent) {
        const cursor = nextContent();
        if (cursor >= lines.length) return null;
        const line = lines[cursor];
        const indent = indentOf(line);
        if (indent <= parentIndent) return null;
        if (line.trimStart().startsWith("- ")) return parseSequence(indent);
        return parseMapping(indent);
    }

    const document = parseMapping(0);
    nextContent();
    if (index < lines.length) fail(index, "unexpected trailing content");
    return document;
}
