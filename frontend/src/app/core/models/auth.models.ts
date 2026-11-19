export class User {
  id?: number;
  username?: string;
  password?: string;
  firstName?: string;
  lastName?: string;
  token?: string;
  email?: string;
}
export interface AuthResponse {
  token: string;
  email: string;
  nom: string;
  prenom: string;
  roles: string[];          // ex. ["ADMIN"] ou ["COLLABORATEUR"]
}

export interface RegisterRequest {
  nom: string;
  prenom: string;
  email: string;
  tel?: string;
  password: string;
}