import { Component } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { CommonModule } from '@angular/common';
import { AuthService } from '../../services/auth';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [FormsModule, RouterLink, CommonModule],
  templateUrl: './login.html',
  styleUrl: './login.css',
})
export class Login {
  email = '';
  password = '';
  selectedRole: 'ADMIN' | 'MEDECIN' | 'INFIRMIER' = 'ADMIN';
  showPassword = false;
  rememberMe = true;
  isLoading = false;
  errorMessage = '';

  constructor(
    private router: Router,
    private authService: AuthService
  ) {}

  selectRole(role: 'ADMIN' | 'MEDECIN' | 'INFIRMIER') {
    this.selectedRole = role;
  }

  togglePassword() {
    this.showPassword = !this.showPassword;
  }

  onLogin() {
    this.errorMessage = '';

    if (!this.email || !this.password) {
      this.errorMessage = 'Veuillez remplir tous les champs.';
      return;
    }

    this.isLoading = true;

    this.authService.login({
      email: this.email,
      password: this.password,
    }).subscribe({
      next: (res) => {
        this.isLoading = false;

        if (!res.success) {
          this.errorMessage = res.message || 'Email ou mot de passe incorrect.';
          return;
        }

        // Verify that the role matches
        if (res.role && res.role !== this.selectedRole) {
          this.errorMessage = `Ce compte n'est pas associé au rôle ${this.selectedRole}.`;
          return;
        }

        if (this.rememberMe) {
          localStorage.setItem('token', res.token);
          localStorage.setItem('role', res.role);
          localStorage.setItem('username', res.username);
        } else {
          sessionStorage.setItem('token', res.token);
          sessionStorage.setItem('role', res.role);
          sessionStorage.setItem('username', res.username);
        }

        this.router.navigate(['/dashboard']);
      },
      error: (err) => {
        this.isLoading = false;
        this.errorMessage = err.error?.message || 'Email ou mot de passe incorrect.';
      },
    });
  }
}