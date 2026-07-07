import { Component, OnInit, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ConsultationService, Consultation } from '../../services/consultation.service';
import { PatientService, Patient } from '../../services/patient.service';

@Component({
  selector: 'app-consultations',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './consultations.html',
  styleUrl: './consultations.css',
})
export class ConsultationsComponent implements OnInit {
  consultations = signal<Consultation[]>([]);
  patients = signal<Patient[]>([]);

  showModal = signal(false);
  isEdit = false;
  isSaving = signal(false);
  currentConsultationId?: number;

  selectedPatientId = '';
  constantesSaisies = '';
  rapportMedecin = '';
  currentUserId?: number;

  constructor(
    private consultationService: ConsultationService,
    private patientService: PatientService
  ) {}

  ngOnInit() {
    this.loadConsultations();
    this.loadPatients();
    this.currentUserId = 1;
  }

  loadConsultations() {
    this.consultationService.getAll().subscribe({
      next: (data) => this.consultations.set(data),
      error: (err) => console.error('Erreur consultations', err)
    });
  }

  loadPatients() {
    this.patientService.getAll().subscribe({
      next: (data) => this.patients.set(data),
      error: (err) => console.error('Erreur patients', err)
    });
  }

  openAddModal() {
    this.isEdit = false; this.currentConsultationId = undefined;
    this.isSaving.set(false); this.selectedPatientId = '';
    this.constantesSaisies = ''; this.rapportMedecin = '';
    this.showModal.set(true);
  }

  openEditModal(c: Consultation) {
    this.isEdit = true; this.currentConsultationId = c.id;
    this.isSaving.set(false);
    this.selectedPatientId = c.patient?.id?.toString() || '';
    this.constantesSaisies = c.constantesSaisies || '';
    this.rapportMedecin = c.rapportMedecin || '';
    this.showModal.set(true);
  }

  closeModal() { this.showModal.set(false); }

  saveConsultation() {
    if (!this.selectedPatientId || !this.rapportMedecin) {
      alert('Veuillez sélectionner un patient et rédiger un rapport.');
      return;
    }
    const patient = this.patients().find(p => p.id === parseInt(this.selectedPatientId));
    if (!patient) { alert('Patient introuvable.'); return; }

    this.isSaving.set(true);
    const payload: Consultation = {
      constantesSaisies: this.constantesSaisies,
      rapportMedecin: this.rapportMedecin,
      patient: patient,
      utilisateur: { id: this.currentUserId || 1 }
    };

    if (this.isEdit && this.currentConsultationId) {
      this.consultationService.update(this.currentConsultationId, payload).subscribe({
        next: () => { this.isSaving.set(false); this.loadConsultations(); this.closeModal(); },
        error: (err) => { this.isSaving.set(false); alert(err.error?.message || 'Erreur modification.'); }
      });
    } else {
      this.consultationService.create(payload).subscribe({
        next: () => { this.isSaving.set(false); this.loadConsultations(); this.closeModal(); },
        error: (err) => { this.isSaving.set(false); alert(err.error?.message || 'Erreur création.'); }
      });
    }
  }

  deleteConsultation(id: number) {
    if (confirm('Supprimer cette consultation ?')) {
      this.consultationService.delete(id).subscribe({
        next: () => this.loadConsultations(),
        error: (err) => alert(err.error?.message || 'Erreur suppression.')
      });
    }
  }
}