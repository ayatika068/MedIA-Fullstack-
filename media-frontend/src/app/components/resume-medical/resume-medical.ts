import { Component, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { AssistantService } from '../../services/assistant.service';
import { HttpClient } from '@angular/common/http';

interface TimelineEvent {
  date: string;
  title: string;
  description: string;
  tags: { label: string; color: string }[];
  isToday?: boolean;
}

interface HistoryItem {
  id: string;
  filename: string;
  date: string;
  rawSummary: string;
  timeline: TimelineEvent[];
}

interface PatientInfo {
  nom: string;
  prenom: string;
  age: number;
  sexe: string;
  id: string;
  groupeSanguin: string;
  poids: string;
  taille: string;
  imc: string;
  allergies: string[];
}

@Component({
  selector: 'app-resume-medical',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './resume-medical.html',
  styleUrl: './resume-medical.css',
})
export class ResumeMedicalComponent {
  userRole =
    localStorage.getItem('role') ||
    sessionStorage.getItem('role') ||
    'MEDECIN';

  // Recherche patient
  searchQuery = signal('');
  patients = signal<any[]>([]);
  selectedPatient = signal<any>(null);
  loadingPatients = signal(false);

  // Historique local
  history = signal<HistoryItem[]>([]);

  // PDF
  selectedPdf = signal<File | null>(null);
  pdfError = signal('');
  isAnalyzing = signal(false);

  // Timeline / résumé IA
  timeline = signal<TimelineEvent[]>([]);
  rawSummary = signal('');
  showRaw = signal(false);

  constructor(
    private assistantService: AssistantService,
    private http: HttpClient
  ) {}

  ngOnInit() {
    this.loadHistory();
  }

  loadHistory() {
    const saved = localStorage.getItem('resume_history');
    if (saved) {
      try {
        this.history.set(JSON.parse(saved));
      } catch (e) {
        console.error('Failed to parse history', e);
      }
    }
  }

  saveHistory(item: HistoryItem) {
    const current = this.history();
    const updated = [item, ...current];
    this.history.set(updated);
    localStorage.setItem('resume_history', JSON.stringify(updated));
  }

  selectHistoryItem(item: HistoryItem) {
    this.rawSummary.set(item.rawSummary);
    this.timeline.set(item.timeline);
    this.selectedPdf.set(null);
  }

  clearHistory() {
    this.history.set([]);
    localStorage.removeItem('resume_history');
    this.timeline.set([]);
    this.rawSummary.set('');
  }

  onSearchInput(event: Event) {
    const value = (event.target as HTMLInputElement).value;
    this.searchQuery.set(value);

    // Déclenche la recherche automatiquement à partir de 2 caractères
    if (value.trim().length >= 2) {
      this.searchPatients();
    } else if (value.trim().length === 0) {
      this.patients.set([]); // Vide la liste si l'utilisateur efface sa saisie
    }
  }

  searchPatients() {
    const query = this.searchQuery().trim();
    if (!query) {
      this.patients.set([]);
      return;
    }
    this.loadingPatients.set(true);
    this.http.get<any[]>(`http://localhost:8082/api/patients/liste`).subscribe({
      next: (data) => {
        this.loadingPatients.set(false);
        const q = query.toLowerCase();
        this.patients.set(
          data.filter(
            (p) =>
              p.nom?.toLowerCase().includes(q) ||
              p.prenom?.toLowerCase().includes(q)
          )
        );
      },
      error: () => { 
        this.loadingPatients.set(false); 
      },
    });
  }

  selectPatient(p: any) {
    this.selectedPatient.set({
      nom: p.nom || '',
      prenom: p.prenom || '',
      age: p.age || 0,
      sexe: p.sexe || 'N/A',
      id: p.id ? `#MED-${String(p.id).padStart(4, '0')}` : '#MED-0000',
      groupeSanguin: p.groupeSanguin || '—',
      poids: p.poids ? `${p.poids} kg` : '—',
      taille: p.taille ? `${p.taille} m` : '—',
      imc: p.imc ? String(p.imc) : '—',
      allergies: p.allergies ? p.allergies.split(',').map((a: string) => a.trim()) : [],
    });
    this.patients.set([]); // Ferme la liste déroulante
    this.searchQuery.set(''); // Réinitialise le champ de recherche
    this.timeline.set([]);
    this.rawSummary.set('');
  }

  clearPatient() {
    this.selectedPatient.set(null);
    this.timeline.set([]);
    this.rawSummary.set('');
    this.selectedPdf.set(null);
  }

  onPdfSelected(event: Event) {
    const input = event.target as HTMLInputElement;
    this.pdfError.set('');
    this.selectedPdf.set(null);
    if (input.files && input.files[0]) {
      const file = input.files[0];
      if (file.type !== 'application/pdf') {
        this.pdfError.set('Seuls les fichiers PDF sont acceptés.');
        return;
      }
      if (file.size > 10 * 1024 * 1024) {
        this.pdfError.set('Fichier trop volumineux (max 10 Mo).');
        return;
      }
      this.selectedPdf.set(file);
    }
  }

  analyserPdf() {
    const pdf = this.selectedPdf();
    if (!pdf || this.isAnalyzing()) return;

    this.isAnalyzing.set(true);
    this.pdfError.set('');
    this.timeline.set([]);
    this.rawSummary.set('');

    this.assistantService.resumePdf(pdf, this.userRole).subscribe({
      next: (res) => {
        this.isAnalyzing.set(false);
        if (res.success) {
          const parsedTimeline = this.parseToTimeline(res.result, pdf.name);
          this.rawSummary.set(res.result);
          this.timeline.set(parsedTimeline);

          // Sauvegarder dans l'historique
          const newItem: HistoryItem = {
            id: Date.now().toString(),
            filename: pdf.name,
            date: new Date().toLocaleString('fr-FR', {
              day: '2-digit', month: '2-digit', year: 'numeric', hour: '2-digit', minute: '2-digit'
            }),
            rawSummary: res.result,
            timeline: parsedTimeline
          };
          this.saveHistory(newItem);

        } else {
          this.pdfError.set(res.error || 'Erreur lors de l\'analyse.');
        }
      },
      error: () => {
        this.isAnalyzing.set(false);
        this.pdfError.set('Erreur de connexion au serveur.');
      },
    });
  }

  private parseToTimeline(text: string, filename: string): TimelineEvent[] {
    const events: TimelineEvent[] = [];
    const today = new Date().toLocaleDateString('fr-FR', {
      day: 'numeric', month: 'long', year: 'numeric'
    }).toUpperCase();

    const sections = text.split(/\n(?=📋|👤|🎯|📊|✅|##|\*\*[A-Z])/);

    sections.forEach((section) => {
      if (!section.trim()) return;

      const lines = section.trim().split('\n').filter(l => l.trim());
      if (lines.length === 0) return;

      const title = lines[0]
        .replace(/^[📋👤🎯📊✅#*\s]+/, '')
        .replace(/\*+/g, '')
        .trim();

      const description = lines.slice(1)
        .join(' ')
        .replace(/\*+/g, '')
        .replace(/\s+/g, ' ')
        .trim()
        .substring(0, 200);

      if (!title || title.length < 3) return;

      const tags = this.inferTags(title + ' ' + description);

      events.push({
        date: today,
        title: title.substring(0, 60),
        description: description || 'Aucun détail supplémentaire extrait.',
        tags,
        isToday: events.length === 0,
      });
    });

    if (events.length === 0) {
      events.push({
        date: today,
        title: `Analyse PDF : ${filename}`,
        description: text.substring(0, 300) + (text.length > 300 ? '...' : ''),
        tags: [{ label: 'DOCUMENT', color: 'blue' }],
        isToday: true,
      });
    }

    return events;
  }

  private inferTags(text: string): { label: string; color: string }[] {
    const t = text.toLowerCase();
    const tags: { label: string; color: string }[] = [];
    if (t.includes('cardio') || t.includes('cœur') || t.includes('ecg') || t.includes('tension'))
      tags.push({ label: 'CARDIOLOGIE', color: 'red' });
    if (t.includes('biol') || t.includes('analyse') || t.includes('sang') || t.includes('glyc'))
      tags.push({ label: 'BIOLOGIE', color: 'green' });
    if (t.includes('traitement') || t.includes('médicament') || t.includes('ordonnance'))
      tags.push({ label: 'TRAITEMENT', color: 'blue' });
    if (t.includes('radio') || t.includes('imagerie') || t.includes('scanner') || t.includes('irm'))
      tags.push({ label: 'IMAGERIE', color: 'purple' });
    if (t.includes('urgent') || t.includes('aigu') || t.includes('urgence'))
      tags.push({ label: 'URGENT', color: 'orange' });
    if (tags.length === 0)
      tags.push({ label: 'MÉDICAL', color: 'teal' });
    return tags.slice(0, 2);
  }

  exportWord() {
    const summary = this.rawSummary();
    if (!summary) return;

    // Convert line breaks to HTML breaks and bold/italic markup
    let formattedSummary = summary
      .replace(/\n/g, '<br>')
      .replace(/\*\*(.*?)\*\*/g, '<b>$1</b>')
      .replace(/\*(.*?)\*/g, '<i>$1</i>');

    const patientName = this.selectedPatient() ? `${this.selectedPatient()?.prenom} ${this.selectedPatient()?.nom}` : 'Patient';
    const dateStr = new Date().toLocaleDateString('fr-FR');

    const htmlContent = `
      <html xmlns:o='urn:schemas-microsoft-com:office:office' xmlns:w='urn:schemas-microsoft-com:office:word' xmlns='http://www.w3.org/TR/REC-html40'>
      <head>
        <meta charset="utf-8">
        <title>Résumé Médical</title>
        <style>
          body { font-family: 'Arial', sans-serif; }
          h1 { color: #1a7a5e; }
        </style>
      </head>
      <body>
        <h1>Résumé Médical - ${patientName}</h1>
        <p><b>Date :</b> ${dateStr}</p>
        <hr>
        <div>${formattedSummary}</div>
      </body>
      </html>
    `;

    const blob = new Blob(['\ufeff', htmlContent], { type: 'application/msword' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `resume_medical_${Date.now()}.doc`;
    a.click();
    URL.revokeObjectURL(url);
  }

  printPage() {
    window.print();
  }
}