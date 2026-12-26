import { Component, ElementRef, afterRenderEffect, inject, input } from '@angular/core';

const DRUM = ' ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789:';

/**
 * Letters of an airport board. When the text changes (or when [on] becomes true) each flap turns until it
 * finds its letter. Screen readers get the plain text.
 */
@Component({
  selector: 'app-flaps',
  template: `
    <span class="sr-only">{{ on() ? text() : '' }}</span>
    <span class="flaps" aria-hidden="true">
      @for (cell of cells(); track $index) {
        <i> </i>
      }
    </span>
  `,
  styles: `
    :host {
      display: inline-block;
    }
    .flaps {
      display: inline-flex;
      gap: 2px;
      vertical-align: middle;
    }
    i {
      display: grid;
      place-items: center;
      width: var(--flap, 1.25rem);
      height: calc(var(--flap, 1.25rem) * 1.5);
      border-radius: 3px;
      background: linear-gradient(#1d4059 48%, #041420 48% 52%, #15334a 52%);
      color: inherit;
      font: 400 calc(var(--flap, 1.25rem) * 0.92) / 1 var(--font-board);
      font-style: normal;
      white-space: pre;
    }
  `,
})
export class Flaps {
  readonly text = input.required<string>();
  readonly length = input.required<number>();
  readonly on = input(true);
  /** Wait before turning, in ms: rows start one after the other. */
  readonly delay = input(0);

  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef).nativeElement;
  protected readonly cells = () => Array.from({ length: this.length() });
  private timers: number[] = [];

  constructor() {
    afterRenderEffect((onCleanup) => {
      const target = this.on() ? this.text().toUpperCase().slice(0, this.length()) : '';
      const flaps = [...this.host.querySelectorAll('i')];
      const calm = matchMedia('(prefers-reduced-motion: reduce)').matches;
      flaps.forEach((flap, i) => {
        const letter = target[i] ?? ' ';
        const now = flap.textContent || ' ';
        if (now === letter) return;
        if (calm) flap.textContent = letter;
        else
          this.turn(flap, letter, 3 + ((i * 7 + letter.charCodeAt(0)) % 6), this.delay() + i * 28);
      });
      onCleanup(() => {
        this.timers.forEach(clearTimeout);
        this.timers = [];
      });
    });
  }

  private turn(flap: HTMLElement, letter: string, turns: number, wait: number): void {
    const step = (left: number) => {
      flap.textContent = left ? DRUM[Math.floor(Math.random() * DRUM.length)] : letter;
      flap.animate?.([{ transform: 'scaleY(0.12)' }, { transform: 'none' }], {
        duration: left ? 62 : 120,
        easing: 'ease-out',
      });
      if (left) this.timers.push(window.setTimeout(() => step(left - 1), 66));
    };
    this.timers.push(window.setTimeout(() => step(turns), wait));
  }
}
