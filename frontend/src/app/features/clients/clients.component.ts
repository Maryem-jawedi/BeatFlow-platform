import { Component, OnInit, TemplateRef, ViewChild } from '@angular/core';
import { UntypedFormBuilder, UntypedFormGroup, Validators } from '@angular/forms';
import { NgbModal, NgbModalRef } from '@ng-bootstrap/ng-bootstrap';

import { Client } from '../../core/models/client.model';
import { ClientService } from '../../core/services/client.service';
import { AuthenticationService } from '../../core/services/auth.service';
import { NotificationService } from '../../core/services/notification.service';

@Component({
  selector: 'app-clients',
  templateUrl: './clients.component.html'
})
export class ClientsComponent implements OnInit {

  breadcrumbItems = [{ label: 'Gestion' }, { label: 'Clients', active: true }];

  clients: Client[] = [];
  term = '';
  loading = true;
  error = '';
  isAdmin = false;

  clientForm!: UntypedFormGroup;
  editingId: number | null = null;
  submitted = false;
  saving = false;

  @ViewChild('clientModal') clientModal!: TemplateRef<any>;
  private modalRef?: NgbModalRef;

  constructor(
    private clientService: ClientService,
    private authenticationService: AuthenticationService,
    private modalService: NgbModal,
    private formBuilder: UntypedFormBuilder,
    private notif: NotificationService
  ) { }

  ngOnInit(): void {
    this.isAdmin = this.authenticationService.isAdmin;
    this.clientForm = this.formBuilder.group({
      nom: ['', [Validators.required]],
      tel: [''],
      email: ['', [Validators.email]],
      adresse: ['']
    });
    this.load();
  }

  get f() { return this.clientForm.controls; }

  /** Liste filtrée par la zone de recherche */
  get filtered(): Client[] {
    const t = this.term.trim().toLowerCase();
    if (!t) { return this.clients; }
    return this.clients.filter(c =>
      [c.nom, c.tel, c.email, c.adresse].some(v => (v ?? '').toLowerCase().includes(t)));
  }

  load(): void {
    this.loading = true;
    this.clientService.getAll().subscribe({
      next: (data) => { this.clients = data; this.loading = false; this.error = ''; },
      error: (message: string) => { this.error = message; this.loading = false; }
    });
  }

  openCreate(): void {
    this.editingId = null;
    this.submitted = false;
    this.clientForm.reset({ nom: '', tel: '', email: '', adresse: '' });
    this.modalRef = this.modalService.open(this.clientModal, { centered: true });
  }

  openEdit(client: Client): void {
    this.editingId = client.id!;
    this.submitted = false;
    this.clientForm.reset({
      nom: client.nom, tel: client.tel ?? '', email: client.email ?? '', adresse: client.adresse ?? ''
    });
    this.modalRef = this.modalService.open(this.clientModal, { centered: true });
  }

  save(): void {
    this.submitted = true;
    if (this.clientForm.invalid) { return; }

    this.saving = true;
    const data: Client = this.clientForm.value;
    const creating = this.editingId === null;
    const request$ = creating
      ? this.clientService.create(data)
      : this.clientService.update(this.editingId!, data);

    request$.subscribe({
      next: () => {
        this.saving = false;
        this.modalRef?.close();
        this.notif.success(creating ? 'Client ajouté' : 'Client modifié');
        this.load();
      },
      error: (message: string) => { this.saving = false; this.notif.error(message); }
    });
  }

  async remove(client: Client): Promise<void> {
    const ok = await this.notif.confirmDelete(`Le client « ${client.nom} » et tous ses projets seront supprimés.`);
    if (!ok) { return; }

    this.clientService.delete(client.id!).subscribe({
      next: () => { this.notif.success('Client supprimé'); this.load(); },
      error: (message: string) => this.notif.error(message)
    });
  }
}