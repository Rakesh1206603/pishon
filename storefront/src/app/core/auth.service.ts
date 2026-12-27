import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { tap } from 'rxjs';

export interface LoginResult {
  token: string;
  expiresInSeconds: number;
  email: string;
  displayName: string;
  role: string;
  mustChangePassword: boolean;
}

const TOKEN_KEY = 'pishon.admin.token';
const USER_KEY = 'pishon.admin.user';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);

  private readonly _token = signal<string | null>(this.read(TOKEN_KEY));
  private readonly _user = signal<LoginResult | null>(this.readUser());

  readonly user = this._user.asReadonly();
  readonly isLoggedIn = computed(() => !!this._token());
  /**
   * The login response reports the role as "OWNER" while the JWT scope claim
   * carries "ROLE_OWNER". Accepting both stops the owner being treated as
   * staff and losing Products, Reports and Settings from the menu.
   */
  readonly isOwner = computed(() => {
    const role = this._user()?.role ?? '';
    return role === 'OWNER' || role === 'ROLE_OWNER';
  });

  token(): string | null {
    return this._token();
  }

  login(email: string, password: string) {
    return this.http.post<LoginResult>('/api/admin/auth/login', { email, password }).pipe(
      tap(res => {
        this._token.set(res.token);
        this._user.set(res);
        this.write(TOKEN_KEY, res.token);
        this.write(USER_KEY, JSON.stringify(res));
      }),
    );
  }

  changePassword(currentPassword: string, newPassword: string) {
    return this.http.post<void>('/api/admin/auth/change-password', { currentPassword, newPassword });
  }

  logout(): void {
    this._token.set(null);
    this._user.set(null);
    try {
      localStorage.removeItem(TOKEN_KEY);
      localStorage.removeItem(USER_KEY);
    } catch { /* storage unavailable */ }
    this.router.navigate(['/admin/login']);
  }

  private read(key: string): string | null {
    try { return localStorage.getItem(key); } catch { return null; }
  }

  private readUser(): LoginResult | null {
    const raw = this.read(USER_KEY);
    return raw ? (JSON.parse(raw) as LoginResult) : null;
  }

  private write(key: string, value: string): void {
    try { localStorage.setItem(key, value); } catch { /* storage unavailable */ }
  }
}
