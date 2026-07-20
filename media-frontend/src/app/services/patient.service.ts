import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface Patient {
  id?: number;
  nom: string;
  prenom: string;
  dateNaissance: string; // YYYY-MM-DD
  genre: string;
  telephone?: string;
  email?: string;
  adresse?: string;
  ville?: string;
  codePostal?: string;
  poids?: number;
  taille?: number;
  statut?: string;
  motif?: string;
  derniereVisite?: string;
  groupeSanguin?: string;
}

@Injectable({ providedIn: 'root' })
export class PatientService {
  private api = 'http://localhost:8082/api/patients';

  constructor(private http: HttpClient) {}

  getAll(): Observable<Patient[]> {
    return this.http.get<Patient[]>(`${this.api}/liste`);
  }

  getById(id: number): Observable<Patient> {
    return this.http.get<Patient>(`${this.api}/${id}`);
  }

  create(patient: Patient): Observable<Patient> {
    return this.http.post<Patient>(`${this.api}/creer`, patient);
  }

  update(id: number, patient: Patient): Observable<Patient> {
    return this.http.put<Patient>(`${this.api}/modifier/${id}`, patient);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.api}/supprimer/${id}`);
  }
}
