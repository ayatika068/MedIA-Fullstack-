import { Component, ElementRef, ViewChild, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  AssistantService,
  AssistantMode,
} from '../../services/assistant.service';

interface Message {
  role: 'user' | 'assistant';
  text: string;
  mode?: string;
  time: string;
}

interface ModeOption {
  key: AssistantMode;
  label: string;
  icon: string;
  description: string;
  placeholder: string;
}

@Component({
  selector: 'app-assistant',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './assistant.html',
  styleUrl: './assistant.css',
})
export class AssistantComponent {
  @ViewChild('messagesEnd') messagesEnd!: ElementRef;

  userRole =
    localStorage.getItem('role') ||
    sessionStorage.getItem('role') ||
    'MEDECIN';

  modes: ModeOption[] = [
    {
      key: 'question',
      label: 'Question médicale',
      icon: '💬',
      description: 'Posez une question médicale',
      placeholder: "Ex : Quels sont les signes d'une embolie pulmonaire ?",
    },
    {
      key: 'compte_rendu',
      label: 'Compte rendu',
      icon: '📋',
      description: 'Rédiger un compte rendu',
      placeholder: 'Ex : Patient 45 ans, douleur thoracique depuis 2h, ECG normal...',
    },
    {
      key: 'analyse',
      label: "Résultats d'analyse",
      icon: '🔬',
      description: 'Expliquer des résultats',
      placeholder: 'Ex : Hémoglobine 9.2 g/dL, Ferritine 8 ng/mL, VGM 72 fL...',
    },
    {
      key: 'ordonnance',
      label: 'Ordonnance',
      icon: '💊',
      description: 'Générer une ordonnance',
      placeholder: "Ex : Infection respiratoire haute, adulte 70kg, pas d'allergie...",
    },
    {
      key: 'lettre',
      label: 'Lettre médicale',
      icon: '✉️',
      description: 'Rédiger une lettre',
      placeholder: 'Ex : Lettre de référence pour patient diabétique vers endocrinologue...',
    },
    {
      key: 'resume_pdf',
      label: 'Résumé PDF',
      icon: '📄',
      description: 'Analyser et résumer un document PDF médical',
      placeholder: '',
    },
  ];

  selectedMode = signal<ModeOption>(this.modes[0]);
  inputText = signal('');
  messages = signal<Message[]>([]);
  isLoading = signal(false);
  selectedPdf = signal<File | null>(null);
  pdfError = signal('');

  constructor(private assistantService: AssistantService) {
    // Message de bienvenue
    this.messages.update((msgs) => [
      ...msgs,
      {
        role: 'assistant',
        text: `Bonjour ! Je suis **MedIA Assistant**, votre assistant médical IA. `,
        time: this.getTime(),
      },
    ]);
  }

  selectMode(mode: ModeOption) {
    this.selectedMode.set(mode);
    this.inputText.set('');
  }

  onInputTextChange(event: Event) {
    const value = (event.target as HTMLTextAreaElement).value;
    this.inputText.set(value);
  }

  getPlaceholder(): string {
    return this.selectedMode().placeholder;
  }

  send() {
    const text = this.inputText().trim();
    if (!text || this.isLoading()) return;

    const mode = this.selectedMode();

    this.messages.update((msgs) => [
      ...msgs,
      {
        role: 'user',
        text,
        mode: mode.label,
        time: this.getTime(),
      },
    ]);

    this.inputText.set('');
    this.isLoading.set(true);
    this.scrollToBottom();

    this.assistantService
      .ask({
        mode: mode.key,
        message: text,
        role: this.userRole,
      })
      .subscribe({
        next: (res) => {
          this.isLoading.set(false);
          this.messages.update((msgs) => [
            ...msgs,
            {
              role: 'assistant',
              text: res.success ? res.result : `Erreur : ${res.error}`,
              time: this.getTime(),
            },
          ]);
          this.scrollToBottom();
        },
        error: () => {
          this.isLoading.set(false);
          this.messages.update((msgs) => [
            ...msgs,
            {
              role: 'assistant',
              text: 'Une erreur est survenue. Vérifiez votre connexion au serveur.',
              time: this.getTime(),
            },
          ]);
          this.scrollToBottom();
        },
      });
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

  sendPdf() {
    const pdf = this.selectedPdf();
    if (!pdf || this.isLoading()) return;

    this.messages.update((msgs) => [
      ...msgs,
      {
        role: 'user',
        text: `📄 Analyse du document : ${pdf.name}`,
        mode: 'Résumé PDF',
        time: this.getTime(),
      },
    ]);

    this.isLoading.set(true);
    this.pdfError.set('');
    this.scrollToBottom();

    this.assistantService.resumePdf(pdf, this.userRole).subscribe({
      next: (res) => {
        this.isLoading.set(false);
        this.selectedPdf.set(null);
        this.messages.update((msgs) => [
          ...msgs,
          {
            role: 'assistant',
            text: res.success ? res.result : `Erreur : ${res.error}`,
            time: this.getTime(),
          },
        ]);
        this.scrollToBottom();
      },
      error: () => {
        this.isLoading.set(false);
        this.pdfError.set('Erreur de connexion au serveur.');
        this.messages.update((msgs) => [
          ...msgs,
          {
            role: 'assistant',
            text: 'Une erreur est survenue lors de l\'analyse du PDF.',
            time: this.getTime(),
          },
        ]);
        this.scrollToBottom();
      },
    });
  }

  onKeydown(event: KeyboardEvent) {
    if (event.key === 'Enter' && !event.shiftKey) {
      event.preventDefault();
      this.send();
    }
  }

  copyText(text: string) {
    navigator.clipboard.writeText(text);
  }

  clearChat() {
    // garde uniquement le message de bienvenue
    this.messages.update((msgs) => (msgs.length > 0 ? [msgs[0]] : []));
  }

  formatText(text: string): string {
    return text
      .replace(/\*\*(.*?)\*\*/g, '<strong>$1</strong>')
      .replace(/\*(.*?)\*/g, '<em>$1</em>')
      .replace(/^- (.+)/gm, '<li>$1</li>')
      .replace(/(<li>.*<\/li>)/s, '<ul>$1</ul>')
      .replace(/\n/g, '<br>');
  }

  private getTime(): string {
    return new Date().toLocaleTimeString('fr-FR', {
      hour: '2-digit',
      minute: '2-digit',
    });
  }

  private scrollToBottom() {
    setTimeout(() => {
      this.messagesEnd?.nativeElement?.scrollIntoView({ behavior: 'smooth' });
    }, 100);
  }
}