import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../../core/auth.service';

@Component({
  selector: 'app-admin-login',
  imports: [ReactiveFormsModule],
  template: `
    <div class="shell">
      <div class="box fade-in">
        <div class="box__head">
          <img src="/brand/logo-placeholder.svg" alt="" class="mark" />
          <h1>Admin sign in</h1>
          <p class="small muted">Pishon Ayurvedic Herbal Products</p>
        </div>

        @if (error()) { <div class="notice notice--err">{{ error() }}</div> }

        <form [formGroup]="form" (ngSubmit)="submit()">
          <div class="field">
            <label for="email">Email</label>
            <input id="email" class="input" formControlName="email" type="email"
                   autocomplete="username" />
          </div>
          <div class="field">
            <label for="password">Password</label>
            <input id="password" class="input" formControlName="password" type="password"
                   autocomplete="current-password" />
          </div>
          <button class="btn btn--primary btn--block" type="submit"
                  [disabled]="form.invalid || busy()">
            {{ busy() ? 'Signing in...' : 'Sign in' }}
          </button>
        </form>

        <p class="small muted note">
          There is no public registration. The owner account is created once at
          first startup and its password is printed to the server console.
        </p>
      </div>
    </div>
  `,
  styles: [`
    .shell { min-height: 100vh; display: grid; place-items: center; padding: 2rem 1rem;
             background: linear-gradient(152deg, var(--green-950), var(--green-800)); }
    .box { width: 100%; max-width: 400px; background: var(--cream-50);
           border-radius: var(--radius); padding: 2rem; box-shadow: var(--shadow-lg); }
    .box__head { text-align: center; margin-bottom: 1.5rem; }
    .box__head h1 { font-size: 1.6rem; margin-bottom: .1rem; }
    .mark { width: 54px; height: 54px; margin: 0 auto .8rem; }
    .note { margin-top: 1.25rem; text-align: center; }
  `],
})
export class AdminLoginPage {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  readonly busy = signal(false);
  readonly error = signal<string | null>(null);

  readonly form = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', Validators.required],
  });

  submit(): void {
    if (this.form.invalid) {
      return;
    }
    this.busy.set(true);
    this.error.set(null);

    const { email, password } = this.form.getRawValue();
    this.auth.login(email, password).subscribe({
      next: () => this.router.navigate(['/admin/dashboard']),
      error: () => {
        // Same message whatever went wrong, so this cannot be used to
        // discover which email addresses exist.
        this.error.set('Invalid email or password');
        this.busy.set(false);
      },
    });
  }
}
