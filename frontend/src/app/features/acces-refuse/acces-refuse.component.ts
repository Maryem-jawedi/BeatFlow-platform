import { Component } from '@angular/core';

@Component({
  selector: 'app-acces-refuse',
  template: `
    <div class="text-center py-5">
      <h1 class="display-3 text-danger">403</h1>
      <h4 class="mb-3">Accès refusé</h4>
      <p class="text-muted mb-4">Vous n'avez pas les droits nécessaires pour consulter cette page.</p>
      <a routerLink="/projets" class="btn btn-success">Retour aux projets</a>
    </div>
  `
})
export class AccesRefuseComponent { }