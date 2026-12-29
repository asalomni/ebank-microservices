import { Component, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { Account } from '../model/account.model';
import { Auth } from '../auth';
import { API } from '../config';

@Component({
  imports: [FormsModule, DatePipe, DecimalPipe],
  selector: 'app-accounts',
  styleUrl: './accounts.css',
  templateUrl: './accounts.html',
})
export class Accounts {
  private http = inject(HttpClient);
  auth = inject(Auth);

  accounts = signal<Account[]>([]);
  loading = signal(true);
  message = signal('');
  error = signal('');

  accountId = '';
  type = 'CREDIT';
  amount: number | null = null;

  constructor() { this.refresh(); }

  refresh() {
    // A client only receives their own accounts, an advisor receives all of them
    const path = this.auth.hasRole('ADVISOR') ? 'accounts' : 'accounts/mine';
    this.http.get<Account[]>(`${API}/EBANK-SERVICE/${path}`).subscribe({
      next: accounts => {
        this.accounts.set(accounts);
        this.accountId ||= accounts[0]?.id ?? '';
        this.loading.set(false);
      },
      error: () => {
        this.error.set('Les comptes ne sont pas disponibles pour le moment.');
        this.loading.set(false);
      }
    });
  }

  addOperation() {
    this.message.set('');
    this.error.set('');
    this.http.post(`${API}/EBANK-SERVICE/accounts/${this.accountId}/operations`, { type: this.type, amount: this.amount })
      .subscribe({
        next: () => { this.message.set('Opération enregistrée.'); this.amount = null; this.refresh(); },
        error: (e: HttpErrorResponse) => this.error.set(e.status === 409
          ? 'Solde insuffisant.'
          : 'Opération refusée. Vérifiez le montant.')
      });
  }
}
