import { beforeEach, describe, expect, it, vi } from 'vitest';
import { request } from '../api/client';
import { getRecentFeedback, submitFeedback } from '../api/feedback';

vi.mock('../api/client', () => ({
    request: vi.fn()
}));

describe('feedback API', () => {
    beforeEach(() => {
        vi.mocked(request).mockReset();
    });

    it('submits feedback through the authenticated client', async () => {
        vi.mocked(request).mockResolvedValue({ id: 1 });

        await submitFeedback({
            page: '/dashboard/tasks',
            rating: 5,
            message: '很好用'
        });

        expect(request).toHaveBeenCalledWith('/api/feedback', {
            method: 'POST',
            body: {
                page: '/dashboard/tasks',
                rating: 5,
                message: '很好用'
            }
        });
    });

    it('requests recent feedback with a limit', async () => {
        vi.mocked(request).mockResolvedValue([]);
        await getRecentFeedback(20);
        expect(request).toHaveBeenCalledWith('/api/feedback?limit=20');
    });
});
