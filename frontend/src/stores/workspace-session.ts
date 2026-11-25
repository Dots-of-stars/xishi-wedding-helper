import { useActivityStore } from './activity';
import { useGameStore } from './games';
import { useGiftStore } from './gifts';
import { useTaskStore } from './tasks';

export function resetWorkspaceStores(): void {
    useTaskStore().reset();
    useGiftStore().reset();
    useGameStore().reset();
    useActivityStore().reset();
}
