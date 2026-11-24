function escapeCell(value: unknown): string {
    const text = value === null || value === undefined ? '' : String(value);
    return `"${text.replaceAll('"', '""')}"`;
}

export function toCsv(headers: string[], rows: unknown[][]): string {
    return `\uFEFF${[headers, ...rows]
        .map((row) => row.map(escapeCell).join(','))
        .join('\r\n')}\r\n`;
}
