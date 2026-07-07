import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Patient } from './patient.service';

export interface Consultation {
  id?: number;
  date?: string; // ISO date-time string
  constantesSaisies?: string;
  rapportMedecin?: string;
  patient: Patient;
  utilisateur: {
    id: number;
  };
}

@Injectable({ providedIn: 'root' })
export class ConsultationService {
  private api = 'http://localhost:8082/api/consultations';

  constructor(private http: HttpClient) {}

  getAll(): Observable<Consultation[]> {
    return this.http.get<Consultation[]>(`${this.api}/liste`);
  }

  getById(id: number): Observable<Consultation> {
    return this.http.get<Consultation>(`${this.api}/${id}`);
  }

  getByPatientId(patientId: number): Observable<Consultation[]> {
    return this.http.get<Consultation[]>(`${this.api}/patient/${patientId}`);
  }

  create(consultation: Consultation): Observable<Consultation> {
    return this.http.post<Consultation>(`${this.api}/creer`, consultation);
  }

  update(id: number, consultation: Consultation): Observable<Consultation> {
    return this.http.put<Consultation>(`${this.api}/modifier/${id}`, consultation);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.api}/supprimer/${id}`);
  }
}
