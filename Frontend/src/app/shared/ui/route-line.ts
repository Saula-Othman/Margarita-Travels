import { Component, input } from '@angular/core';
import { Icon } from './icon';
import { IconName } from './icons';

/** Tunis - - - plane - - - Paris: the plane (or the bus, the ferry...) really goes from one city to the other. */
@Component({
  selector: 'app-route-line',
  imports: [Icon],
  template: `
    <strong>{{ from() }}</strong>
    <span class="way" aria-hidden="true">
      <svg viewBox="0 0 400 60" preserveAspectRatio="none">
        <path d="M6 50Q200 -26 394 50" />
      </svg>
      <span class="along"><app-icon class="hop" [name]="icon()" [size]="26" /></span>
    </span>
    <strong>{{ to() }}</strong>
  `,
  styles: `
    :host {
      display: grid;
      grid-template-columns: auto minmax(4rem, 1fr) auto;
      align-items: end;
      gap: 0.75rem;
      padding: 1rem 1.25rem;
      border-radius: var(--r-panel);
      background: var(--sky-pale);
    }
    strong {
      font-family: var(--font-display);
      font-size: 1.25rem;
      font-weight: 700;
    }
    .way {
      position: relative;
      height: 3.75rem;
      container-type: inline-size;
    }
    svg {
      width: 100%;
      height: 100%;
      overflow: visible;
    }
    path {
      fill: none;
      stroke: var(--sea);
      stroke-width: 2.5;
      stroke-linecap: round;
      stroke-dasharray: 0.1 9;
      vector-effect: non-scaling-stroke;
    }
    .along,
    .hop {
      position: absolute;
      left: 0;
      top: 0;
    }
    .along {
      transform: translateX(50cqw);
    }
    .hop {
      display: grid;
      place-items: center;
      width: 2.75rem;
      height: 2.75rem;
      margin: -1.375rem;
      border-radius: 50%;
      background: var(--sun);
      color: var(--ink);
      transform: translateY(12px);
    }
    /* sideways at a constant speed, and up then down: together they draw the curve */
    @media (prefers-reduced-motion: no-preference) {
      .along {
        animation: along 5.5s linear infinite;
      }
      .hop {
        animation: hop 5.5s linear infinite;
      }
    }
    @keyframes along {
      0%,
      4% {
        transform: translateX(1.5cqw);
      }
      90%,
      100% {
        transform: translateX(98.5cqw);
      }
    }
    @keyframes hop {
      0%,
      4% {
        transform: translateY(50px) scale(0);
        animation-timing-function: cubic-bezier(0.33, 0.67, 0.67, 1);
      }
      47% {
        transform: translateY(12px) scale(1);
        animation-timing-function: cubic-bezier(0.33, 0, 0.67, 0.33);
      }
      90%,
      100% {
        transform: translateY(50px) scale(0);
      }
    }
  `,
})
export class RouteLine {
  readonly from = input.required<string>();
  readonly to = input.required<string>();
  readonly icon = input<IconName>('plane');
}
