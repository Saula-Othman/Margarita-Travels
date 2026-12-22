import { Pipe, PipeTransform, inject } from '@angular/core';
import { AuthService } from '../../core/auth/auth.service';
import { DemoDb } from '../../core/demo/demo-db';

/**
 * {{ review.userId | userName }} shows the name behind a userId.
 * DEMO: with the real API, staff pages can call GET /user/users/{userId}. A client is not allowed to,
 * so the Reviews service has to send the author name itself (to add to the contract).
 */
@Pipe({ name: 'userName' })
export class UserNamePipe implements PipeTransform {
  private readonly db = inject(DemoDb);
  private readonly auth = inject(AuthService);

  transform(userId: string): string {
    const me = this.auth.user();
    return me?.userId === userId ? `${me.firstName} ${me.lastName}`.trim() : this.db.nameOf(userId);
  }
}
