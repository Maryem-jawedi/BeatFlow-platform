import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { tap } from 'rxjs/operators';

import { environment } from '../../../environments/environment';
import { AuthResponse, RegisterRequest } from '../models/auth.models';

const USER_KEY = 'currentUser';
const TOKEN_KEY = 'token';

@Injectable({ providedIn: 'root' })
export class AuthenticationService {

  private readonly authUrl = `${environment.apiUrl}/auth`;

  constructor(private http: HttpClient) { }

  /** Connexion : appelle l'API puis mémorise le token et l'utilisateur */
  login(email: string, password: string): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.authUrl}/login`, { email, password }).pipe(
      tap(res => {
        localStorage.setItem(TOKEN_KEY, res.token);
        localStorage.setItem(USER_KEY, JSON.stringify(res));
      })
    );
  }

  /** Inscription (le compte créé est COLLABORATEUR, l'admin est notifié par email) */
  register(data: RegisterRequest): Observable<{ message: string }> {
    return this.http.post<{ message: string }>(`${this.authUrl}/register`, data);
  }

  logout(): void {
    localStorage.removeItem(USER_KEY);
    localStorage.removeItem(TOKEN_KEY);
  }

  get token(): string | null {
    return localStorage.getItem(TOKEN_KEY);
  }

  get currentUserValue(): AuthResponse | null {
    const raw = localStorage.getItem(USER_KEY);
    if (!raw) { return null; }
    try {
      return JSON.parse(raw) as AuthResponse;
    } catch {
      return null;
    }
  }

  // Gardée pour rester compatible avec le code existant du template
  currentUser(): AuthResponse | null {
    return this.currentUserValue;
  }

    get isLoggedIn(): boolean {
    return !!this.currentUserValue && !this.isTokenExpired();
  }

  get roles(): string[] {
    return this.currentUserValue?.roles ?? [];
  }

  hasRole(role: string): boolean {
    return this.roles.includes(role);
  }

  get isAdmin(): boolean {
    return this.hasRole('ADMIN');
  }
    /** Lit la date d'expiration (champ "exp") contenue dans le token JWT */
  private isTokenExpired(): boolean {
    const token = this.token;
    if (!token) { return true; }
    try {
      const payload = JSON.parse(atob(token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')));
      return payload.exp * 1000 < Date.now();
    } catch {
      return true;   // token illisible : on le considère comme invalide
    }
  }
}