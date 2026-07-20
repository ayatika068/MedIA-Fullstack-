import { CommonModule } from '@angular/common';
import { Component, Input, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { AnalyseImageService, ImageAnalysisResponse } from '../../services/analyse-image.service';
import { Consultation, ConsultationService } from '../../services/consultation.service';

@Component({
  selector: 'app-analyse-image',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './analyse-image.html',
  styleUrl: './analyse-image.css',
})
export class AnalyseImageComponent implements OnInit {
  consultations = signal<Consultation[]>([]);
  selectedConsultationId = '';
  typeImage = '';
  selectedFile?: File;
  previewUrl = '';
  result = signal<ImageAnalysisResponse | null>(null);
  isLoading = signal(false);
  errorMessage = signal('');

  @Input() set selectedType(typeImage: string) {
    if (typeImage) {
      this.typeImage = typeImage;
    }
  }

  constructor(
    private analyseImageService: AnalyseImageService,
    private consultationService: ConsultationService
  ) {}

  ngOnInit(): void {
    this.consultationService.getAll().subscribe({
      next: (data) => this.consultations.set(data),
      error: () => this.errorMessage.set('Impossible de charger les consultations.'),
    });
  }

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    this.errorMessage.set('');
    this.result.set(null);

    if (!file) {
      return;
    }

    if (!file.type.startsWith('image/')) {
      this.errorMessage.set('Veuillez selectionner une image PNG, JPG ou JPEG.');
      return;
    }

    this.selectedFile = file;
    this.previewUrl = URL.createObjectURL(file);
  }

  analyser(): void {
    if (!this.selectedFile) {
      this.errorMessage.set('Veuillez choisir une image medicale.');
      return;
    }

    if (!this.selectedConsultationId) {
      this.errorMessage.set('Veuillez choisir une consultation.');
      return;
    }

    if (!this.typeImage) {
      this.errorMessage.set('Veuillez choisir le modele IA : thorax ou fracture de la main.');
      return;
    }

    this.isLoading.set(true);
    this.errorMessage.set('');
    this.result.set(null);

    this.analyseImageService
      .analyserImage(this.selectedFile, Number(this.selectedConsultationId), this.typeImage)
      .subscribe({
        next: (response) => {
          this.isLoading.set(false);
          this.result.set(response);
        },
        error: (err) => {
          this.isLoading.set(false);
          this.errorMessage.set(err.error?.message || "Erreur pendant l'analyse de l'image.");
        },
      });
  }

  reset(): void {
    this.selectedFile = undefined;
    this.previewUrl = '';
    this.result.set(null);
    this.errorMessage.set('');
  }
}
