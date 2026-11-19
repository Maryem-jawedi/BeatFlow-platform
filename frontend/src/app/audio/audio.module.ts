import { NgModule } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';

import { LecteurAudioComponent } from './lecteur-audio.component';
import { VersionPanelComponent } from './version-panel.component';

/** Lecteur avec forme d'onde + commentaires horodatés, partagé par le studio et le portail client */
@NgModule({
  declarations: [LecteurAudioComponent, VersionPanelComponent],
  imports: [CommonModule, FormsModule],
  exports: [LecteurAudioComponent, VersionPanelComponent]
})
export class AudioModule { }
