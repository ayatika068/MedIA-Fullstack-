import { Component, OnInit, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ConsultationService, Consultation } from '../../services/consultation.service';
import { PatientService, Patient } from '../../services/patient.service';
import jsPDF from 'jspdf';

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

  downloadPdf(c: Consultation) {
    // Generate a real PDF document using jsPDF
    const doc = new jsPDF();
    
    // Header
    doc.setFontSize(22);
    doc.setTextColor(26, 122, 94); // #1a7a5e
    doc.text('Rapport de Consultation', 105, 20, { align: 'center' });
    
    doc.setFontSize(12);
    doc.setTextColor(100, 100, 100);
    doc.text(`Consultation ID: #C-${(c.id || 0).toString().padStart(4, '0')}`, 105, 28, { align: 'center' });
    
    // Line separator
    doc.setDrawColor(200, 200, 200);
    doc.line(20, 35, 190, 35);
    
    // Patient details
    doc.setFontSize(14);
    doc.setTextColor(30, 41, 59);
    doc.text('Informations du Patient', 20, 45);
    
    doc.setFontSize(12);
    doc.setTextColor(80, 80, 80);
    doc.text(`Nom complet : ${c.patient?.prenom || ''} ${c.patient?.nom || ''}`, 20, 55);
    doc.text(`Date de naissance : ${c.patient?.dateNaissance || 'N/A'}`, 20, 62);
    doc.text(`Genre : ${c.patient?.genre || 'N/A'}`, 20, 69);
    
    // Consultation details
    doc.setFontSize(14);
    doc.setTextColor(30, 41, 59);
    doc.text('Détails de la Consultation', 20, 85);
    
    doc.setFontSize(12);
    doc.setTextColor(80, 80, 80);
    
    // Format date if possible, otherwise use raw
    let dateStr = c.date ? new Date(c.date).toLocaleString('fr-FR') : 'Date inconnue';
    
    doc.text(`Date : ${dateStr}`, 20, 95);
    doc.text(`Constantes : ${c.constantesSaisies || 'Non renseignées'}`, 20, 102);
    
    // Report text (multiline)
    doc.setFontSize(14);
    doc.setTextColor(30, 41, 59);
    doc.text('Rapport Médical', 20, 118);
    
    doc.setFontSize(11);
    doc.setTextColor(50, 50, 50);
    
    const rapportLines = doc.splitTextToSize(c.rapportMedecin || 'Aucun rapport rédigé.', 170);
    doc.text(rapportLines, 20, 128);
    
    // Save the PDF
    const filename = `Consultation_C${(c.id || 0).toString().padStart(4, '0')}_${c.patient?.nom || 'Patient'}.pdf`;
    doc.save(filename);
  }
}