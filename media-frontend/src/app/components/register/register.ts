import { Component } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { CommonModule } from '@angular/common';
import { AuthService } from '../../services/auth';

@Component({
  selector: 'app-register',
  standalone: true,
  imports: [FormsModule, RouterLink, CommonModule],
  templateUrl: './register.html',
  styleUrl: './register.css',
})
export class Register {
  prenom = '';
  nom = '';
  email = '';
  password = '';
  confirmPassword = '';
  role: 'ADMIN' | 'MEDECIN' | 'INFIRMIER' = 'ADMIN';

  // Champs optionnels
  specialite = '';
  rpps = '';
  service = '';

  acceptTerms = false;
  showPassword = false;
  showConfirm = false;
  isLoading = false;
  errorMessage = '';

  private passwordRegex = /^(?=.*[A-Z])(?=.*\d)(?=.*[@$!%*?&#])[A-Za-z\d@$!%*?&#]{8,}$/;

  constructor(
    private router: Router,
    private authService: AuthService
  ) {}

  selectRole(r: 'ADMIN' | 'MEDECIN' | 'INFIRMIER') {
    this.role = r;
  }

  togglePassword() {
    this.showPassword = !this.showPassword;
  }

  toggleConfirm() {
    this.showConfirm = !this.showConfirm;
  }

  passwordValid(): boolean {
    return this.passwordRegex.test(this.password);
  }

  onRegister() {
    this.errorMessage = '';

    if (!this.prenom || !this.nom || !this.email || !this.password || !this.confirmPassword) {
      this.errorMessage = 'Veuillez remplir tous les champs obligatoires.';
      return;
    }

    if (!this.passwordValid()) {
      this.errorMessage = 'Le mot de passe ne respecte pas les critères requis.';
      return;
    }

    if (this.password !== this.confirmPassword) {
      this.errorMessage = 'Les mots de passe ne correspondent pas.';
      return;
    }

    if (!this.acceptTerms) {
      this.errorMessage = 'Veuillez accepter les conditions d\'utilisation.';
      return;
    }

    this.isLoading = true;

    const payload: any = {
      username: `${this.prenom} ${this.nom}`,
      email: this.email,
      password: this.password,
      role: this.role,
    };

    if (this.role === 'MEDECIN') {
      payload.specialite = this.specialite;
      payload.rpps = this.rpps;
      payload.service = this.service;
    } else if (this.role === 'INFIRMIER') {
      payload.service = this.service;
    }

    this.authService.register(payload).subscribe({
      next: (res) => {
        this.isLoading = false;
        this.router.navigate(['/login']);
      },
      error: (err) => {
        this.isLoading = false;
        this.errorMessage = err.error?.message || 'Erreur lors de l\'inscription.';
      },
    });
  }
}
