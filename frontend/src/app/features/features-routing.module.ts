import { NgModule } from '@angular/core';
import { RouterModule, Routes } from '@angular/router';

import { RoleGuard } from '../core/guards/role.guard';
import { AccueilComponent } from './accueil/accueil.component';
import { ClientsComponent } from './clients/clients.component';
import { ProjetsComponent } from './projets/projets.component';
import { StudioComponent } from './studio/studio.component';
import { UsersComponent } from './users/users.component';
import { AccesRefuseComponent } from './acces-refuse/acces-refuse.component';

const routes: Routes = [
  { path: 'accueil', component: AccueilComponent },
  { path: 'clients', component: ClientsComponent },
  { path: 'projets', component: ProjetsComponent },
  { path: 'projets/:id', component: StudioComponent },
  // Réservé à l'ADMIN : un collaborateur qui tape /users dans l'URL est renvoyé vers "Accès refusé"
  { path: 'users', component: UsersComponent, canActivate: [RoleGuard], data: { roles: ['ADMIN'] } },
  { path: 'acces-refuse', component: AccesRefuseComponent },
];

@NgModule({
  imports: [RouterModule.forChild(routes)],
  exports: [RouterModule]
})
export class FeaturesRoutingModule { }