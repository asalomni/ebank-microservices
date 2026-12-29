import { Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { timer } from 'rxjs';
import { API } from '../config';

interface Totals { count: number; debits: number; credits: number; }
interface Report {
  total: Totals;
  accounts: { accountId: string; totals: Totals }[];
  days: { date: string; totals: Totals }[];
}

const day = (date: Date) => date.toISOString().slice(0, 10);

@Component({
  selector: 'app-analytics',
  imports: [FormsModule, DatePipe, DecimalPipe],
  template: `
    <h4>Opérations bancaires en temps réel</h4>
    <form class="row g-2 mb-3 align-items-end" (ngSubmit)="refresh()">
      <div class="col-auto"><label class="form-label small mb-0" for="from">Du</label>
        <input id="from" class="form-control" type="date" name="from" [(ngModel)]="from" required></div>
      <div class="col-auto"><label class="form-label small mb-0" for="to">au</label>
        <input id="to" class="form-control" type="date" name="to" [(ngModel)]="to" required></div>
      <div class="col-auto"><button class="btn btn-outline-primary">Filtrer</button></div>
      <div class="col-auto small text-muted">
        @if (error()) { <span class="text-danger">Service indisponible, nouvel essai dans 3 secondes.</span> }
        @else if (updatedAt()) { Mis à jour à {{ updatedAt() | date: 'HH:mm:ss' }} }
      </div>
    </form>

    @if (report(); as r) {
      <div class="row text-center mb-4">
        <div class="col"><div class="card p-2"><div class="h4">{{ r.total.count }}</div>Opérations</div></div>
        <div class="col"><div class="card p-2"><div class="h4 text-danger">{{ r.total.debits | number: '1.2-2' }}</div>Total des débits (MAD)</div></div>
        <div class="col"><div class="card p-2"><div class="h4 text-success">{{ r.total.credits | number: '1.2-2' }}</div>Total des crédits (MAD)</div></div>
      </div>

      <h5>Par compte</h5>
      <table class="table table-striped">
        <thead><tr><th>Compte</th><th class="text-end">Opérations</th><th class="text-end">Débits</th><th class="text-end">Crédits</th></tr></thead>
        <tbody>
          @for (a of r.accounts; track a.accountId) {
            <tr>
              <td>{{ a.accountId }}</td><td class="text-end">{{ a.totals.count }}</td>
              <td class="text-end">{{ a.totals.debits | number: '1.2-2' }}</td>
              <td class="text-end">{{ a.totals.credits | number: '1.2-2' }}</td>
            </tr>
          } @empty { <tr><td colspan="4" class="text-muted">Aucune opération sur cette période.</td></tr> }
        </tbody>
      </table>

      <h5>Par jour</h5>
      @for (d of r.days; track d.date) {
        <div class="row align-items-center mb-2">
          <div class="col-2 small">{{ d.date | date: 'dd/MM/yyyy' }}</div>
          <div class="col-7">
            <div class="bg-danger rounded-1 mb-1" style="height: 8px" [style.width.%]="width(d.totals.debits)"></div>
            <div class="bg-success rounded-1" style="height: 8px" [style.width.%]="width(d.totals.credits)"></div>
          </div>
          <div class="col-3 small">
            <span class="text-danger">-{{ d.totals.debits | number: '1.2-2' }}</span> /
            <span class="text-success">+{{ d.totals.credits | number: '1.2-2' }}</span>
          </div>
        </div>
      }
    }`
})
export class Analytics {
  private http = inject(HttpClient);
  report = signal<Report | null>(null);
  updatedAt = signal<Date | null>(null);
  error = signal(false);
  private highest = computed(() =>
    Math.max(1, ...(this.report()?.days ?? []).flatMap(d => [d.totals.debits, d.totals.credits])));

  // From the first day of last month to today
  from = day(new Date(Date.UTC(new Date().getUTCFullYear(), new Date().getUTCMonth() - 1, 1)));
  to = day(new Date());

  constructor() {
    timer(0, 3000).pipe(takeUntilDestroyed()).subscribe(() => this.refresh());
  }

  refresh() {
    if (!this.from || !this.to) return;
    this.http.get<Report>(`${API}/DATA-ANALYTICS-SERVICE/analytics`, { params: { from: this.from, to: this.to } })
      .subscribe({
        next: r => { this.report.set(r); this.updatedAt.set(new Date()); this.error.set(false); },
        error: () => this.error.set(true)
      });
  }

  width(amount: number): number { return amount / this.highest() * 100; }
}
