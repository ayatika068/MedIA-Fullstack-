import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export type AssistantMode =
  | 'question'
  | 'compte_rendu'
  | 'analyse'
  | 'ordonnance'
  | 'lettre'
  | 'resume_pdf';

export interface AssistantRequest {
  mode: AssistantMode;
  message: string;
  role: string;
}

export interface AssistantResponse {
  result: string;
  success: boolean;
  error: string;
}

@Injectable({ providedIn: 'root' })
export class AssistantService {
  private api = 'http://localhost:8082/api/assistant';

  constructor(private http: HttpClient) {}

  ask(payload: AssistantRequest): Observable<AssistantResponse> {
    return this.http.post<AssistantResponse>(`${this.api}/ask`, payload);
  }

  resumePdf(file: File, role: string): Observable<AssistantResponse> {
    const formData = new FormData();
    formData.append('file', file);
    formData.append('role', role);
    return this.http.post<AssistantResponse>(`${this.api}/resume-pdf`, formData);
  }
}
