import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { DemoDb } from '../../core/demo/demo-db';
import { respond } from '../../core/demo/demo-response';
import { UserProfile, UserProfileRequest } from './user.models';

/** Microservice User. Gateway path: /user/users. */
@Injectable({ providedIn: 'root' })
export class UserService {
  private readonly db = inject(DemoDb);
  private readonly auth = inject(AuthService);

  /** GET /user/users/me */
  me(): Observable<UserProfile> {
    return respond(this.current());
  }

  /** PUT /user/users/me */
  updateMe(request: UserProfileRequest): Observable<UserProfile> {
    return respond(Object.assign(this.current(), request));
  }

  /** GET /user/users (ADMIN) */
  list(): Observable<UserProfile[]> {
    return respond(this.db.users);
  }

  private current(): UserProfile {
    const user = this.auth.user()!;
    let profile = this.db.users.find((u) => u.userId === user.userId);
    if (!profile) {
      // like the User service: the profile is created from the token on the first call
      profile = {
        id: this.db.nextId(this.db.users),
        userId: user.userId,
        email: user.email,
        firstName: user.firstName,
        lastName: user.lastName,
        phone: null,
        address: null,
        createdAt: new Date().toISOString(),
      };
      this.db.users.push(profile);
    }
    return profile;
  }
}
