import {
  Component,
  DestroyRef,
  ElementRef,
  afterNextRender,
  computed,
  inject,
  input,
  signal,
  viewChild,
} from '@angular/core';
import { RouterLink } from '@angular/router';
import { TndPipe } from '../../shared/pipes/tnd.pipe';
import { Citrus, FRUITS } from '../../shared/ui/citrus';
import { Drawings } from '../../shared/ui/drawings';
import { Icon } from '../../shared/ui/icon';
import { STOPS, stopAt, tunisHour, tunisTime } from '../../shared/ui/places';
import { heightAt, isNight, mix, positionAt, timeAt, wrap } from './sky-path';

/** What we sell in a city: shown on the sticker. */
export interface Deal {
  destinationId: number;
  count: number;
  from: number;
}

const COUNT = STOPS.length;
const REST = 8000;

/**
 * The opening of the site: drag the sun across the sky and the city below changes with the hour.
 * `t` is the time of the day as a number: 0 = Istanbul at sunrise ... 7 = Dubai at night.
 */
@Component({
  selector: 'app-sky-hero',
  imports: [Citrus, Icon, RouterLink, TndPipe],
  templateUrl: './sky-hero.html',
  styleUrl: './sky-hero.scss',
  host: {
    '[style]': 'colors()',
    '[class.dragging]': 'dragging()',
    '(pointermove)': 'lean($event)',
  },
})
export class SkyHero {
  readonly deals = input<Record<string, Deal>>({});

  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef).nativeElement;
  private readonly sun = viewChild.required<ElementRef<HTMLElement>>('sun');
  private readonly calm =
    typeof matchMedia === 'function' && matchMedia('(prefers-reduced-motion: reduce)').matches;

  protected readonly stops = STOPS;
  protected readonly letters = STOPS.map((s) => [...s.city]);
  protected readonly now = tunisTime();

  /** Time of the day, 0 to 8. Starts at the real hour in Tunis. */
  protected readonly t = signal(stopAt(tunisHour()));
  /** The stop closest to the sun. */
  protected readonly index = computed(() => Math.round(wrap(this.t()) + COUNT) % COUNT);
  protected readonly stop = computed(() => STOPS[this.index()]);
  /** The city on screen. It changes when its drawing is ready. */
  protected readonly shown = signal(this.index());
  protected readonly deal = computed(() => this.deals()[STOPS[this.shown()].city]);

  protected readonly dragging = signal(false);
  protected readonly touched = signal(false);
  protected readonly playing = signal(!this.calm);
  private readonly visible = signal(true);
  protected readonly still = computed(() => !this.playing() && !this.touched());

  protected readonly night = computed(() => isNight(this.t()));
  protected readonly place = computed(() => {
    const x = positionAt(this.t());
    return { x, y: heightAt(x) };
  });
  protected readonly at = computed(
    () => `translate(${this.place().x}cqw, ${this.place().y}cqh) translate(-50%, -50%)`,
  );
  protected readonly clock = computed(() => timeAt(this.t()));

  /** The sky and the fruit melt from one stop into the next. */
  protected readonly colors = computed(() => {
    const t = wrap(this.t()) + COUNT;
    const a = STOPS[Math.floor(t) % COUNT];
    const b = STOPS[(Math.floor(t) + 1) % COUNT];
    const f = t % 1;
    // the sun becomes the moon behind the horizon, so there the fruit changes at once
    const fruit = a.fruit === 'rose' || a.city === 'Dubai' ? Math.round(f) : f;
    const [peel, pith, flesh, juice] = FRUITS[a.fruit].map((c, i) =>
      mix(c, FRUITS[b.fruit][i], fruit),
    );
    return {
      '--s0': mix(a.sky[0], b.sky[0], f),
      '--s1': mix(a.sky[1], b.sky[1], f),
      '--s2': mix(a.sky[2], b.sky[2], f),
      '--glow': mix(a.glow, b.glow, f),
      '--peel': peel,
      '--pith': pith,
      '--flesh': flesh,
      '--juice': juice,
    };
  });

  protected readonly drawings = inject(Drawings);
  private frame = 0;
  private timer = 0;

  constructor() {
    this.load(this.index());

    afterNextRender(() => {
      const observer = new IntersectionObserver(([entry]) => {
        this.visible.set(entry.isIntersecting);
        this.rest();
      });
      observer.observe(this.host);
      const onVisibility = () => this.rest();
      document.addEventListener('visibilitychange', onVisibility);
      this.destroyRef.onDestroy(() => {
        observer.disconnect();
        document.removeEventListener('visibilitychange', onVisibility);
        cancelAnimationFrame(this.frame);
        clearTimeout(this.timer);
      });
    });
  }
  private readonly destroyRef = inject(DestroyRef);

  /** Go to a city by name: used by the search form. */
  goToCity(city: string): void {
    const i = STOPS.findIndex((s) => s.city === city);
    if (i >= 0 && i !== this.index()) {
      this.stopPlaying();
      this.travel(i);
    }
  }

  protected toggle(): void {
    this.playing.update((on) => !on);
    if (this.playing()) this.travel(this.index() + 1);
    else this.rest();
  }

  protected step(by: number): void {
    this.stopPlaying();
    this.travel(this.index() + by);
  }

  protected onKey(event: KeyboardEvent): void {
    const by = { ArrowRight: 1, ArrowUp: 1, ArrowLeft: -1, ArrowDown: -1 }[event.key];
    if (by) {
      event.preventDefault();
      this.step(by);
    } else if (event.key === 'Home' || event.key === 'End') {
      event.preventDefault();
      this.stopPlaying();
      this.travel(event.key === 'Home' ? 0 : COUNT - 1);
    }
  }

  /* ---------- Dragging ---------- */
  private grabOffset = 0;

  protected grab(event: PointerEvent): void {
    if (event.button !== 0) return;
    cancelAnimationFrame(this.frame);
    this.stopPlaying();
    this.dragging.set(true);
    this.grabOffset = this.percent(event) - this.place().x;
    this.sun().nativeElement.setPointerCapture(event.pointerId);
  }

  protected drag(event: PointerEvent): void {
    if (!this.dragging()) return;
    const x = Math.min(99, Math.max(1, this.percent(event) - this.grabOffset));
    this.t.set(positionAt.back(x, this.night()));
    this.show(this.index());
  }

  protected drop(): void {
    if (!this.dragging()) return;
    this.dragging.set(false);
    // pushed behind the horizon: the night (or the next day) begins
    const t = wrap(this.t());
    const edges: [boolean, number][] = [
      [t < -0.2, -1],
      [t > 5.2 && t < 5.5, 6],
      [t >= 5.5 && t < 5.8, 5],
      [t > 7.2, COUNT],
    ];
    this.travel(edges.find(([hit]) => hit)?.[1] ?? Math.round(t), 520);
  }

  private percent(event: PointerEvent): number {
    const box = this.host.getBoundingClientRect();
    return ((event.clientX - box.left) / box.width) * 100;
  }

  /** The layers slide a little against each other when the mouse moves. */
  protected lean(event: PointerEvent): void {
    if (event.pointerType !== 'mouse' || this.calm) return;
    this.host.style.setProperty('--lean', String((this.percent(event) - 50) / 50));
  }

  /* ---------- Moving ---------- */
  private travel(to: number, duration = 1500): void {
    cancelAnimationFrame(this.frame);
    clearTimeout(this.timer);
    const from = wrap(this.t());
    const target = ((to % COUNT) + COUNT) % COUNT;
    this.load(target);
    if (this.calm || from === to) {
      this.t.set(target);
      this.show(target);
      return this.rest();
    }
    const start = performance.now();
    const tick = (time: number) => {
      const p = Math.min(1, (time - start) / duration);
      const eased = p < 0.5 ? 4 * p ** 3 : 1 - (-2 * p + 2) ** 3 / 2;
      this.t.set(p === 1 ? target : wrap(from + (to - from) * eased));
      if (p >= 0.42) this.show(target);
      if (p < 1) this.frame = requestAnimationFrame(tick);
      else this.rest();
    };
    this.frame = requestAnimationFrame(tick);
  }

  /** Wait at a city, then go to the next one. Nothing moves when nobody can see it. */
  private rest(): void {
    clearTimeout(this.timer);
    if (this.playing() && this.visible() && !document.hidden) {
      this.timer = window.setTimeout(() => this.travel(this.index() + 1), REST);
    }
  }

  private stopPlaying(): void {
    this.touched.set(true);
    this.playing.set(false);
    clearTimeout(this.timer);
  }

  /* ---------- Drawings ---------- */
  private wanted = this.index();

  private show(index: number): void {
    this.wanted = index;
    if (this.shown() === index) return;
    this.load(index).then(() => {
      if (this.wanted === index) this.shown.set(index);
    });
  }

  /** Loads a city, then its two neighbours, so the next move is ready. */
  private load(index: number): Promise<void> {
    const at = (i: number) => STOPS[(i + COUNT) % COUNT].scene;
    const ready = this.drawings.load(at(index));
    ready.then(() => {
      this.drawings.load(at(index + 1));
      this.drawings.load(at(index - 1));
    });
    return ready;
  }
}
