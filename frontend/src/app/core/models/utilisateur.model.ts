export interface Role {
  id: number;
  libelle: string;       // "ADMIN" ou "COLLABORATEUR"
}

export interface Utilisateur {
  id: number;
  email: string;
  tel?: string;
  nom: string;
  prenom: string;
  roles: Role[];
}