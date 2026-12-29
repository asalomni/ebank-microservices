import { Component, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { Auth } from '../auth';
import { API } from '../config';

interface Line { operationId: number; date: string; type: string; amount: number; balanceAfter: number; }
interface Statement {
  id: number; accountId: string; month: string;
  openingBalance: number; closingBalance: number; totalDebits: number; totalCredits: number;
  lines: Line[];
}

@Component({
  selector: 'app-statements',
  imports: [FormsModule, DatePipe, DecimalPipe],
  template: `
    @if (message()) { <div class="alert alert-secondary">{{ message() }}</div> }

    @if (auth.hasRole('ADVISOR')) {
      <h4>Générer les relevés mensuels</h4>
      <p class="text-muted">Le traitement se lance aussi automatiquement le premier jour de chaque mois.</p>
      <form class="row g-2" (ngSubmit)="run()">
        <div class="col-auto"><input class="form-control" type="month" name="month" aria-label="Mois" placeholder="2026-11" [(ngModel)]="month" required></div>
        <div class="col-auto"><button class="btn btn-primary" [disabled]="!month || running()">{{ running() ? 'En cours...' : 'Générer' }}</button></div>
      </form>
    } @else {
      <h4>Mes relevés</h4>
      <table class="table align-middle">
        <thead><tr><th>Mois</th><th>Compte</th><th class="text-end">Ouverture</th><th class="text-end">Débits</th><th class="text-end">Crédits</th><th class="text-end">Clôture</th><th></th></tr></thead>
        <tbody>
          @for (s of statements(); track s.id) {
            <tr>
              <td>{{ s.month }}</td><td>{{ s.accountId }}</td>
              <td class="text-end">{{ s.openingBalance | number: '1.2-2' }}</td>
              <td class="text-end">{{ s.totalDebits | number: '1.2-2' }}</td>
              <td class="text-end">{{ s.totalCredits | number: '1.2-2' }}</td>
              <td class="text-end">{{ s.closingBalance | number: '1.2-2' }}</td>
              <td class="text-end">
                <button class="btn btn-outline-secondary btn-sm me-1" (click)="opened.set(opened() === s.id ? null : s.id)">
                  {{ opened() === s.id ? 'Masquer' : 'Consulter' }}</button>
                <button class="btn btn-outline-primary btn-sm" (click)="download(s)">PDF</button>
              </td>
            </tr>
            @if (opened() === s.id) {
              <tr><td colspan="7">
                <table class="table table-sm table-striped mb-0">
                  <thead><tr><th>Date (UTC)</th><th>Type</th><th class="text-end">Montant</th><th class="text-end">Solde</th></tr></thead>
                  <tbody>
                    @for (l of s.lines; track l.operationId) {
                      <tr>
                        <td>{{ l.date | date: 'dd/MM/yyyy HH:mm' : 'UTC' }}</td>
                        <td>{{ l.type === 'DEBIT' ? 'Débit' : 'Crédit' }}</td>
                        <td class="text-end">{{ l.amount | number: '1.2-2' }}</td>
                        <td class="text-end">{{ l.balanceAfter | number: '1.2-2' }}</td>
                      </tr>
                    }
                  </tbody>
                </table>
              </td></tr>
            }
          } @empty { <tr><td colspan="7" class="text-muted">Aucun relevé pour le moment.</td></tr> }
        </tbody>
      </table>
    }`
})
export class Statements {
  private http = inject(HttpClient);
  auth = inject(Auth);

  statements = signal<Statement[]>([]);
  opened = signal<number | null>(null);
  running = signal(false);
  message = signal('');
  month = Statements.lastMonth();

  constructor() {
    if (this.auth.hasRole('CLIENT')) {
      this.http.get<Statement[]>(`${API}/RELEVES-SERVICE/statements/mine`).subscribe({
        next: s => this.statements.set(s),
        error: () => this.message.set('Les relevés ne sont pas disponibles pour le moment.')
      });
    }
  }

  run() {
    this.running.set(true);
    this.message.set('');
    this.http.post<{ month: string; statements: number }>(`${API}/RELEVES-SERVICE/statements/run`, null, { params: { month: this.month } })
      .subscribe({
        next: r => {
          this.message.set(`Traitement terminé : ${r.statements} relevé(s) enregistré(s) pour ${r.month}.`);
          this.running.set(false);
        },
        error: (e: HttpErrorResponse) => {
          this.message.set(e.status === 400
            ? 'Choisissez un mois terminé.'
            : "Le traitement a échoué. Vérifiez qu'ebank-service est démarré.");
          this.running.set(false);
        }
      });
  }

  // A plain link would not carry the token, so the file is fetched first
  download(s: Statement) {
    this.http.get(`${API}/RELEVES-SERVICE/statements/${s.id}/download`, { responseType: 'blob' }).subscribe({
      next: file => {
        const url = URL.createObjectURL(file);
        const link = document.createElement('a');
        link.href = url;
        link.download = `releve-${s.accountId}-${s.month}.pdf`;
        link.click();
        setTimeout(() => URL.revokeObjectURL(url), 1000);
      },
      error: () => this.message.set("Le relevé n'a pas pu être téléchargé.")
    });
  }

  private static lastMonth(): string {
    const now = new Date();
    return new Date(Date.UTC(now.getUTCFullYear(), now.getUTCMonth() - 1, 1)).toISOString().slice(0, 7);
  }
}
