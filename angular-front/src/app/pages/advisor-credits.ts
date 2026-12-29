import { Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { HttpClient } from '@angular/common/http';
import { DatePipe, DecimalPipe } from '@angular/common';
import { timer } from 'rxjs';
import { API } from '../config';
import { channelLabel, statusBadge, statusLabel } from './credit-status';

interface Credit {
  reference: string; clientId: string; amount: number; months: number;
  status: string; reason?: string; channel?: string; createdAt: string;
}
interface Stats { pending: number; accepted: number; rejected: number; averageDecisionSeconds: number; }

@Component({
  selector: 'app-advisor-credits',
  imports: [FormsModule, DatePipe, DecimalPipe],
  template: `
    <h4>Tableau de bord des crédits</h4>
    <form class="row g-2 mb-3 align-items-end" (ngSubmit)="loadStats()">
      <div class="col-auto"><label class="form-label small mb-0" for="from">Déposées du</label>
        <input id="from" class="form-control" type="date" name="f" [(ngModel)]="from"></div>
      <div class="col-auto"><label class="form-label small mb-0" for="to">au</label>
        <input id="to" class="form-control" type="date" name="t" [(ngModel)]="to"></div>
      <div class="col-auto"><button class="btn btn-outline-primary">Filtrer</button></div>
    </form>
    @if (stats(); as s) {
      <div class="row text-center mb-4">
        <div class="col"><div class="card p-2"><div class="h4">{{ s.pending }}</div>En attente</div></div>
        <div class="col"><div class="card p-2"><div class="h4">{{ s.accepted }}</div>Acceptées</div></div>
        <div class="col"><div class="card p-2"><div class="h4">{{ s.rejected }}</div>Refusées</div></div>
        <div class="col"><div class="card p-2"><div class="h4">{{ duration(s) }}</div>Délai moyen de décision</div></div>
      </div>
    }
    @if (message()) { <div class="alert alert-secondary">{{ message() }}</div> }

    <h4>Demandes de crédit</h4>
    <table class="table table-striped align-middle">
      <thead><tr><th>Référence</th><th>Client</th><th>Canal</th><th>Montant</th><th>Mois</th><th>Date</th><th>Statut</th><th></th></tr></thead>
      <tbody>
        @for (c of credits(); track c.reference) {
          <tr>
            <td>{{ c.reference }}</td><td class="small" [title]="c.clientId">{{ c.clientId.slice(0, 8) }}</td>
            <td>{{ channelLabel(c.channel) }}</td>
            <td>{{ c.amount | number }}</td><td>{{ c.months }}</td><td>{{ c.createdAt | date: 'dd/MM/yyyy HH:mm' }}</td>
            <td><span [class]="statusBadge(c.status)">{{ statusLabel(c.status) }}</span><div class="small text-muted">{{ c.reason }}</div></td>
            <td style="min-width: 280px">
              @if (c.status === 'PENDING') {
                <input class="form-control form-control-sm mb-1" placeholder="Motif (obligatoire)" aria-label="Motif" [ngModel]="reasons[c.reference]" (ngModelChange)="reasons[c.reference] = $event">
                <button class="btn btn-success btn-sm me-1" (click)="decide(c, true)">Accepter</button>
                <button class="btn btn-danger btn-sm" (click)="decide(c, false)">Refuser</button>
              }
            </td>
          </tr>
        } @empty { <tr><td colspan="8" class="text-muted">Aucune demande.</td></tr> }
      </tbody>
    </table>`
})
export class AdvisorCredits {
  private http = inject(HttpClient);
  statusLabel = statusLabel;
  statusBadge = statusBadge;
  channelLabel = channelLabel;

  credits = signal<Credit[]>([]);
  stats = signal<Stats | null>(null);
  message = signal('');
  reasons: Record<string, string> = {};
  from = '';
  to = '';

  constructor() {
    timer(0, 5000).pipe(takeUntilDestroyed()).subscribe(() => this.refresh());
  }

  refresh() {
    this.http.get<Credit[]>(`${API}/CREDIT-SERVICE/credits`)
      .subscribe({ next: c => this.credits.set(c), error: () => {} });
    this.loadStats();
  }

  loadStats() {
    const params: Record<string, string> = {};
    if (this.from) params['from'] = this.from;
    if (this.to) params['to'] = this.to;
    this.http.get<Stats>(`${API}/CREDIT-SERVICE/credits/stats`, { params })
      .subscribe({ next: s => this.stats.set(s), error: () => {} });
  }

  duration(s: Stats): string {
    if (s.accepted + s.rejected === 0) return '-';
    const seconds = Math.round(s.averageDecisionSeconds);
    if (seconds < 60) return `${seconds} s`;
    if (seconds < 3600) return `${Math.round(seconds / 60)} min`;
    return `${(seconds / 3600).toFixed(1).replace('.', ',')} h`;
  }

  decide(c: Credit, accepted: boolean) {
    const reason = (this.reasons[c.reference] ?? '').trim();
    if (!reason) { this.message.set('Le motif est obligatoire.'); return; }
    this.http.put(`${API}/CREDIT-SERVICE/credits/${c.reference}/decision`, { accepted, reason }).subscribe({
      next: () => { this.message.set(`Demande ${c.reference} traitée.`); this.refresh(); },
      error: () => this.message.set("La décision n'a pas été enregistrée. La demande est peut-être déjà traitée.")
    });
  }
}
