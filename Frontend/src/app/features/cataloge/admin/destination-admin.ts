import { Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Confirm } from '../../../shared/ui/confirm';
import { Icon } from '../../../shared/ui/icon';
import { Modal } from '../../../shared/ui/modal';
import { Scene } from '../../../shared/ui/scene';
import { ToastService } from '../../../shared/ui/toast';
import { Destination } from '../cataloge.models';
import { DestinationService } from '../destination.service';

@Component({
  selector: 'app-destination-admin',
  imports: [ReactiveFormsModule, Icon, Modal, Confirm, Scene],
  templateUrl: './destination-admin.html',
  styles: `
    .thumb {
      position: relative;
      width: 5rem;
      height: 3.25rem;
      overflow: hidden;
      border-radius: var(--r-poster);
    }
  `,
})
export class DestinationAdmin {
  private readonly service = inject(DestinationService);
  private readonly toast = inject(ToastService);

  protected readonly destinations = signal<Destination[]>([]);
  protected readonly formOpen = signal(false);
  protected readonly editing = signal<Destination | null>(null);
  protected readonly toDelete = signal<Destination | null>(null);

  protected readonly form = inject(NonNullableFormBuilder).group({
    city: ['', Validators.required],
    country: ['', Validators.required],
  });

  constructor() {
    this.load();
  }

  private load(): void {
    this.service.list().subscribe((list) => this.destinations.set(list));
  }

  protected openForm(destination: Destination | null): void {
    this.editing.set(destination);
    this.form.reset(destination ?? {});
    this.formOpen.set(true);
  }

  protected save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const destination = this.editing();
    const request = this.form.getRawValue();
    (destination
      ? this.service.update(destination.id, request)
      : this.service.create(request)
    ).subscribe({
      next: () => {
        this.toast.success(destination ? 'Destination saved' : 'Destination added');
        this.formOpen.set(false);
        this.load();
      },
      error: (e) => this.toast.error(e),
    });
  }

  protected remove(): void {
    this.service.delete(this.toDelete()!.id).subscribe({
      next: () => {
        this.toast.success('Destination deleted');
        this.load();
      },
      error: (e) => this.toast.error(e),
    });
    this.toDelete.set(null);
  }
}
