import { Component, inject } from '@angular/core';
import { Router } from '@angular/router';
import { Auth } from '../auth';

@Component({
  selector: 'app-login',
  template: `
    <div class="mx-auto text-center" style="max-width: 360px">
      <h4 class="mb-3">Bienvenue sur E-Bank</h4>
      @if (auth.unavailable()) {
        <div class="alert alert-danger">Keycloak ne répond pas. Vérifiez qu'il est démarré, puis rechargez la page.</div>
      } @else {
        <button class="btn btn-primary w-100" (click)="auth.login()">Se connecter avec Keycloak</button>
        <p class="text-muted small mt-3">Comptes de démonstration : client1, client2, advisor.</p>
      }
    </div>`
})
export class Login {
  auth = inject(Auth);

  constructor() {
    // Keycloak sends the user back to this page after the login
    if (this.auth.loggedIn()) {
      inject(Router).navigate([this.auth.hasRole('ADVISOR') ? '/advisor' : '/credits']);
    }
  }
}
