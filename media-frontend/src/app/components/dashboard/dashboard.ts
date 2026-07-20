import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router } from '@angular/router';
import { HttpClient } from '@angular/common/http';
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
  analysesMenuOpen = false;
  selectedImageType = '';
  rawName = 'Utilisateur';
  role = 'MEDECIN';

  stats: any = null;
  recentConsultations: any[] = [];
  adminStats: any = null;
  infirmierStats: any = null;
  agenda: any[] = [];

  isAddRvModalOpen = false;
  newRv: any = { nomPatient: '', type: '', heure: '', statut: 'AUJOURD\'HUI' };

  constructor(
    private dashboardService: DashboardService,
    private router: Router,
    private http: HttpClient
  ) {}

  ngOnInit(): void {
    this.rawName = localStorage.getItem('nom') || sessionStorage.getItem('nom') || 'Utilisateur';
    this.role = localStorage.getItem('role') || sessionStorage.getItem('role') || 'MEDECIN';

    this.loadDashboardData();
    this.loadAgenda();
  }

  preventClose(event: MouseEvent): void {
    event.stopPropagation();
  }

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

  openAddRvModal(): void {
    this.isAddRvModalOpen = true;
    this.newRv = { nomPatient: '', type: '', heure: '', statut: 'AUJOURD\'HUI' };
  }

  closeAddRvModal(): void {
    this.isAddRvModalOpen = false;
  }

  submitNewRv(): void {
    this.http.post('http://localhost:8082/api/rendezvous/ajouter', this.newRv).subscribe({
      next: (res) => {
        this.agenda.push(res);
        this.closeAddRvModal();
      },
      error: (err) => {
        console.error("Erreur lors de l'ajout", err);
        alert("Erreur lors de l'ajout : " + err.message);
      }
    });
  }

  loadAgenda(): void {
    this.http.get<any[]>('http://localhost:8082/api/rendezvous/liste').subscribe({
      next: (data) => this.agenda = data,
      error: (err) => console.error('Erreur chargement agenda', err)
    });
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
            this.stats = {
              totalPatients: data.stats?.totalPatients,
              totalImagesTraitees: data.stats?.totalImagesTraitees,
              totalAlertesActives: data.stats?.totalAlertesActives,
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

  toggleAnalysesMenu(): void {
    this.analysesMenuOpen = !this.analysesMenuOpen;
  }

  openImageAnalysis(typeImage: string): void {
    this.selectedImageType = typeImage;
    this.activeView = 'analyse-image';
    this.analysesMenuOpen = true;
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
    window.location.reload();
  }

  logout(): void {
    localStorage.clear();
    sessionStorage.clear();
    this.router.navigate(['/login']);
  }
}
