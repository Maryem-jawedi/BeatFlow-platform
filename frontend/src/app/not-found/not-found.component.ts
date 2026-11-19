import { Component } from '@angular/core';
import { Location } from '@angular/common';

import { AuthenticationService } from '../core/services/auth.service';

/** Page 404 : affichée pour toute adresse qui ne correspond à aucune route */
@Component({
  selector: 'app-not-found',
  template: `
    <div class="bf-404 d-flex align-items-center justify-content-center min-vh-100 p-3">
      <div class="text-center">
        <a routerLink="/" class="d-inline-block mb-4">
          <img src="assets/images/beatflow/logo-light.svg" alt="BeatFlow" height="36">
        </a>

        <div class="bf-404-code">404</div>

        <!-- petite onde sonore "coupée" -->
        <div class="bf-404-wave mb-4" aria-hidden="true">
          <span></span><span></span><span></span><span></span><span></span><span></span><span></span>
        </div>

        <h3 class="text-white mb-2">Oups, cette page est introuvable</h3>
        <p class="text-white-50 mb-4 mx-auto" style="max-width: 420px">
          L'adresse que vous avez saisie n'existe pas ou a été déplacée.
          Vérifiez le lien ou revenez à une page connue.
        </p>

        <div class="d-flex flex-wrap gap-2 justify-content-center">
          <button type="button" class="btn btn-outline-light" (click)="retour()">
            <i class="ri-arrow-left-line align-bottom me-1"></i> Page précédente
          </button>
          <a *ngIf="connecte" routerLink="/accueil" class="btn btn-light">
            <i class="ri-home-4-line align-bottom me-1"></i> Retour à l'accueil
          </a>
          <a *ngIf="!connecte" routerLink="/auth/login" class="btn btn-light">
            <i class="ri-login-box-line align-bottom me-1"></i> Se connecter
          </a>
        </div>
      </div>
    </div>
  `
})
export class NotFoundComponent {

  connecte: boolean;

  constructor(private location: Location, authService: AuthenticationService) {
    this.connecte = authService.isLoggedIn;
  }

  retour(): void {
    this.location.back();
  }
}
