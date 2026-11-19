import { Component, OnInit, ViewChild } from '@angular/core';
import { ActivatedRoute } from '@angular/router';

import { ETAPES, Portail, STATUTS_VERSION, StatutVersion, VersionAudio } from '../core/models/studio.models';
import { PortailService } from '../core/services/studio.service';
import { NotificationService } from '../core/services/notification.service';
import { VersionPanelComponent } from '../audio/version-panel.component';

const CLE_NOM = 'bf-portail-nom';

/** Portail de l'artiste : ouvert avec le lien secret, sans compte */
@Component({
  selector: 'app-portail',
  templateUrl: './portail.component.html'
})
export class PortailComponent implements OnInit {

  readonly etapes = ETAPES;
  readonly statutsVersion = STATUTS_VERSION;

  token = '';
  portail?: Portail;
  selection?: VersionAudio;
  source: Blob | null = null;

  loading = true;
  introuvable = false;
  error = '';

  nom = '';
  messageDecision = '';
  decisionEnCours = false;
  commentaireEnCours = false;
  annee = new Date().getFullYear();

  @ViewChild(VersionPanelComponent) panel?: VersionPanelComponent;

  constructor(private route: ActivatedRoute, private api: PortailService, private notif: NotificationService) { }

  ngOnInit(): void {
    this.token = this.route.snapshot.paramMap.get('token') ?? '';
    try { this.nom = localStorage.getItem(CLE_NOM) ?? ''; } catch { /* stockage indisponible */ }
    this.charger();
  }

  charger(): void {
    this.loading = true;
    this.api.portail(this.token).subscribe({
      next: p => {
        this.portail = p;
        if (!this.nom) { this.nom = p.client; }
        this.loading = false;
        this.selectionner(p.versions.find(v => v.id === this.selection?.id) ?? p.versions[0]);
      },
      error: (m: string) => {
        this.loading = false;
        this.introuvable = true;
        this.error = m;
      }
    });
  }

  get indexEtape(): number {
    return Math.max(0, this.etapes.findIndex(e => e.statut === this.portail?.statut));
  }

  selectionner(v?: VersionAudio): void {
    this.messageDecision = '';
    if (!v) { this.selection = undefined; this.source = null; return; }
    if (this.selection?.id === v.id && this.source) { this.selection = v; return; }
    this.selection = v;
    this.source = null;
    this.api.audio(this.token, v.id).subscribe({
      next: blob => { if (this.selection?.id === v.id) { this.source = blob; } },
      error: (m: string) => this.notif.error(m)
    });
  }

  memoriserNom(): void {
    try { localStorage.setItem(CLE_NOM, this.nom.trim()); } catch { /* stockage indisponible */ }
  }

  commenter(e: { positionSecondes: number; texte: string }): void {
    if (!this.selection) { return; }
    const version = this.selection;
    this.memoriserNom();
    this.commentaireEnCours = true;
    this.api.commenter(this.token, version.id, e.positionSecondes, e.texte, this.nom.trim()).subscribe({
      next: c => {
        this.commentaireEnCours = false;
        version.commentaires = [...version.commentaires, c].sort((a, b) => a.positionSecondes - b.positionSecondes);
        this.panel?.commentaireEnregistre();
        this.notif.success('Commentaire envoyé à l\'équipe');
      },
      error: (m: string) => { this.commentaireEnCours = false; this.notif.error(m); }
    });
  }

  async decider(decision: StatutVersion): Promise<void> {
    if (!this.selection) { return; }
    const approuver = decision === 'APPROUVEE';
    if (!approuver && !this.messageDecision.trim() && !this.selection.commentaires.some(c => c.auteurType === 'CLIENT')) {
      this.notif.error('Expliquez ce que vous souhaitez changer (message ou commentaires sur le morceau).');
      return;
    }
    const ok = await this.notif.confirm(
      approuver ? `Vous validez « ${this.selection.titre} » comme version finale.` : 'L\'équipe sera prévenue de vos demandes.',
      approuver ? 'Oui, j\'approuve' : 'Envoyer la demande');
    if (!ok) { return; }

    const version = this.selection;
    this.decisionEnCours = true;
    this.api.decider(this.token, version.id, decision, this.messageDecision.trim()).subscribe({
      next: maj => {
        this.decisionEnCours = false;
        Object.assign(version, { statut: maj.statut, dateDecision: maj.dateDecision, messageDecision: maj.messageDecision });
        this.messageDecision = '';
        this.notif.success(approuver ? 'Merci ! Version approuvée.' : 'Demande envoyée à l\'équipe');
      },
      error: (m: string) => { this.decisionEnCours = false; this.notif.error(m); }
    });
  }
}
