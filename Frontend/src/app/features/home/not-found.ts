import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Empty } from '../../shared/ui/empty';

@Component({
  selector: 'app-not-found',
  imports: [Empty, RouterLink],
  template: `
    <div class="container page">
      <app-empty
        icon="map"
        heading="This page does not exist"
        text="The address may be wrong, or the page was removed."
      >
        <a routerLink="/offers" class="btn">See all offers</a>
      </app-empty>
    </div>
  `,
})
export class NotFound {}
