import { Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { HttpClient } from '@angular/common/http';
import { DatePipe, DecimalPipe } from '@angular/common';
import { timer } from 'rxjs';
import { API } from '../config';
import { channelLabel, statusBadge, statusLabel } from './credit-status';

interface Credit {
  reference: string; amount: number; months: number; status: string;
  reason?: string; channel?: string; createdAt: string;
}
interface Notification { eventId: string; message: string; }

@Component({
  selector: 'app-client-credits',
  imports: [FormsModule, DatePipe, DecimalPipe],
  template: `
    @for (n of notifications(); track n.eventId) {
      <div class="alert alert-info py-2">{{ n.message }}</div>
    }

    <h4>Demander un crédit</h4>
    @if (!confirming()) {
      <form class="row g-2 mb-3" (ngSubmit)="confirming.set(true)">
        <div class="col-auto"><input class="form-control" type="number" min="1" name="a" placeholder="Montant (MAD)" aria-label="Montant" [(ngModel)]="amount" required></div>
        <div class="col-auto"><input class="form-control" type="number" min="1" name="m" placeholder="Durée (mois)" aria-label="Durée en mois" [(ngModel)]="months" required></div>
        <div class="col-auto"><button class="btn btn-primary" [disabled]="!valid()">Continuer</button></div>
      </form>
    } @else {
      <div class="card p-3 mb-3" style="max-width: 480px">
        <p>Vous demandez <strong>{{ amount | number }} MAD</strong> sur <strong>{{ months }} mois</strong>. Confirmez-vous le dépôt ?</p>
        <div>
          <button class="btn btn-success me-2" [disabled]="sending()" (click)="submit()">Confirmer</button>
          <button class="btn btn-outline-secondary" [disabled]="sending()" (click)="confirming.set(false)">Modifier</button>
        </div>
      </div>
    }
    @if (message()) { <div class="alert alert-secondary">{{ message() }}</div> }

    <h5 class="mt-4">Mes demandes</h5>
    <table class="table table-striped">
      <thead><tr><th>Référence</th><th>Montant</th><th>Mois</th><th>Canal</th><th>Statut</th><th>Motif</th><th>Date</th></tr></thead>
      <tbody>
        @for (c of credits(); track c.reference) {
          <tr>
            <td>{{ c.reference }}</td><td>{{ c.amount | number }}</td><td>{{ c.months }}</td>
            <td>{{ channelLabel(c.channel) }}</td>
            <td><span [class]="statusBadge(c.status)">{{ statusLabel(c.status) }}</span></td>
            <td>{{ c.reason }}</td><td>{{ c.createdAt | date: 'dd/MM/yyyy HH:mm' }}</td>
          </tr>
        } @empty { <tr><td colspan="7" class="text-muted">Aucune demande.</td></tr> }
      </tbody>
    </table>

    <h5 class="mt-4">Telegram</h5>
    <button class="btn btn-outline-secondary btn-sm" (click)="telegramCode()">Obtenir un code de liaison</button>
    @if (code()) { <span class="ms-2">Envoyez <code>/link {{ code() }}</code> au bot (valable 5 minutes).</span> }`
})
export class ClientCredits {
  private http = inject(HttpClient);
  statusLabel = statusLabel;
  statusBadge = statusBadge;
  channelLabel = channelLabel;

  amount: number | null = null;
  months: number | null = null;
  confirming = signal(false);
  sending = signal(false);
  credits = signal<Credit[]>([]);
  notifications = signal<Notification[]>([]);
  message = signal('');
  code = signal('');

  constructor() {
    // Shows a decision or a Telegram request without reloading the page
    timer(0, 5000).pipe(takeUntilDestroyed()).subscribe(() => this.refresh());
  }

  valid(): boolean {
    return !!this.amount && this.amount > 0 && !!this.months && this.months > 0 && Number.isInteger(this.months);
  }

  refresh() {
    this.http.get<Credit[]>(`${API}/CREDIT-SERVICE/credits/mine`)
      .subscribe({ next: c => this.credits.set(c), error: () => {} });
    this.http.get<Notification[]>(`${API}/NOTIFICATION-SERVICE/notifications`)
      .subscribe({ next: n => this.notifications.set(n), error: () => {} });
  }

  submit() {
    this.sending.set(true);
    this.http.post<Credit>(`${API}/CREDIT-SERVICE/credits`, { amount: this.amount, months: this.months }).subscribe({
      next: c => {
        this.message.set(`Demande enregistrée. Référence : ${c.reference}`);
        this.amount = this.months = null;
        this.confirming.set(false);
        this.sending.set(false);
        this.refresh();
      },
      error: () => {
        this.message.set("La demande n'a pas pu être envoyée. Vérifiez la liste avant de recommencer.");
        this.confirming.set(false);
        this.sending.set(false);
      }
    });
  }

  telegramCode() {
    this.http.post<{ code: string }>(`${API}/CREDIT-SERVICE/credits/telegram-code`, {}).subscribe({
      next: r => this.code.set(r.code),
      error: () => this.message.set('Le code n’a pas pu être créé. Réessayez.')
    });
  }
}
