import { Client } from './client.model';

export interface Projet {
  id?: number;
  libelle: string;
  budget?: number;
  duree?: number;
  description?: string;
  client?: Client;       // à l'envoi, seul client.id est nécessaire
}