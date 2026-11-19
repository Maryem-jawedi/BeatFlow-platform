import { NgModule } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterModule } from '@angular/router';

import { AudioModule } from '../audio/audio.module';
import { PortailComponent } from './portail.component';

/** Portail de l'artiste : /portail/<clé du lien> (public, sans le menu de l'équipe) */
@NgModule({
  declarations: [PortailComponent],
  imports: [
    CommonModule,
    FormsModule,
    AudioModule,
    RouterModule.forChild([{ path: ':token', component: PortailComponent }])
  ]
})
export class PortailModule { }
