import { describe, expect, it } from 'vitest';
import { toCsv } from '../utils/csv';

describe('toCsv', () => {
    it('adds BOM and escapes commas and quotes', () => {
        const csv = toCsv(
            ['姓名', '备注'],
            [['李阿姨', '邻居,好友'], ['王叔叔', '说"恭喜"']]
        );

        expect(csv.startsWith('\uFEFF')).toBe(true);
        expect(csv).toContain('"邻居,好友"');
        expect(csv).toContain('"说""恭喜"""');
        expect(csv.endsWith('\r\n')).toBe(true);
    });
});
