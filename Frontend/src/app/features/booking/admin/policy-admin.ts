import { Component, computed, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { Confirm } from '../../../shared/ui/confirm';
import { Icon } from '../../../shared/ui/icon';
import { Modal } from '../../../shared/ui/modal';
import { ToastService } from '../../../shared/ui/toast';
import { Booking, CancellationPolicy } from '../booking.models';
import { BookingService, POLICY_IN_USE } from '../booking.service';
import { policyLabel } from '../refund';

const WHOLE_NUMBER = Validators.pattern(/^\d+$/);

@Component({
  selector: 'app-policy-admin',
  imports: [ReactiveFormsModule, Icon, Modal, Confirm],
  templateUrl: './policy-admin.html',
})
export class PolicyAdmin {
  private readonly service = inject(BookingService);
  private readonly toast = inject(ToastService);

  private readonly policies = signal<CancellationPolicy[]>([]);
  private readonly bookings = signal<Booking[]>([]);
  protected readonly rows = computed(() =>
    this.policies().map((policy) => ({
      policy,
      label: policyLabel(policy),
      used: this.bookings().filter((b) => b.cancellationPolicyId === policy.id).length,
    })),
  );

  protected readonly formOpen = signal(false);
  /** The policy being edited, or null for a new one. */
  protected readonly editing = signal<CancellationPolicy | null>(null);
  protected readonly toDelete = signal<CancellationPolicy | null>(null);
  protected readonly deleteText = computed(() => {
    const policy = this.toDelete();
    return policy
      ? `Clients can no longer choose “${policyLabel(policy)}”. You cannot undo this.`
      : '';
  });

  protected readonly form = inject(NonNullableFormBuilder).group({
    deadlineHours: [24, [Validators.required, Validators.min(0), WHOLE_NUMBER]],
    refundPercent: [
      50,
      [Validators.required, Validators.min(0), Validators.max(100), WHOLE_NUMBER],
    ],
  });

  constructor() {
    this.load();
  }

  private load(): void {
    forkJoin({
      policies: this.service.policies(),
      bookings: this.service.list(),
    }).subscribe(({ policies, bookings }) => {
      this.bookings.set(bookings);
      this.policies.set(policies);
    });
  }

  protected add(): void {
    this.editing.set(null);
    this.form.reset();
    this.formOpen.set(true);
  }

  protected edit(policy: CancellationPolicy, used: number): void {
    if (used) {
      this.toast.error(POLICY_IN_USE);
      return;
    }
    this.editing.set(policy);
    this.form.reset(policy);
    this.formOpen.set(true);
  }

  protected askDelete(policy: CancellationPolicy, used: number): void {
    if (used) {
      this.toast.error(POLICY_IN_USE);
      return;
    }
    this.toDelete.set(policy);
  }

  protected save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const request = this.form.getRawValue();
    const policy = this.editing();
    (policy
      ? this.service.updatePolicy(policy.id, request)
      : this.service.createPolicy(request)
    ).subscribe({
      next: () => {
        this.toast.success(policy ? 'Policy saved' : 'Policy added');
        this.formOpen.set(false);
        this.load();
      },
      error: (e) => this.toast.error(e),
    });
  }

  protected remove(): void {
    this.service.deletePolicy(this.toDelete()!.id).subscribe({
      next: () => {
        this.toast.success('Policy deleted');
        this.load();
      },
      error: (e) => this.toast.error(e),
    });
    this.toDelete.set(null);
  }
}
