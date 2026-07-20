import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface ImageAnalysisResult {
  typeImage: string;
  modele: string;
  prediction: string;
  confiance: number;
  observations: string[];
  recommandation: string;
}

export interface ImageAnalysisResponse {
  analyse: {
    id: number;
    typeAnalyse: string;
    typeImage: string;
    donneesEntree: string;
    resultatIA: string;
    diagnosticSuggere: string;
    tauxCertitude: number;
    dateAnalyse: string;
  };
  resultat: ImageAnalysisResult;
}

@Injectable({ providedIn: 'root' })
export class AnalyseImageService {
  private api = 'http://localhost:8082/api/ia';

  constructor(private http: HttpClient) {}

  analyserImage(
    image: File,
    consultationId: number,
    typeImage: string
  ): Observable<ImageAnalysisResponse> {
    const formData = new FormData();
    formData.append('image', image);
    formData.append('consultationId', consultationId.toString());
    formData.append('typeImage', typeImage);

    return this.http.post<ImageAnalysisResponse>(`${this.api}/analyser-image`, formData);
  }
}
