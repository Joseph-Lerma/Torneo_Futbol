import { Service, computed, signal } from '@angular/core';
import Keycloak from 'keycloak-js';
import { environment } from '../../../environments/environment';

/** Sesión con Keycloak. La interfaz solo lee los roles para mostrar u ocultar; quien decide es el backend. */
@Service()
export class Auth {
  private readonly keycloak = new Keycloak(environment.keycloak);

  readonly autenticado = signal(false);
  readonly usuario = signal<string | null>(null);
  readonly roles = signal<string[]>([]);
  readonly equipoId = signal<number | null>(null);
  readonly esOrganizador = computed(() => this.roles().includes('organizador'));
  readonly esDelegado = computed(() => this.roles().includes('delegado'));

  /** Revisa si ya hay sesión sin sacar al usuario de la página; si Keycloak no responde, sigue como visitante. */
  async iniciar(): Promise<void> {
    try {
      const conSesion = await this.keycloak.init({
        onLoad: 'check-sso',
        silentCheckSsoRedirectUri: `${location.origin}/silent-check-sso.html`,
        pkceMethod: 'S256',
      });
      if (conSesion) {
        this.leerToken();
      }
    } catch {
      this.autenticado.set(false);
    }
  }

  login(): Promise<void> {
    return this.keycloak.login();
  }

  logout(): Promise<void> {
    return this.keycloak.logout({ redirectUri: location.origin });
  }

  /** Token vigente (se renueva si le quedan menos de 30 s) o undefined si no hay sesión. */
  async token(): Promise<string | undefined> {
    if (!this.autenticado()) {
      return undefined;
    }
    await this.keycloak.updateToken(30);
    return this.keycloak.token;
  }

  private leerToken(): void {
    const t = this.keycloak.tokenParsed ?? {};
    this.autenticado.set(true);
    this.usuario.set((t['preferred_username'] as string) ?? null);
    this.roles.set(t.realm_access?.roles ?? []);
    const equipo = t['equipo_id'];
    this.equipoId.set(equipo == null ? null : Number(equipo));
  }
}