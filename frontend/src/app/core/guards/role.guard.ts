import { Injectable } from '@angular/core';
import { Router, CanActivate, ActivatedRouteSnapshot, RouterStateSnapshot } from '@angular/router';

import { AuthenticationService } from '../services/auth.service';

/**
 * Protège une route selon le rôle. Les rôles autorisés se déclarent dans la route :
 *   { path: 'users', component: UsersComponent, canActivate: [RoleGuard], data: { roles: ['ADMIN'] } }
 */
@Injectable({ providedIn: 'root' })
export class RoleGuard implements CanActivate {

  constructor(private router: Router, private authenticationService: AuthenticationService) { }

  canActivate(route: ActivatedRouteSnapshot, state: RouterStateSnapshot): boolean {
    if (!this.authenticationService.isLoggedIn) {
      this.router.navigate(['/auth/login'], { queryParams: { returnUrl: state.url } });
      return false;
    }

    const allowedRoles: string[] = route.data['roles'] ?? [];
    const allowed = allowedRoles.length === 0 ||
                    allowedRoles.some(role => this.authenticationService.hasRole(role));

    if (!allowed) {
        this.router.navigate(['/acces-refuse']);   
      return false;
    }
    return true;
  }
}