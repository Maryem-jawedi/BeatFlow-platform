import { Injectable } from '@angular/core';
import { HttpRequest, HttpHandler, HttpEvent, HttpInterceptor, HttpErrorResponse } from '@angular/common/http';
import { Router } from '@angular/router';
import { Observable, throwError } from 'rxjs';
import { catchError } from 'rxjs/operators';

import { AuthenticationService } from '../services/auth.service';
import { environment } from '../../../environments/environment';

@Injectable()
export class ErrorInterceptor implements HttpInterceptor {

  constructor(private authenticationService: AuthenticationService, private router: Router) { }

  intercept(request: HttpRequest<any>, next: HttpHandler): Observable<HttpEvent<any>> {
    return next.handle(request).pipe(
      catchError((err: HttpErrorResponse) => {

        const isAuthCall = request.url.startsWith(`${environment.apiUrl}/auth`);

        // Token expiré ou invalide sur une page protégée : on déconnecte et on renvoie vers le login
        if (err.status === 401 && !isAuthCall) {
          this.authenticationService.logout();
          this.router.navigate(['/auth/login'], { queryParams: { returnUrl: this.router.url } });
        }

        return throwError(() => this.extractMessage(err));
      })
    );
  }

  /** Transforme n'importe quelle erreur HTTP en un message lisible */
  private extractMessage(err: HttpErrorResponse): string {
    if (err.status === 0) {
      return 'Impossible de joindre le serveur. Vérifiez que le backend est démarré.';
    }
    if (err.status === 403) {
      return 'Accès refusé : vous n\'avez pas les droits nécessaires.';
    }
    const body = err.error;
    if (body && typeof body === 'object') {
      if (body.message) { return body.message; }
      // Erreurs de validation : { "email": "...", "nom": "..." }
      const messages = Object.values(body).filter(v => typeof v === 'string');
      if (messages.length) { return messages.join(' · '); }
    }
    return err.statusText || 'Une erreur est survenue.';
  }
}