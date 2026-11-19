import { Component, OnInit, ViewChild } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { forkJoin } from 'rxjs';

import { Projet } from '../../core/models/projet.model';
import { Commentaire, ETAPES, STATUTS_VERSION, StatutProjet, VersionAudio } from '../../core/models/studio.models';
import { ProjetService } from '../../core/services/projet.service';
import { StudioService } from '../../core/services/studio.service';
import { AuthenticationService } from '../../core/services/auth.service';
import { NotificationService } from '../../core/services/notification.service';
import { VersionPanelComponent } from '../../audio/version-panel.component';

/** Studio d'un projet (équipe) : avancement, lien de partage, versions audio et retours de l'artiste */
@Component({
  selector: 'app-studio',
  templateUrl: './studio.component.html'
})
export class StudioComponent implements OnInit {

  breadcrumbItems = [{ label: 'Projets' }, { label: 'Studio', active: true }];

  readonly etapes = ETAPES;
  readonly statutsVersion = STATUTS_VERSION;

  projetId!: number;
  projet?: Projet;
  versions: VersionAudio[] = [];
  selection?: VersionAudio;
  source: Blob | null = null;

  isAdmin = false;
  loading = true;
  error = '';

  // Dépôt d'une nouvelle version
  titre = '';
  fichier: File | null = null;
  envoi = false;
  commentaireEnCours = false;

  @ViewChild(VersionPanelComponent) panel?: VersionPanelComponent;

  constructor(
    private route: ActivatedRoute,
    private projetService: ProjetService,
    private studio: StudioService,
    private auth: AuthenticationService,
    private notif: NotificationService
  ) { }

  ngOnInit(): void {
    this.isAdmin = this.auth.isAdmin;
    this.projetId = Number(this.route.snapshot.paramMap.get('id'));
    this.load();
  }

  load(): void {
    this.loading = true;
    forkJoin({ projet: this.projetService.getById(this.projetId), versions: this.studio.versions(this.projetId) }).subscribe({
      next: ({ projet, versions }) => {
        this.projet = projet;
        this.breadcrumbItems = [{ label: 'Projets' }, { label: projet.libelle, active: true }];
        this.versions = versions;
        this.loading = false;
        this.error = '';
        this.selectionner(versions.find(v => v.id === this.selection?.id) ?? versions[0]);
      },
      error: (message: string) => { this.error = message; this.loading = false; }
    });
  }

  // ------------------------------------------------------------------ avancement

  get indexEtape(): number {
    return Math.max(0, this.etapes.findIndex(e => e.statut === (this.projet?.statut ?? 'PREPARATION')));
  }

  changerEtape(statut: StatutProjet): void {
    if (!this.isAdmin || !this.projet || statut === this.projet.statut) { return; }
    this.studio.changerStatut(this.projetId, statut).subscribe({
      next: p => { this.projet = { ...this.projet!, statut: p.statut }; this.notif.success('Avancement mis à jour'); },
      error: (m: string) => this.notif.error(m)
    });
  }

  // ------------------------------------------------------------------ lien de partage

  get lienPortail(): string | null {
    return this.projet?.portailToken ? `${window.location.origin}/portail/${this.projet.portailToken}` : null;
  }

  async creerLien(): Promise<void> {
    if (this.projet?.portailToken &&
        !(await this.notif.confirm('L\'ancien lien ne fonctionnera plus. L\'artiste devra utiliser le nouveau.', 'Oui, régénérer'))) {
      return;
    }
    this.studio.creerLien(this.projetId).subscribe({
      next: r => { this.projet = { ...this.projet!, portailToken: r.token }; this.notif.success('Lien de partage prêt'); },
      error: (m: string) => this.notif.error(m)
    });
  }

  async desactiverLien(): Promise<void> {
    if (!(await this.notif.confirm('L\'artiste n\'aura plus accès au portail de ce projet.', 'Oui, désactiver'))) { return; }
    this.studio.supprimerLien(this.projetId).subscribe({
      next: () => { this.projet = { ...this.projet!, portailToken: null }; this.notif.success('Lien désactivé'); },
      error: (m: string) => this.notif.error(m)
    });
  }

  copierLien(): void {
    if (!this.lienPortail) { return; }
    navigator.clipboard?.writeText(this.lienPortail).then(
      () => this.notif.success('Lien copié'),
      () => this.notif.error('Copie impossible : sélectionnez le lien et copiez-le à la main.'));
  }

  // ------------------------------------------------------------------ versions

  fichierChoisi(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.fichier = input.files?.[0] ?? null;
    if (this.fichier && !this.titre.trim()) {
      this.titre = this.fichier.name.replace(/\.[^.]+$/, '');   // titre proposé = nom du fichier
    }
  }

  deposer(input: HTMLInputElement): void {
    if (!this.fichier || !this.titre.trim()) { return; }
    this.envoi = true;
    this.studio.ajouterVersion(this.projetId, this.titre.trim(), this.fichier).subscribe({
      next: v => {
        this.envoi = false;
        this.titre = '';
        this.fichier = null;
        input.value = '';
        this.versions = [v, ...this.versions];
        this.selectionner(v);
        this.notif.success('Version déposée');
      },
      error: (m: string) => { this.envoi = false; this.notif.error(m); }
    });
  }

  selectionner(v?: VersionAudio): void {
    if (!v) { this.selection = undefined; this.source = null; return; }
    const memeVersion = this.selection?.id === v.id && this.source;
    this.selection = v;
    if (memeVersion) { return; }
    this.source = null;
    this.studio.audio(this.projetId, v.id).subscribe({
      next: blob => { if (this.selection?.id === v.id) { this.source = blob; } },
      error: (m: string) => this.notif.error(m)
    });
  }

  async supprimer(v: VersionAudio): Promise<void> {
    if (!(await this.notif.confirmDelete(`La version « ${v.titre} » et ses commentaires seront supprimés.`))) { return; }
    this.studio.supprimerVersion(this.projetId, v.id).subscribe({
      next: () => {
        this.versions = this.versions.filter(x => x.id !== v.id);
        if (this.selection?.id === v.id) { this.selectionner(this.versions[0]); }
        this.notif.success('Version supprimée');
      },
      error: (m: string) => this.notif.error(m)
    });
  }

  aTraiter(v: VersionAudio): number {
    return v.commentaires.filter(c => !c.resolu && c.auteurType === 'CLIENT').length;
  }

  // ------------------------------------------------------------------ commentaires

  commenter(e: { positionSecondes: number; texte: string }): void {
    if (!this.selection) { return; }
    const version = this.selection;
    this.commentaireEnCours = true;
    this.studio.commenter(this.projetId, version.id, e.positionSecondes, e.texte).subscribe({
      next: c => {
        this.commentaireEnCours = false;
        version.commentaires = [...version.commentaires, c].sort((a, b) => a.positionSecondes - b.positionSecondes);
        this.panel?.commentaireEnregistre();
      },
      error: (m: string) => { this.commentaireEnCours = false; this.notif.error(m); }
    });
  }

  basculer(c: Commentaire): void {
    if (!this.selection) { return; }
    const version = this.selection;
    this.studio.basculerResolu(this.projetId, version.id, c.id).subscribe({
      next: maj => version.commentaires = version.commentaires.map(x => x.id === maj.id ? maj : x),
      error: (m: string) => this.notif.error(m)
    });
  }
}
