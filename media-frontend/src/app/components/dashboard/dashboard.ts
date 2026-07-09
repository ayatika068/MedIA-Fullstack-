import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router } from '@angular/router';
import { DashboardService } from '../../services/dashboard.service';
import { AssistantComponent } from '../assistant/assistant';
import { PatientsComponent } from '../patients/patients';
import { ConsultationsComponent } from '../consultations/consultations';
import { ResumeMedicalComponent } from '../resume-medical/resume-medical';
import { AnalyseImageComponent } from '../analyse-image/analyse-image';
import { FormsModule } from '@angular/forms';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [
    CommonModule,
    AssistantComponent,
    PatientsComponent,
    ConsultationsComponent,
    ResumeMedicalComponent,
    AnalyseImageComponent,
    FormsModule
  ],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.css'
})
export class Dashboard implements OnInit {
  activeView = 'home';
  rawName = localStorage.getItem('nom') || sessionStorage.getItem('nom') || 'Utilisateur';
  role = localStorage.getItem('role') || sessionStorage.getItem('role') || 'MEDECIN';
  
  getInitials(): string {
    switch (this.role) {
      case 'ADMIN': return 'AD';
      case 'MEDECIN': return 'DR';
      case 'INFIRMIER': return 'IN';
      default: return 'UI';
    }
  }

  getDisplayName(): string {
    switch (this.role) {
      case 'ADMIN': return `Admin. ${this.rawName}`;
      case 'MEDECIN': return `Dr. ${this.rawName}`;
      case 'INFIRMIER': return `Inf. ${this.rawName}`;
      default: return this.rawName;
    }
  }
  
  stats: any = null;
  recentConsultations: any[] = [];
  adminStats: any = null;
  infirmierStats: any = null;

  constructor(
    private dashboardService: DashboardService,
    private router: Router
  ) {}

  ngOnInit(): void {
    this.loadDashboardData();
  }

  loadDashboardData(): void {
    this.dashboardService.getSummary(this.role).subscribe({
      next: (data) => {
        if (data) {
          if (this.role === 'ADMIN') {
            this.adminStats = data;
          } else if (this.role === 'INFIRMIER') {
            this.infirmierStats = data;
          } else {
            // MEDECIN
            this.stats = {
              totalPatients: data.stats?.totalPatients,
              totalImagesTraitees: data.stats?.totalImages,
              totalAlertesActives: data.stats?.alertesActives,
              precisionIA: data.stats?.precisionIA
            };
            
            this.recentConsultations = (data.activites || []).map((a: any) => ({
              id: a.id,
              date: a.dateCreation,
              patient: {
                prenom: a.patientPrenom,
                nom: a.patientNom
              }
            }));
          }
        }
      },
      error: (err) => {
        console.error('Erreur lors du chargement du dashboard', err);
      }
    });
  }

  setView(view: string): void {
    this.activeView = view;
  }

  getRoleLabel(): string {
    switch (this.role) {
      case 'ADMIN': return 'Administrateur';
      case 'MEDECIN': return 'Médecin';
      case 'INFIRMIER': return 'Infirmier(e)';
      default: return this.role;
    }
  }

  switchRole(newRole: string): void {
    this.role = newRole;
    localStorage.setItem('role', newRole);
    // Reload to ensure child components and data refetch correctly based on the new role
    window.location.reload();
  }

  logout(): void {
    localStorage.clear();
    sessionStorage.clear();
    this.router.navigate(['/login']);
  }
}
