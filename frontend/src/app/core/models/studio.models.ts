// Studio (équipe) et portail client (artiste)

export type StatutProjet = 'PREPARATION' | 'ENREGISTREMENT' | 'MIXAGE' | 'MASTERING' | 'LIVRE';
export type StatutVersion = 'EN_ATTENTE' | 'APPROUVEE' | 'MODIFS_DEMANDEES';

export interface Commentaire {
  id: number;
  positionSecondes: number;
  texte: string;
  auteur: string;
  auteurType: 'CLIENT' | 'EQUIPE';
  dateCreation: string;
  resolu: boolean;
}

export interface VersionAudio {
  id: number;
  titre: string;
  nomOriginal?: string;
  taille: number;
  dateAjout: string;
  statut: StatutVersion;
  dateDecision?: string;
  messageDecision?: string;
  commentaires: Commentaire[];
}

/** Ce que l'artiste voit sur son portail (pas de budget) */
export interface Portail {
  projet: string;
  description?: string;
  client: string;
  duree?: number;
  statut: StatutProjet;
  versions: VersionAudio[];
}

/** Étapes d'un projet, dans l'ordre */
export const ETAPES: { statut: StatutProjet; libelle: string; icone: string }[] = [
  { statut: 'PREPARATION',    libelle: 'Préparation',    icone: 'ri-draft-line' },
  { statut: 'ENREGISTREMENT', libelle: 'Enregistrement', icone: 'ri-mic-line' },
  { statut: 'MIXAGE',         libelle: 'Mixage',         icone: 'ri-equalizer-line' },
  { statut: 'MASTERING',      libelle: 'Mastering',      icone: 'ri-disc-line' },
  { statut: 'LIVRE',          libelle: 'Livré',          icone: 'ri-checkbox-circle-line' },
];

export const STATUTS_VERSION: Record<StatutVersion, { libelle: string; classe: string }> = {
  EN_ATTENTE:       { libelle: 'En attente de validation', classe: 'bg-soft-warning text-warning' },
  APPROUVEE:        { libelle: 'Approuvée',                classe: 'bg-soft-success text-success' },
  MODIFS_DEMANDEES: { libelle: 'Modifications demandées',  classe: 'bg-soft-danger text-danger' },
};

export function libelleEtape(statut?: StatutProjet | null): string {
  return ETAPES.find(e => e.statut === (statut ?? 'PREPARATION'))?.libelle ?? 'Préparation';
}

/** 84.3 -> "01:24" */
export function formatTemps(secondes: number | null | undefined): string {
  if (secondes == null || !isFinite(secondes)) { return '00:00'; }
  const s = Math.max(0, Math.floor(secondes));
  return `${String(Math.floor(s / 60)).padStart(2, '0')}:${String(s % 60).padStart(2, '0')}`;
}
