import { Component, EventEmitter, Input, OnChanges, Output, SimpleChanges, ViewChild } from '@angular/core';

import { Commentaire, VersionAudio, formatTemps } from '../core/models/studio.models';
import { LecteurAudioComponent } from './lecteur-audio.component';

/**
 * Une version : lecteur + commentaires horodatés.
 * Utilisé à la fois par le studio (équipe) et par le portail (artiste) ; les appels API restent chez le parent.
 */
@Component({
  selector: 'app-version-panel',
  template: `
    <app-lecteur-audio #lecteur [source]="source" [marqueurs]="version.commentaires"
                       (positionChoisie)="choisir($event)"></app-lecteur-audio>

    <!-- Nouveau commentaire à l'instant choisi -->
    <form class="bf-nouveau-commentaire mt-3" (ngSubmit)="envoyer()">
      <div class="input-group">
        <button type="button" class="btn btn-soft-primary fw-semibold" title="Instant du commentaire (cliquez sur l'onde pour le changer)">
          <i class="ri-time-line align-bottom me-1"></i>{{ temps(position) }}
        </button>
        <input class="form-control" name="texte" [(ngModel)]="texte" maxlength="1000" autocomplete="off"
               [placeholder]="'Commentaire à ' + temps(position) + ' — ex. « On peut baisser un peu la voix ici ? »'">
        <button class="btn btn-primary" type="submit" [disabled]="!texte.trim() || envoiEnCours">
          <i class="ri-send-plane-2-line align-bottom"></i><span class="d-none d-sm-inline ms-1">Commenter</span>
        </button>
      </div>
      <div class="form-text">Cliquez sur la forme d'onde pour choisir l'instant exact du commentaire.</div>
    </form>

    <!-- Liste des commentaires, dans l'ordre du morceau -->
    <div class="mt-3">
      <h6 class="text-muted text-uppercase fs-12 mb-2">
        Commentaires ({{ version.commentaires.length }})
        <span *ngIf="nonResolus" class="badge bg-soft-danger text-danger ms-1">{{ nonResolus }} à traiter</span>
      </h6>
      <p *ngIf="version.commentaires.length === 0" class="text-muted fs-13 mb-0">
        Aucun commentaire pour l'instant.
      </p>
      <div *ngFor="let c of version.commentaires" class="bf-commentaire" [class.resolu]="c.resolu">
        <button type="button" class="btn btn-sm btn-soft-primary bf-horodatage" (click)="lecteur.allerA(c.positionSecondes)"
                title="Écouter à partir de cet instant">
          <i class="ri-play-mini-fill align-bottom"></i> {{ temps(c.positionSecondes) }}
        </button>
        <div class="flex-grow-1 min-w-0">
          <div class="fs-13">
            <span class="fw-semibold">{{ c.auteur }}</span>
            <span class="badge ms-1" [class]="c.auteurType === 'CLIENT' ? 'badge ms-1 bg-soft-secondary text-secondary' : 'badge ms-1 bg-soft-primary text-primary'">
              {{ c.auteurType === 'CLIENT' ? 'Artiste' : 'Équipe' }}
            </span>
            <span class="text-muted fs-12 ms-1">{{ c.dateCreation | date:'d MMM, HH:mm' }}</span>
          </div>
          <div class="bf-commentaire-texte">{{ c.texte }}</div>
        </div>
        <button *ngIf="peutResoudre" type="button" class="btn btn-sm flex-shrink-0"
                [class]="c.resolu ? 'btn btn-sm flex-shrink-0 btn-soft-success' : 'btn btn-sm flex-shrink-0 btn-light'"
                [title]="c.resolu ? 'Traité — cliquer pour rouvrir' : 'Marquer comme traité'" (click)="resoudre.emit(c)">
          <i [class]="c.resolu ? 'ri-checkbox-circle-fill' : 'ri-checkbox-blank-circle-line'"></i>
          <span class="d-none d-md-inline ms-1">{{ c.resolu ? 'Traité' : 'À traiter' }}</span>
        </button>
        <span *ngIf="!peutResoudre && c.resolu" class="badge bg-soft-success text-success flex-shrink-0 align-self-start">Pris en compte</span>
      </div>
    </div>
  `
})
export class VersionPanelComponent implements OnChanges {

  @Input() version!: VersionAudio;
  @Input() source: Blob | null = null;
  /** L'équipe peut marquer les commentaires comme traités ; l'artiste non */
  @Input() peutResoudre = false;
  @Input() envoiEnCours = false;

  @Output() commenter = new EventEmitter<{ positionSecondes: number; texte: string }>();
  @Output() resoudre = new EventEmitter<Commentaire>();

  @ViewChild('lecteur') lecteur!: LecteurAudioComponent;

  position = 0;
  texte = '';
  temps = formatTemps;

  get nonResolus(): number {
    return this.version.commentaires.filter(c => !c.resolu).length;
  }

  ngOnChanges(changes: SimpleChanges): void {
    const avant = changes['version']?.previousValue as VersionAudio | undefined;
    if (changes['version'] && avant?.id !== this.version?.id) {
      this.position = 0;
      this.texte = '';
    }
  }

  choisir(secondes: number): void {
    this.position = secondes;
  }

  envoyer(): void {
    const texte = this.texte.trim();
    if (!texte) { return; }
    this.commenter.emit({ positionSecondes: this.position, texte });
  }

  /** Appelé par le parent quand l'API a bien enregistré le commentaire */
  commentaireEnregistre(): void {
    this.texte = '';
  }
}
