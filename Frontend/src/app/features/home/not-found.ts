import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

/** The suitcase nobody collects: it goes round and round on the baggage belt. */
@Component({
  selector: 'app-not-found',
  imports: [RouterLink],
  template: `
    <div class="container page">
      <h1>This page does not exist</h1>
      <p>The address may be wrong, or the page was removed.</p>
      <div class="row">
        <a routerLink="/" class="btn btn-sun">Go to the home page</a>
        <a routerLink="/offers" class="btn btn-line">See all offers</a>
      </div>
    </div>
    <svg viewBox="0 0 1200 300" preserveAspectRatio="xMidYMax slice" aria-hidden="true">
      <path
        d="M130 226h20v66h-20zM410 226h20v66h-20zM690 226h20v66h-20zM970 226h20v66h-20z"
        fill="#7c94a3"
      />
      <path d="M-40 200h1280v34H-40z" fill="#07263b" />
      <path d="M-40 200h1280v15H-40z" fill="#4a6678" />
      <path class="belt" d="M-120 208H1320" stroke="#c7ef3e" stroke-width="5" />
      <g class="bag" style="--delay: 0s">
        <path
          d="M-38 84V62q0-10 10-10h56q10 0 10 10v22"
          fill="none"
          stroke="#07263b"
          stroke-width="8"
        />
        <rect x="-80" y="84" width="160" height="110" rx="16" fill="#ff8a1f" />
        <path d="M-52 84h14v110h-14zM38 84h14v110H38z" fill="#c25a00" />
        <circle cx="-2" cy="138" r="27" fill="#c7ef3e" />
        <path
          d="M-9 131q0-8 8-8t8 7q0 5-5 8-3 2-3 6M-1 151v1"
          fill="none"
          stroke="#07263b"
          stroke-width="4.5"
          stroke-linecap="round"
        />
        <path d="M-66 194h22v8h-22zM44 194h22v8H44z" fill="#07263b" />
      </g>
      <g class="bag" style="--delay: -6.5s">
        <path d="M-24 40V14h48v26" fill="none" stroke="#4a6678" stroke-width="7" />
        <rect x="-54" y="40" width="108" height="154" rx="14" fill="#0b62a0" />
        <path
          d="M-30 56v122M-10 56v122M10 56v122M30 56v122"
          stroke="#084b7c"
          stroke-width="5"
          stroke-linecap="round"
        />
        <path d="M-44 194h18v8h-18zM26 194h18v8H26z" fill="#07263b" />
      </g>
      <g class="bag" style="--delay: -13s">
        <path
          d="M-34 126q0-46 34-46t34 46"
          fill="none"
          stroke="#a8324a"
          stroke-width="8"
          stroke-linecap="round"
        />
        <path
          d="M-92 122h184q12 0 12 14v44q0 18-20 18H-84q-20 0-20-18v-44q0-14 12-14z"
          fill="#ff5c7a"
        />
        <path d="M-104 146h208" stroke="#a8324a" stroke-width="5" />
      </g>
    </svg>
  `,
  styles: `
    :host {
      display: grid;
      align-content: space-between;
    }
    .page {
      padding-bottom: 1rem;
    }
    p {
      margin-block: 0.5rem 1.5rem;
      color: var(--ink-soft);
      font-size: var(--text-lg);
    }
    svg {
      width: 100%;
      height: clamp(12rem, 34vw, 22rem);
    }
    .belt {
      stroke-dasharray: 34 26;
      animation: belt 1.35s linear infinite;
    }
    .bag {
      animation: ride 19.5s var(--delay) linear infinite;
    }
    @keyframes belt {
      to {
        transform: translateX(120px);
      }
    }
    @keyframes ride {
      from {
        transform: translateX(-260px);
      }
      to {
        transform: translateX(1473px);
      }
    }
    @media (prefers-reduced-motion: reduce) {
      .bag {
        animation: none;
        transform: translateX(calc(600px + var(--delay) / 1s * 40px));
      }
    }
  `,
})
export class NotFound {}
