import { Injectable } from '@angular/core';
import Swal from 'sweetalert2';

@Injectable({ providedIn: 'root' })
export class NotificationService {

  success(message: string): void {
    Swal.fire({
      toast: true, position: 'top-end', icon: 'success', title: message,
      showConfirmButton: false, timer: 2500, timerProgressBar: true
    });
  }

  error(message: string): void {
    Swal.fire({ icon: 'error', title: 'Erreur', text: message, confirmButtonColor: '#299cdb' });
  }

  async confirm(text: string, confirmText = 'Oui', title = 'Êtes-vous sûr(e) ?'): Promise<boolean> {
    const result = await Swal.fire({
      title, text, icon: 'question', showCancelButton: true,
      confirmButtonColor: '#0ab39c', cancelButtonColor: '#f06548',
      confirmButtonText: confirmText, cancelButtonText: 'Annuler'
    });
    return result.isConfirmed;
  }

  async confirmDelete(text: string): Promise<boolean> {
    const result = await Swal.fire({
      title: 'Êtes-vous sûr(e) ?', text, icon: 'warning', showCancelButton: true,
      confirmButtonColor: '#f06548', cancelButtonColor: '#299cdb',
      confirmButtonText: 'Oui, supprimer', cancelButtonText: 'Annuler'
    });
    return result.isConfirmed;
  }
}