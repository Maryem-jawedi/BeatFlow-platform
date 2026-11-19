import { Component, OnInit, EventEmitter, Output, Inject } from '@angular/core';
import { DOCUMENT } from '@angular/common';
import { Router } from '@angular/router';

import { EventService } from '../../core/services/event.service';
import { AuthenticationService } from '../../core/services/auth.service';

@Component({
  selector: 'app-topbar',
  templateUrl: './topbar.component.html',
  styleUrls: ['./topbar.component.scss']
})
export class TopbarComponent implements OnInit {

  element: any;
  mode: string | undefined;
  @Output() mobileMenuButtonClicked = new EventEmitter();

  userData: any = {};
  isAdmin = false;
  initiales = '';

  constructor(@Inject(DOCUMENT) private document: any,
              private eventService: EventService,
              private authService: AuthenticationService,
              private router: Router) { }

  ngOnInit(): void {
    this.userData = this.authService.currentUserValue ?? {};
    this.isAdmin = this.authService.isAdmin;
    this.initiales = ((this.userData.prenom?.[0] ?? '') + (this.userData.nom?.[0] ?? '')).toUpperCase() || '?';
    this.element = document.documentElement;
  }

  /** Affiche / masque le menu latéral (écrans mobiles) */
  toggleMobileMenu(event: any) {
    document.querySelector('.hamburger-icon')?.classList.toggle('open');
    event.preventDefault();
    this.mobileMenuButtonClicked.emit();
  }

  /** Passe en plein écran / quitte le plein écran */
  fullscreen() {
    document.body.classList.toggle('fullscreen-enable');
    if (!document.fullscreenElement) {
      this.element.requestFullscreen?.();
    } else {
      this.document.exitFullscreen?.();
    }
  }

  /** Mode clair / sombre (le menu latéral reste violet dans les deux cas) */
  changeMode(mode: string) {
    this.mode = mode;
    this.eventService.broadcast('changeMode', mode);
    document.body.setAttribute('data-layout-mode', mode === 'dark' ? 'dark' : 'light');
    document.body.setAttribute('data-sidebar', 'dark');
  }

  logout() {
    this.authService.logout();
    this.router.navigate(['/auth/login']);
  }

  windowScroll() {
    const backToTop = document.getElementById('back-to-top');
    const scrolled = document.body.scrollTop > 100 || document.documentElement.scrollTop > 100;
    if (backToTop) { backToTop.style.display = scrolled ? 'block' : 'none'; }
    document.getElementById('page-topbar')?.classList.toggle('topbar-shadow', scrolled);
  }
}
