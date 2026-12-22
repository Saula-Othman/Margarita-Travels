import { Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ToastService } from '../../../shared/ui/toast';
import { UserProfile } from '../user.models';
import { UserService } from '../user.service';

@Component({
  selector: 'app-profile',
  imports: [ReactiveFormsModule],
  templateUrl: './profile.html',
})
export class Profile {
  private readonly service = inject(UserService);
  private readonly toast = inject(ToastService);

  protected readonly profile = signal<UserProfile | null>(null);
  /** Same rules as the User service. */
  protected readonly form = inject(NonNullableFormBuilder).group({
    firstName: ['', [Validators.required, Validators.maxLength(100)]],
    lastName: ['', [Validators.required, Validators.maxLength(100)]],
    phone: ['', Validators.pattern(/^\+?[0-9 ]{8,20}$/)],
    address: ['', Validators.maxLength(255)],
  });

  constructor() {
    this.service.me().subscribe((profile) => this.show(profile));
  }

  private show(profile: UserProfile): void {
    this.profile.set(profile);
    this.form.reset({ ...profile, phone: profile.phone ?? '', address: profile.address ?? '' });
  }

  protected save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const value = this.form.getRawValue();
    this.service
      .updateMe({ ...value, phone: value.phone || null, address: value.address || null })
      .subscribe({
        next: (profile) => {
          this.show(profile);
          this.toast.success('Profile saved');
        },
        error: (e) => this.toast.error(e),
      });
  }
}
