export function formatDateTime(value?: string | null): string {
    if (!value) {
        return '未设置';
    }
    const date = new Date(value);
    if (Number.isNaN(date.getTime())) {
        return '时间格式异常';
    }
    return new Intl.DateTimeFormat('zh-CN', {
        month: '2-digit',
        day: '2-digit',
        hour: '2-digit',
        minute: '2-digit'
    }).format(date);
}

export function formatCountdown(milliseconds: number): string {
    const totalSeconds = Math.max(0, Math.floor(milliseconds / 1000));
    const hours = Math.floor(totalSeconds / 3600);
    const minutes = Math.floor((totalSeconds % 3600) / 60);
    const seconds = totalSeconds % 60;
    return `${String(hours).padStart(2, '0')}小时`
        + `${String(minutes).padStart(2, '0')}分`
        + `${String(seconds).padStart(2, '0')}秒`;
}

export function formatCurrency(value: number): string {
    return new Intl.NumberFormat('zh-CN', {
        style: 'currency',
        currency: 'CNY'
    }).format(value);
}
