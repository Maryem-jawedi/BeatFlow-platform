import { NgModule } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule, ReactiveFormsModule } from '@angular/forms';
import { NgbModalModule } from '@ng-bootstrap/ng-bootstrap';

import { SharedModule } from '../shared/shared.module';
import { FeaturesRoutingModule } from './features-routing.module';
import { AccueilComponent } from './accueil/accueil.component';
import { ClientsComponent } from './clients/clients.component';
import { ProjetsComponent } from './projets/projets.component';
import { StudioComponent } from './studio/studio.component';
import { AudioModule } from '../audio/audio.module';
import { UsersComponent } from './users/users.component';
import { AccesRefuseComponent } from './acces-refuse/acces-refuse.component';

@NgModule({
  declarations: [AccueilComponent, ClientsComponent, ProjetsComponent, StudioComponent, UsersComponent, AccesRefuseComponent],
  imports: [CommonModule, FormsModule, ReactiveFormsModule, NgbModalModule, SharedModule, AudioModule, FeaturesRoutingModule]
})
export class FeaturesModule { }