import { Injectable, inject, signal } from '@angular/core';
import { DomSanitizer, SafeHtml } from '@angular/platform-browser';

/** Loads the drawings of public/scenes once, to put them inside the page where they can move. */
@Injectable({ providedIn: 'root' })
export class Drawings {
  private readonly sanitizer = inject(DomSanitizer);
  private readonly loading = new Map<string, Promise<void>>();
  /** By scene name: [far, mid, near]. Empty until it is loaded. */
  readonly all = signal<Record<string, SafeHtml[]>>({});

  load(scene: string): Promise<void> {
    let promise = this.loading.get(scene);
    if (!promise) {
      promise = Promise.all(
        ['far', 'mid', 'near'].map((layer) =>
          fetch(`scenes/${scene}-${layer}.svg`).then((r) => (r.ok ? r.text() : '')),
        ),
      )
        // Safe: these are our own drawings from public/scenes, never something a user typed.
        .then((parts) => parts.map((svg) => this.sanitizer.bypassSecurityTrustHtml(svg)))
        .then((parts) => this.all.update((all) => ({ ...all, [scene]: parts })))
        // no drawing: the sky and the sun still work
        .catch(() => undefined);
      this.loading.set(scene, promise);
    }
    return promise;
  }
}
