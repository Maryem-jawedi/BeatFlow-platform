import { MenuItem } from './menu.model';

export const MENU: MenuItem[] = [
  { id: 10, label: 'Tableau de bord', isTitle: true },
  { id: 11, label: 'Accueil', icon: 'ri-home-4-line', link: '/accueil' },

  { id: 1, label: 'Gestion', isTitle: true },
  { id: 2, label: 'Clients', icon: 'ri-user-star-line', link: '/clients' },
  { id: 3, label: 'Projets', icon: 'ri-album-line', link: '/projets' },

  // Visible uniquement par l'administrateur
  { id: 4, label: 'Administration', isTitle: true, roles: ['ADMIN'] },
  { id: 5, label: 'Utilisateurs', icon: 'ri-shield-user-line', link: '/users', roles: ['ADMIN'] },
];