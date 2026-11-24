import { request } from './client';
import type { GameItem } from '../types/api';

export function getGames(): Promise<GameItem[]> {
    return request('/api/games');
}
