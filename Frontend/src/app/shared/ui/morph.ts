import { ApplicationRef } from '@angular/core';

let running = 0;

/**
 * Changes a list and lets the browser move each card from its old place to the new one.
 * Only the cards move: each one needs its own view-transition-name under .reshuffle, see offer-card.ts.
 * Without support (or with reduced motion), the list just changes.
 */
export function morph(app: ApplicationRef, change: () => void): void {
  const calm =
    typeof document.startViewTransition !== 'function' ||
    document.hidden ||
    matchMedia('(prefers-reduced-motion: reduce)').matches;
  if (calm) {
    change();
    return;
  }
  const page = document.documentElement;
  page.classList.add('reshuffle');
  running++;
  const transition = document.startViewTransition(() => {
    change();
    app.tick();
  });
  // a newer change can cancel this one: that is fine
  transition.ready.catch(() => undefined);
  transition.finished
    .catch(() => undefined)
    .then(() => {
      if (--running === 0) page.classList.remove('reshuffle');
    });
}
