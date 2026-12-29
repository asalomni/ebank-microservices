// Labels shown for the values returned by credit-service
export function statusLabel(status: string): string {
  return status === 'PENDING' ? 'En attente' : status === 'ACCEPTED' ? 'Acceptée' : status === 'REJECTED' ? 'Refusée' : status;
}

export function statusBadge(status: string): string {
  return 'badge ' + (status === 'ACCEPTED' ? 'text-bg-success' : status === 'REJECTED' ? 'text-bg-danger' : 'text-bg-warning');
}

export function channelLabel(channel?: string): string {
  return channel === 'TELEGRAM' ? 'Telegram' : 'Angular';
}
