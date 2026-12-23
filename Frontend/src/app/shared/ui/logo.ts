import { Component } from '@angular/core';

/** Sun setting on the sea. The text takes the color of the parent. */
@Component({
  selector: 'app-logo',
  template: `
    <svg viewBox="4 7 24 20" width="34" height="28" aria-hidden="true">
      <path d="M6 18a10 10 0 0 1 20 0z" fill="var(--sun)" />
      <path d="M4 18h24v3H4zM8 23h16v3H8z" fill="var(--sky)" />
    </svg>
    <span>Margarita</span>
  `,
  styles: `
    :host {
      display: inline-flex;
      align-items: center;
      gap: 0.5rem;
      font-family: var(--font-display);
      font-size: 1.3125rem;
      font-weight: 600;
      letter-spacing: -0.02em;
    }
  `,
})
export class Logo {}
