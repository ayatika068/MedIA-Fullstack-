import { Component, OnInit, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { PatientService, Patient } from '../../services/patient.service';

@Component({
  selector: 'app-patients',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './patients.html',
  styleUrl: './patients.css',
})
export class PatientsComponent implements OnInit {
  patients = signal<Patient[]>([]);
  filteredPatients = signal<Patient[]>([]);
  searchTerm = '';
  isLoading = signal(true);
  loadError = signal('');

  showModal = signal(false);
  isEdit = false;
  isSaving = signal(false);
  currentPatientId?: number;

  nom = '';
  prenom = '';
  dateNaissance = '';
  genre = 'M';
  telephone = '';
  email = '';
  adresse = '';
  ville = '';
  codePostal = '';
  poids?: number;
  taille?: number;

  constructor(private patientService: PatientService) {}

  ngOnInit() {
    this.loadPatients();
  }

  loadPatients() {
    this.isLoading.set(true);
    this.loadError.set('');
    this.patientService.getAll().subscribe({
      next: (data) => {
        this.isLoading.set(false);
        this.patients.set(data);
        this.filteredPatients.set([...data]);
      },
      error: (err) => {
        this.isLoading.set(false);
        if (err.status === 401 || err.status === 403) {
          this.loadError.set('Session expirée. Redirection...');
          localStorage.clear();
          sessionStorage.clear();
          setTimeout(() => window.location.href = '/login', 1500);
        } else {
          this.loadError.set('Impossible de charger les patients.');
        }
      }
    });
  }

  filterPatients() {
    const all = this.patients();
    if (!this.searchTerm.trim()) {
      this.filteredPatients.set([...all]);
    } else {
      const term = this.searchTerm.toLowerCase();
      this.filteredPatients.set(all.filter(p =>
        p.nom.toLowerCase().includes(term) ||
        p.prenom.toLowerCase().includes(term) ||
        (p.email && p.email.toLowerCase().includes(term)) ||
        (p.telephone && p.telephone.includes(term))
      ));
    }
  }

  openAddModal() {
    this.isEdit = false;
    this.currentPatientId = undefined;
    this.isSaving.set(false);
    this.nom = ''; this.prenom = ''; this.dateNaissance = '';
    this.genre = 'M'; this.telephone = ''; this.email = '';
    this.adresse = ''; this.ville = ''; this.codePostal = '';
    this.poids = undefined; this.taille = undefined;
    this.showModal.set(true);
  }

  openEditModal(patient: Patient) {
    this.isEdit = true;
    this.currentPatientId = patient.id;
    this.isSaving.set(false);
    this.nom = patient.nom;
    this.prenom = patient.prenom;
    this.dateNaissance = patient.dateNaissance;
    this.genre = patient.genre || 'M';
    this.telephone = patient.telephone || '';
    this.email = patient.email || '';
    this.adresse = patient.adresse || '';
    this.ville = patient.ville || '';
    this.codePostal = patient.codePostal || '';
    this.poids = patient.poids;
    this.taille = patient.taille;
    this.showModal.set(true);
  }

  closeModal() { this.showModal.set(false); }

  savePatient() {
    if (!this.nom || !this.prenom || !this.dateNaissance || !this.genre) {
      alert('Veuillez remplir les champs obligatoires.');
      return;
    }
    this.isSaving.set(true);
    const payload: Patient = {
      nom: this.nom, prenom: this.prenom, dateNaissance: this.dateNaissance,
      genre: this.genre, telephone: this.telephone, email: this.email,
      adresse: this.adresse, ville: this.ville, codePostal: this.codePostal,
      poids: this.poids, taille: this.taille
    };

    if (this.isEdit && this.currentPatientId) {
      this.patientService.update(this.currentPatientId, payload).subscribe({
        next: () => { this.isSaving.set(false); this.loadPatients(); this.closeModal(); },
        error: (err) => { this.isSaving.set(false); alert(err.error?.message || 'Erreur modification.'); }
      });
    } else {
      this.patientService.create(payload).subscribe({
        next: () => { this.isSaving.set(false); this.loadPatients(); this.closeModal(); },
        error: (err) => { this.isSaving.set(false); alert(err.error?.message || 'Erreur création.'); }
      });
    }
  }

  deletePatient(id: number) {
    if (confirm('Supprimer ce patient ?')) {
      this.patientService.delete(id).subscribe({
        next: () => this.loadPatients(),
        error: (err) => alert(err.error?.message || 'Erreur suppression.')
      });
    }
  }
}