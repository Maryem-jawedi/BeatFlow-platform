import { Client } from './client.model';
import { StatutProjet } from './studio.models';

export interface Projet {
  id?: number;
  libelle: string;
  budget?: number;
  duree?: number;
  description?: string;
  client?: Client;       // à l'envoi, seul client.id est nécessaire
  statut?: StatutProjet;
  portailToken?: string | null;   // clé du lien de partage avec l'artiste
}