import {
  AfterViewInit, Component, ElementRef, EventEmitter, HostListener, Input, NgZone,
  OnChanges, OnDestroy, Output, SimpleChanges, ViewChild
} from '@angular/core';

import { formatTemps } from '../core/models/studio.models';

export interface Marqueur {
  positionSecondes: number;
  texte: string;
  resolu?: boolean;
}

/**
 * Lecteur audio avec forme d'onde, sans librairie externe :
 * le fichier est décodé par l'API Web Audio du navigateur, puis dessiné dans un <canvas>.
 * Un clic sur l'onde déplace la lecture ET émet la position (pour commenter à cet instant).
 */
@Component({
  selector: 'app-lecteur-audio',
  template: `
    <div class="bf-lecteur">
      <button type="button" class="btn btn-primary btn-icon rounded-circle flex-shrink-0"
              [disabled]="!pret" (click)="basculerLecture()" [title]="enLecture ? 'Pause' : 'Lecture'">
        <i [class]="enLecture ? 'ri-pause-fill fs-20' : 'ri-play-fill fs-20'"></i>
      </button>

      <div class="bf-onde" #onde (click)="clicOnde($event)" title="Cliquez pour vous placer ici et commenter">
        <canvas #canvas></canvas>
        <span *ngFor="let m of marqueurs" class="bf-marqueur" [class.resolu]="m.resolu"
              [style.left.%]="pourcentage(m.positionSecondes)"
              [title]="temps(m.positionSecondes) + ' — ' + m.texte"
              (click)="clicMarqueur($event, m)"></span>
        <div *ngIf="!pret && !erreur" class="bf-onde-info">
          <span class="spinner-border spinner-border-sm me-2"></span> Chargement du son...
        </div>
        <div *ngIf="erreur" class="bf-onde-info text-danger">{{ erreur }}</div>
      </div>

      <span class="bf-temps text-muted flex-shrink-0">{{ temps(position) }} / {{ temps(duree) }}</span>
    </div>
    <audio #audio preload="auto" (loadedmetadata)="metaChargees()" (ended)="fin()"></audio>
  `
})
export class LecteurAudioComponent implements OnChanges, AfterViewInit, OnDestroy {

  /** Le fichier audio (déjà téléchargé par le parent) */
  @Input() source: Blob | null = null;
  @Input() marqueurs: Marqueur[] = [];
  /** Position choisie en cliquant sur l'onde (en secondes) */
  @Output() positionChoisie = new EventEmitter<number>();

  @ViewChild('audio', { static: true }) audioRef!: ElementRef<HTMLAudioElement>;
  @ViewChild('canvas', { static: true }) canvasRef!: ElementRef<HTMLCanvasElement>;
  @ViewChild('onde', { static: true }) ondeRef!: ElementRef<HTMLDivElement>;

  pret = false;
  erreur = '';
  enLecture = false;
  position = 0;
  duree = 0;

  private pics: number[] = [];
  private urlObjet?: string;
  private animation?: number;
  private static contexte?: AudioContext;

  constructor(private zone: NgZone) { }

  temps = formatTemps;

