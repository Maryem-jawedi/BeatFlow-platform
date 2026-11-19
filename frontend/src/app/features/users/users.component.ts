import { Component, OnInit } from '@angular/core';

import { Utilisateur } from '../../core/models/utilisateur.model';
import { UtilisateurService } from '../../core/services/utilisateur.service';
import { AuthenticationService } from '../../core/services/auth.service';
import { NotificationService } from '../../core/services/notification.service';

@Component({
  selector: 'app-users',
  templateUrl: './users.component.html'
})
export class UsersComponent implements OnInit {

  breadcrumbItems = [{ label: 'Administration' }, { label: 'Utilisateurs', active: true }];

  users: Utilisateur[] = [];
  roleOptions = ['ADMIN', 'COLLABORATEUR'];
  currentEmail = '';
  loading = true;
  error = '';

  constructor(
    private utilisateurService: UtilisateurService,
    private authenticationService: AuthenticationService,
    private notif: NotificationService
  ) { }

  ngOnInit(): void {
    this.currentEmail = this.authenticationService.currentUserValue?.email ?? '';
    this.load();
  }

  isSelf(u: Utilisateur): boolean {
    return u.email === this.currentEmail;
  }

  currentRole(u: Utilisateur): string {
    return u.roles[0]?.libelle ?? '';
  }

  load(): void {
    this.loading = true;
    this.utilisateurService.getAll().subscribe({
      next: (data) => { this.users = data; this.loading = false; this.error = ''; },
      error: (message: string) => { this.error = message; this.loading = false; }
    });
  }

  async changeRole(u: Utilisateur, role: string): Promise<void> {
    if (role === this.currentRole(u)) { return; }

    const ok = await this.notif.confirm(`Passer ${u.prenom} ${u.nom} au rôle ${role} ?`, 'Oui, modifier');
    if (!ok) { this.load(); return; }      // on recharge pour remettre la liste déroulante à sa valeur

    this.utilisateurService.changeRole(u.id, role).subscribe({
      next: () => { this.notif.success('Rôle modifié'); this.load(); },
      error: (message: string) => { this.notif.error(message); this.load(); }
    });
  }

  async remove(u: Utilisateur): Promise<void> {
    const ok = await this.notif.confirmDelete(`Le compte de ${u.prenom} ${u.nom} sera supprimé.`);
    if (!ok) { return; }

    this.utilisateurService.delete(u.id).subscribe({
      next: () => { this.notif.success('Utilisateur supprimé'); this.load(); },
      error: (message: string) => this.notif.error(message)
    });
  }
}