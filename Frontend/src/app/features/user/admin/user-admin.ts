import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { UserService } from '../user.service';

@Component({
  selector: 'app-user-admin',
  imports: [DatePipe],
  template: `
    <div class="page-head">
      <div>
        <h1>Users</h1>
        <p>You change roles and passwords in Keycloak.</p>
      </div>
    </div>

    <div class="stack">
      <div class="field" style="max-width: 22rem">
        <label for="search">Search by name or email</label>
        <input id="search" class="input" type="search" #search (input)="query.set(search.value)" />
      </div>
      <div class="panel panel-flush table-wrap">
        <table class="table">
          <thead>
            <tr>
              <th>Name</th>
              <th>Email</th>
              <th>Phone</th>
              <th>Address</th>
              <th>Since</th>
            </tr>
          </thead>
          <tbody>
            @for (u of found(); track u.id) {
              <tr>
                <td>
                  <strong>{{ u.firstName }} {{ u.lastName }}</strong>
                </td>
                <td>{{ u.email }}</td>
                <td>{{ u.phone ?? 'Not given' }}</td>
                <td>{{ u.address ?? 'Not given' }}</td>
                <td>{{ u.createdAt | date: 'd MMM y' }}</td>
              </tr>
            } @empty {
              <tr>
                <td colspan="5" class="muted">No user found.</td>
              </tr>
            }
          </tbody>
        </table>
      </div>
    </div>
  `,
})
export class UserAdmin {
  private readonly users = toSignal(inject(UserService).list(), { initialValue: [] });
  protected readonly query = signal('');
  protected readonly found = computed(() =>
    this.users().filter((u) =>
      `${u.firstName} ${u.lastName} ${u.email}`
        .toLowerCase()
        .includes(this.query().trim().toLowerCase()),
    ),
  );
}