  ngAfterViewInit(): void {
    this.dessiner();
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['source']) {
      this.charger();
    }
  }

  ngOnDestroy(): void {
    this.arreterAnimation();
    this.audioRef.nativeElement.pause();
    if (this.urlObjet) { URL.revokeObjectURL(this.urlObjet); }
  }

  @HostListener('window:resize')
  onResize(): void {
    this.dessiner();
  }

  /** Va à un instant précis et lance la lecture (clic sur un commentaire) */
  allerA(secondes: number): void {
    const audio = this.audioRef.nativeElement;
    audio.currentTime = Math.min(secondes, this.duree || secondes);
    this.position = audio.currentTime;
    this.dessiner();
    if (!this.enLecture) { this.basculerLecture(); }
  }

  basculerLecture(): void {
    const audio = this.audioRef.nativeElement;
    if (audio.paused) {
      audio.play().then(() => { this.enLecture = true; this.animer(); }).catch(() => this.erreur = 'Lecture impossible');
    } else {
      audio.pause();
      this.enLecture = false;
      this.arreterAnimation();
    }
  }

  pourcentage(secondes: number): number {
    return this.duree ? Math.min(100, (secondes / this.duree) * 100) : 0;
  }

  clicOnde(event: MouseEvent): void {
    if (!this.pret || !this.duree) { return; }
    const rect = this.ondeRef.nativeElement.getBoundingClientRect();
    const secondes = Math.max(0, Math.min(1, (event.clientX - rect.left) / rect.width)) * this.duree;
    this.audioRef.nativeElement.currentTime = secondes;
    this.position = secondes;
    this.dessiner();
    this.positionChoisie.emit(secondes);
  }

  clicMarqueur(event: MouseEvent, m: Marqueur): void {
    event.stopPropagation();
    this.allerA(m.positionSecondes);
  }

  metaChargees(): void {
    this.duree = this.audioRef.nativeElement.duration || this.duree;
    this.pret = true;
    this.dessiner();
  }

  fin(): void {
    this.enLecture = false;
    this.arreterAnimation();
    this.position = this.duree;
    this.dessiner();
  }

  // ------------------------------------------------------------------ interne

  private async charger(): Promise<void> {
    const audio = this.audioRef.nativeElement;
    audio.pause();
    this.arreterAnimation();
    this.enLecture = false;
    this.pret = false;
    this.erreur = '';
    this.position = 0;
    this.pics = [];
    if (this.urlObjet) { URL.revokeObjectURL(this.urlObjet); this.urlObjet = undefined; }
    this.dessiner();
    if (!this.source) { return; }

    this.urlObjet = URL.createObjectURL(this.source);
    audio.src = this.urlObjet;

    // Forme d'onde : on décode le son et on garde le pic de chaque tranche
    try {
      const contexte = LecteurAudioComponent.contexte ??= new AudioContext();
      const buffer = await contexte.decodeAudioData(await this.source.arrayBuffer());
      const donnees = buffer.getChannelData(0);
      const tranches = 400;
      const taille = Math.max(1, Math.floor(donnees.length / tranches));
      const pics: number[] = [];
      for (let i = 0; i < tranches; i++) {
        let max = 0;
        for (let j = i * taille; j < (i + 1) * taille && j < donnees.length; j += 8) {
          max = Math.max(max, Math.abs(donnees[j]));
        }
        pics.push(max);
      }
      const plusFort = Math.max(...pics, 0.01);
      this.pics = pics.map(p => p / plusFort);
      this.duree = buffer.duration;
    } catch {
      // Format que le navigateur ne sait pas décoder pour l'onde : la lecture peut quand même marcher
      this.pics = [];
    }
    this.dessiner();
  }

  private animer(): void {
    this.zone.runOutsideAngular(() => {
      const boucle = () => {
        this.position = this.audioRef.nativeElement.currentTime;
        this.dessiner();
        this.animation = requestAnimationFrame(boucle);
      };
      this.animation = requestAnimationFrame(boucle);
    });
    // Rafraîchit l'affichage du temps 4 fois par seconde (sans relancer Angular à chaque image)
    const minuteur = setInterval(() => {
      if (!this.enLecture) { clearInterval(minuteur); return; }
      this.zone.run(() => this.position = this.audioRef.nativeElement.currentTime);
    }, 250);
  }

  private arreterAnimation(): void {
    if (this.animation) { cancelAnimationFrame(this.animation); this.animation = undefined; }
  }

  private dessiner(): void {
    const canvas = this.canvasRef?.nativeElement;
    const conteneur = this.ondeRef?.nativeElement;
    if (!canvas || !conteneur) { return; }
    const ratio = window.devicePixelRatio || 1;
    const largeur = conteneur.clientWidth;
    const hauteur = conteneur.clientHeight;
    if (canvas.width !== largeur * ratio || canvas.height !== hauteur * ratio) {
      canvas.width = largeur * ratio;
      canvas.height = hauteur * ratio;
    }
    const ctx = canvas.getContext('2d');
    if (!ctx) { return; }
    ctx.setTransform(ratio, 0, 0, ratio, 0, 0);
    ctx.clearRect(0, 0, largeur, hauteur);

    const barre = 3, espace = 2;
    const nb = Math.max(1, Math.floor(largeur / (barre + espace)));
    const avancement = this.duree ? this.position / this.duree : 0;
    for (let i = 0; i < nb; i++) {
      const pic = this.pics.length ? this.pics[Math.floor((i / nb) * this.pics.length)] : 0.15;
      const h = Math.max(2, pic * (hauteur - 8));
      ctx.fillStyle = i / nb < avancement ? '#6c3bd1' : 'rgba(135, 138, 153, 0.35)';
      ctx.fillRect(i * (barre + espace), (hauteur - h) / 2, barre, h);
    }
  }
}
