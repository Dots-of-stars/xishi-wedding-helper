import { request } from './client';
import type { FamilyActivityRecord } from '../types/api';

export function getRecentActivity(limit = 20): Promise<FamilyActivityRecord[]> {
    return request(`/api/activity?limit=${limit}`);
}
