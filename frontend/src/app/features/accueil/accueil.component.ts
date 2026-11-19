import { Component, OnInit } from '@angular/core';
import { forkJoin } from 'rxjs';

import { Client } from '../../core/models/client.model';
import { Projet } from '../../core/models/projet.model';
import { ClientService } from '../../core/services/client.service';
import { ProjetService } from '../../core/services/projet.service';
import { AuthenticationService } from '../../core/services/auth.service';
import { StudioService } from '../../core/services/studio.service';

interface TopClient {
  client: Client;
  nbProjets: number;
  budget: number;
  part: number;          // % du budget total, pour la barre de progression
}

@Component({
  selector: 'app-accueil',
  templateUrl: './accueil.component.html'
})
export class AccueilComponent implements OnInit {

  breadcrumbItems = [{ label: 'BeatFlow' }, { label: 'Accueil', active: true }];

  loading = true;
  error = '';

  prenom = '';
  isAdmin = false;
  aujourdhui = '';

  // Compteurs
  nbClients = 0;
  nbProjets = 0;
  budgetTotal = 0;
  budgetMoyen = 0;

  retoursATraiter = 0;
  derniersProjets: Projet[] = [];
  topClients: TopClient[] = [];

  private readonly nombre = new Intl.NumberFormat('fr-FR', { maximumFractionDigits: 0 });

  constructor(
    private clientService: ClientService,
    private projetService: ProjetService,
    private authService: AuthenticationService,
    private studio: StudioService
  ) { }

  ngOnInit(): void {
    this.prenom = this.authService.currentUserValue?.prenom ?? '';
    this.isAdmin = this.authService.isAdmin;
    const date = new Date().toLocaleDateString('fr-FR', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' });
    this.aujourdhui = date.charAt(0).toUpperCase() + date.slice(1);
    this.load();
  }

  load(): void {
    this.loading = true;
    forkJoin({
      clients: this.clientService.getAll(),
      projets: this.projetService.getAll(),
      retours: this.studio.retoursNonTraites()
    }).subscribe({
      next: ({ clients, projets, retours }) => {
        this.calculer(clients, projets);
        this.retoursATraiter = retours.nonTraites;
        this.loading = false;
        this.error = '';
      },
      error: (message: string) => { this.error = message; this.loading = false; }
    });
  }

  /** Montant en dinars, ex. 12 500 DT */
  dt(montant: number | undefined | null): string {
    return montant == null ? '—' : `${this.nombre.format(montant)} DT`;
  }

  private calculer(clients: Client[], projets: Projet[]): void {
    this.nbClients = clients.length;
    this.nbProjets = projets.length;
    this.budgetTotal = projets.reduce((total, p) => total + (p.budget ?? 0), 0);
    this.budgetMoyen = projets.length ? this.budgetTotal / projets.length : 0;

    // Les 5 projets les plus récents (identifiant le plus élevé = créé en dernier)
    this.derniersProjets = [...projets].sort((a, b) => (b.id ?? 0) - (a.id ?? 0)).slice(0, 5);

    // Les 5 clients qui représentent le plus gros budget
    const parClient = new Map<number, TopClient>();
    for (const c of clients) {
      parClient.set(c.id!, { client: c, nbProjets: 0, budget: 0, part: 0 });
    }
    for (const p of projets) {
      const ligne = p.client?.id != null ? parClient.get(p.client.id) : undefined;
      if (ligne) {
        ligne.nbProjets++;
        ligne.budget += p.budget ?? 0;
      }
    }
    this.topClients = [...parClient.values()]
      .filter(l => l.nbProjets > 0)
      .sort((a, b) => b.budget - a.budget)
      .slice(0, 5)
      .map(l => ({ ...l, part: this.budgetTotal ? Math.round((l.budget / this.budgetTotal) * 100) : 0 }));
  }
}
