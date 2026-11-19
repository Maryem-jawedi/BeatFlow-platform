import { Component, OnInit, TemplateRef, ViewChild } from '@angular/core';
import { UntypedFormBuilder, UntypedFormGroup, Validators } from '@angular/forms';
import { NgbModal, NgbModalRef } from '@ng-bootstrap/ng-bootstrap';
import { forkJoin } from 'rxjs';

import { Client } from '../../core/models/client.model';
import { Projet } from '../../core/models/projet.model';
import { libelleEtape } from '../../core/models/studio.models';
import { ClientService } from '../../core/services/client.service';
import { ProjetService } from '../../core/services/projet.service';
import { AuthenticationService } from '../../core/services/auth.service';
import { NotificationService } from '../../core/services/notification.service';

@Component({
  selector: 'app-projets',
  templateUrl: './projets.component.html'
})
export class ProjetsComponent implements OnInit {

  breadcrumbItems = [{ label: 'Gestion' }, { label: 'Projets', active: true }];

  etape = libelleEtape;

  projets: Projet[] = [];
  clients: Client[] = [];
  term = '';
  loading = true;
  error = '';
  isAdmin = false;

  projetForm!: UntypedFormGroup;
  editingId: number | null = null;
  submitted = false;
  saving = false;

  @ViewChild('projetModal') projetModal!: TemplateRef<any>;
  private modalRef?: NgbModalRef;

  constructor(
    private projetService: ProjetService,
    private clientService: ClientService,
    private authenticationService: AuthenticationService,
    private modalService: NgbModal,
    private formBuilder: UntypedFormBuilder,
    private notif: NotificationService
  ) { }

  ngOnInit(): void {
    this.isAdmin = this.authenticationService.isAdmin;
    this.projetForm = this.formBuilder.group({
      libelle: ['', [Validators.required]],
      clientId: [null, [Validators.required]],
      budget: [null, [Validators.min(1)]],
      duree: [null, [Validators.min(1)]],
      description: ['', [Validators.maxLength(1000)]]
    });
    this.load();
  }

  get f() { return this.projetForm.controls; }

  get filtered(): Projet[] {
    const t = this.term.trim().toLowerCase();
    if (!t) { return this.projets; }
    return this.projets.filter(p =>
      [p.libelle, p.client?.nom, p.description].some(v => (v ?? '').toLowerCase().includes(t)));
  }

  load(): void {
    this.loading = true;
    // On charge les projets ET les clients (pour la liste déroulante du formulaire)
    forkJoin({ projets: this.projetService.getAll(), clients: this.clientService.getAll() }).subscribe({
      next: ({ projets, clients }) => {
        this.projets = projets;
        this.clients = clients;
        this.loading = false;
        this.error = '';
      },
      error: (message: string) => { this.error = message; this.loading = false; }
    });
  }

  openCreate(): void {
    if (this.clients.length === 0) {
      this.notif.error('Ajoutez d\'abord un client : un projet doit être rattaché à un client.');
      return;
    }
    this.editingId = null;
    this.submitted = false;
    this.projetForm.reset({ libelle: '', clientId: null, budget: null, duree: null, description: '' });
    this.modalRef = this.modalService.open(this.projetModal, { centered: true, size: 'lg' });
  }

  openEdit(projet: Projet): void {
    this.editingId = projet.id!;
    this.submitted = false;
    this.projetForm.reset({
      libelle: projet.libelle,
      clientId: projet.client?.id ?? null,
      budget: projet.budget ?? null,
      duree: projet.duree ?? null,
      description: projet.description ?? ''
    });
    this.modalRef = this.modalService.open(this.projetModal, { centered: true, size: 'lg' });
  }

  save(): void {
    this.submitted = true;
    if (this.projetForm.invalid) { return; }

    const v = this.projetForm.value;
    const data: Projet = {
      libelle: v.libelle,
      budget: v.budget,
      duree: v.duree,
      description: v.description,
      client: { id: v.clientId } as Client       // l'API n'a besoin que de l'identifiant du client
    };

    this.saving = true;
    const creating = this.editingId === null;
    const request$ = creating
      ? this.projetService.create(data)
      : this.projetService.update(this.editingId!, data);

    request$.subscribe({
      next: () => {
        this.saving = false;
        this.modalRef?.close();
        this.notif.success(creating ? 'Projet ajouté' : 'Projet modifié');
        this.load();
      },
      error: (message: string) => { this.saving = false; this.notif.error(message); }
    });
  }

  async remove(projet: Projet): Promise<void> {
    const ok = await this.notif.confirmDelete(`Le projet « ${projet.libelle} » sera supprimé.`);
    if (!ok) { return; }

    this.projetService.delete(projet.id!).subscribe({
      next: () => { this.notif.success('Projet supprimé'); this.load(); },
      error: (message: string) => this.notif.error(message)
    });
  }
}