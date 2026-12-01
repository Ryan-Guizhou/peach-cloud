export const DAO_COLUMN_INDENT = 8;
export const DAO_COLUMN_SLOT = 50;
export const DAO_COLUMNS_PER_LINE = 4;

export function formatDaoColumns(cells) {
    const normalized = cells.map((cell) => String(cell).trim().replace(/,+$/, ""));
    const lines = [];
    for (let offset = 0; offset < normalized.length; offset += DAO_COLUMNS_PER_LINE) {
        const row = normalized.slice(offset, offset + DAO_COLUMNS_PER_LINE);
        let line = "";
        row.forEach((cell, index) => {
            const start = DAO_COLUMN_INDENT + index * DAO_COLUMN_SLOT;
            line = line.padEnd(start, " ");
            const lastInFragment = offset + index === normalized.length - 1;
            line += lastInFragment ? cell : `${cell},`;
        });
        lines.push(line);
    }
    return lines.join("\n");
}
