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
  groupeSanguin = '';
  statut = 'Actif';
  motif = '';
  derniereVisite = '';

  // Pagination, Sorting, Filtering State
  currentPage = signal(1);
  pageSize = 5;
  
  currentFilter = signal<'ALL' | 'ACTIF' | 'ATTENTE'>('ALL');
  currentSort = signal<'NONE' | 'NAME_ASC' | 'NAME_DESC'>('NONE');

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
        this.applyFiltersAndSort();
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
    this.currentPage.set(1); // Reset to first page on search
    this.applyFiltersAndSort();
  }

  toggleFilter() {
    const filters: ('ALL' | 'ACTIF' | 'ATTENTE')[] = ['ALL', 'ACTIF', 'ATTENTE'];
    const nextIndex = (filters.indexOf(this.currentFilter()) + 1) % filters.length;
    this.currentFilter.set(filters[nextIndex]);
    this.currentPage.set(1);
    this.applyFiltersAndSort();
  }

  toggleSort() {
    const sorts: ('NONE' | 'NAME_ASC' | 'NAME_DESC')[] = ['NONE', 'NAME_ASC', 'NAME_DESC'];
    const nextIndex = (sorts.indexOf(this.currentSort()) + 1) % sorts.length;
    this.currentSort.set(sorts[nextIndex]);
    this.applyFiltersAndSort();
  }

  applyFiltersAndSort() {
    let result = [...this.patients()];

    // 1. Text Search
    if (this.searchTerm.trim()) {
      const term = this.searchTerm.toLowerCase();
      result = result.filter(p =>
        p.nom.toLowerCase().includes(term) ||
        p.prenom.toLowerCase().includes(term) ||
        (p.email && p.email.toLowerCase().includes(term)) ||
        (p.telephone && p.telephone.includes(term))
      );
    }

    // 2. Status Filter
    if (this.currentFilter() !== 'ALL') {
      result = result.filter(p => {
        const statut = (p.statut || 'Actif').toUpperCase();
        if (this.currentFilter() === 'ACTIF') return statut.includes('ACTIF');
        if (this.currentFilter() === 'ATTENTE') return statut.includes('ATTENTE') || statut.includes('RAPPORT');
        return true;
      });
    }

    // 3. Sorting
    if (this.currentSort() === 'NAME_ASC') {
      result.sort((a, b) => (a.nom + a.prenom).localeCompare(b.nom + b.prenom));
    } else if (this.currentSort() === 'NAME_DESC') {
      result.sort((a, b) => (b.nom + b.prenom).localeCompare(a.nom + a.prenom));
    }

    this.filteredPatients.set(result);
  }

  // Pagination getters & methods
  get paginatedPatients() {
    const start = (this.currentPage() - 1) * this.pageSize;
    return this.filteredPatients().slice(start, start + this.pageSize);
  }

  get totalPages() {
    return Math.ceil(this.filteredPatients().length / this.pageSize) || 1;
  }

  nextPage() {
    if (this.currentPage() < this.totalPages) {
      this.currentPage.update(p => p + 1);
    }
  }

  prevPage() {
    if (this.currentPage() > 1) {
      this.currentPage.update(p => p - 1);
    }
  }

  setPage(page: number) {
    if (page >= 1 && page <= this.totalPages) {
      this.currentPage.set(page);
    }
  }

  getMathMin(a: number, b: number): number {
    return Math.min(a, b);
  }

  getPagesArray(): number[] {
    return Array.from({ length: this.totalPages }, (_, i) => i + 1);
  }

  openAddModal() {
    this.isEdit = false;
    this.currentPatientId = undefined;
    this.isSaving.set(false);
    this.nom = ''; this.prenom = ''; this.dateNaissance = '';
    this.genre = 'M'; this.telephone = ''; this.email = '';
    this.adresse = ''; this.ville = ''; this.codePostal = '';
    this.poids = undefined; this.taille = undefined;
    this.statut = 'Actif'; this.motif = ''; this.derniereVisite = ''; this.groupeSanguin = '';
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
    this.statut = patient.statut || 'Actif';
    this.motif = patient.motif || '';
    this.derniereVisite = patient.derniereVisite || '';
    this.groupeSanguin = patient.groupeSanguin || '';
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
      poids: this.poids, taille: this.taille,
      statut: this.statut, motif: this.motif, derniereVisite: this.derniereVisite, groupeSanguin: this.groupeSanguin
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

  calculateAge(dateNaissance: string): number {
    if (!dateNaissance) return 0;
    const today = new Date();
    const birthDate = new Date(dateNaissance);
    let age = today.getFullYear() - birthDate.getFullYear();
    const m = today.getMonth() - birthDate.getMonth();
    if (m < 0 || (m === 0 && today.getDate() < birthDate.getDate())) {
      age--;
    }
    return age;
  }

  colors = [
    { bg: '#0e9f6e', color: 'white' },
    { bg: '#3f83f8', color: 'white' },
    { bg: '#9061f9', color: 'white' },
    { bg: '#f05252', color: 'white' }
  ];

  getAvatarBg(index: number) {
    return this.colors[index % this.colors.length].bg;
  }

  getAvatarColor(index: number) {
    return this.colors[index % this.colors.length].color;
  }

  getStatusClass(statut?: string): string {
    const s = (statut || 'Actif').toLowerCase();
    if (s.includes('actif')) return 'status-actif';
    if (s.includes('attente')) return 'status-attente';
    if (s.includes('rapport')) return 'status-rapport';
    return 'status-actif';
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