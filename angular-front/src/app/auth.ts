import { Injectable, computed, signal } from '@angular/core';
import Keycloak, { KeycloakTokenParsed } from 'keycloak-js';
import { KEYCLOAK_URL } from './config';

/** OpenID Connect login (authorization code + PKCE). The password is only typed on the Keycloak page. */
@Injectable({ providedIn: 'root' })
export class Auth {
  private readonly keycloak = new Keycloak({ url: KEYCLOAK_URL, realm: 'ebank', clientId: 'ebank-angular' });
  private readonly claims = signal<KeycloakTokenParsed | undefined>(undefined);

  readonly unavailable = signal(false);
  readonly loggedIn = computed(() => !!this.claims());
  readonly username = computed<string>(() => this.claims()?.['preferred_username'] ?? '');
  readonly roles = computed<string[]>(() => this.claims()?.realm_access?.roles ?? []);

  hasRole(role: string): boolean { return this.roles().includes(role); }

  /** Called once at startup: restores the session if the user is already logged in. */
  async init(): Promise<void> {
    try {
      await this.keycloak.init({ onLoad: 'check-sso', pkceMethod: 'S256', checkLoginIframe: false });
      this.claims.set(this.keycloak.tokenParsed);
    } catch {
      this.unavailable.set(true);
    }
  }

  login(): Promise<void> {
    return this.keycloak.login({ redirectUri: `${location.origin}/login` });
  }

  logout(): Promise<void> {
    return this.keycloak.logout({ redirectUri: `${location.origin}/login` });
  }

  /** Valid access token, renewed when it is about to expire. */
  async token(): Promise<string | null> {
    if (!this.loggedIn()) return null;
    try {
      if (await this.keycloak.updateToken(30)) this.claims.set(this.keycloak.tokenParsed);
      return this.keycloak.token ?? null;
    } catch {
      this.claims.set(undefined); // the session has expired
      return null;
    }
  }
}
