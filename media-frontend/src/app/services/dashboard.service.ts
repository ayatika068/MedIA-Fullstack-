import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface DashboardStats {
  totalPatients: number;
  totalImages: number;
  alertesActives: number;
  precisionIA: number;
}

export interface RecenteActivite {
  id: number;
  dateCreation: string;
  patientNom: string;
  patientPrenom: string;
}

export interface DashboardSummary {
  stats: DashboardStats;
  activites: RecenteActivite[];
}

@Injectable({
  providedIn: 'root'
})
export class DashboardService {
  private apiUrl = 'http://localhost:8082/api/dashboard';

  constructor(private http: HttpClient) {}

  getStats(): Observable<DashboardStats> {
    return this.http.get<DashboardStats>(`${this.apiUrl}/stats`);
  }

  getSummary(role: string = 'MEDECIN'): Observable<any> {
    return this.http.get<any>(`${this.apiUrl}/summary?role=${role}`);
  }
}
