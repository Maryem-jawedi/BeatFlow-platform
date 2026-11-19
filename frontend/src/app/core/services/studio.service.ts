import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

import { environment } from '../../../environments/environment';
import { Commentaire, Portail, StatutProjet, StatutVersion, VersionAudio } from '../models/studio.models';
import { Projet } from '../models/projet.model';

/** Studio de l'équipe : versions audio, commentaires, statut et lien de partage d'un projet */
@Injectable({ providedIn: 'root' })
export class StudioService {

  private readonly api = environment.apiUrl;

  constructor(private http: HttpClient) { }

  private url(projetId: number): string {
    return `${this.api}/projets/${projetId}`;
  }

  versions(projetId: number): Observable<VersionAudio[]> {
    return this.http.get<VersionAudio[]>(`${this.url(projetId)}/versions`);
  }

  ajouterVersion(projetId: number, titre: string, fichier: File): Observable<VersionAudio> {
    const form = new FormData();
    form.append('titre', titre);
    form.append('fichier', fichier);
    return this.http.post<VersionAudio>(`${this.url(projetId)}/versions`, form);
  }

  supprimerVersion(projetId: number, versionId: number): Observable<void> {
    return this.http.delete<void>(`${this.url(projetId)}/versions/${versionId}`);
  }

  /** Le fichier est téléchargé avec le token (une balise <audio> seule ne pourrait pas l'envoyer) */
  audio(projetId: number, versionId: number): Observable<Blob> {
    return this.http.get(`${this.url(projetId)}/versions/${versionId}/audio`, { responseType: 'blob' });
  }

  commenter(projetId: number, versionId: number, positionSecondes: number, texte: string): Observable<Commentaire> {
    return this.http.post<Commentaire>(`${this.url(projetId)}/versions/${versionId}/commentaires`, { positionSecondes, texte });
  }

  basculerResolu(projetId: number, versionId: number, commentaireId: number): Observable<Commentaire> {
    return this.http.post<Commentaire>(
      `${this.url(projetId)}/versions/${versionId}/commentaires/${commentaireId}/resoudre`, {});
  }

  changerStatut(projetId: number, statut: StatutProjet): Observable<Projet> {
    return this.http.put<Projet>(`${this.url(projetId)}/statut`, { statut });
  }

  creerLien(projetId: number): Observable<{ token: string }> {
    return this.http.post<{ token: string }>(`${this.url(projetId)}/portail`, {});
  }

  supprimerLien(projetId: number): Observable<void> {
    return this.http.delete<void>(`${this.url(projetId)}/portail`);
  }

  retoursNonTraites(): Observable<{ nonTraites: number }> {
    return this.http.get<{ nonTraites: number }>(`${this.api}/studio/retours`);
  }
}

/** Portail de l'artiste : aucune authentification, seulement la clé du lien */
@Injectable({ providedIn: 'root' })
export class PortailService {

  private readonly api = `${environment.apiUrl}/portail`;

  constructor(private http: HttpClient) { }

  portail(token: string): Observable<Portail> {
    return this.http.get<Portail>(`${this.api}/${token}`);
  }

  audio(token: string, versionId: number): Observable<Blob> {
    return this.http.get(`${this.api}/${token}/versions/${versionId}/audio`, { responseType: 'blob' });
  }

  commenter(token: string, versionId: number, positionSecondes: number, texte: string, auteur: string): Observable<Commentaire> {
    return this.http.post<Commentaire>(`${this.api}/${token}/versions/${versionId}/commentaires`, { positionSecondes, texte, auteur });
  }

  decider(token: string, versionId: number, decision: StatutVersion, message: string): Observable<VersionAudio> {
    return this.http.post<VersionAudio>(`${this.api}/${token}/versions/${versionId}/decision`, { decision, message });
  }
}
