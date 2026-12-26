import { Component } from '@angular/core';
import { SEGMENTS } from './citrus';

/** Half a slice of orange setting on the sea. The text takes the color of the parent. */
@Component({
  selector: 'app-logo',
  template: `
    <svg viewBox="-104 -104 208 156" width="40" height="30" aria-hidden="true">
      <clipPath id="logo-horizon"><path d="M-104 -104h208v104h-208z" /></clipPath>
      <g clip-path="url(#logo-horizon)">
        <g class="slice">
          <circle r="98" fill="#ff8a1f" />
          <circle r="88" fill="#fff3dc" />
          @for (d of segments; track $index) {
            <path [attr.d]="d" fill="#ffa92e" />
          }
        </g>
      </g>
      <path
        d="M-96 18q24 -16 48 0t48 0 48 0 48 0M-60 42q20 -13 40 0t40 0 40 0"
        fill="none"
        stroke="currentColor"
        stroke-width="13"
        stroke-linecap="round"
      />
    </svg>
    <span>Margarita</span>
  `,
  styles: `
    :host {
      display: inline-flex;
      align-items: center;
      gap: 0.5rem;
      font-family: var(--font-display);
      font-size: 1.625rem;
      font-weight: 800;
      letter-spacing: -0.02em;
      line-height: 1;
    }
    .slice {
      transition: transform 1s var(--ease);
    }
    :host-context(a:hover) .slice {
      transform: rotate(108deg);
    }
  `,
})
export class Logo {
  protected readonly segments = SEGMENTS;
}
