import { STOPS, stopAt } from '../../shared/ui/places';
import { heightAt, isNight, mix, positionAt, timeAt, wrap } from './sky-path';

describe('path of the sun', () => {
  it('finds the time again from the place in the sky', () => {
    for (let t = -0.4; t < 7.5; t += 0.3) {
      expect(positionAt.back(positionAt(t), isNight(t))).toBeCloseTo(t, 5);
    }
  });

  it('starts a new day after the night', () => {
    expect(wrap(8)).toBe(0);
    expect(wrap(-1)).toBe(7);
    expect(isNight(5.4)).toBe(false);
    expect(isNight(5.6)).toBe(true);
  });

  it('is high at noon and behind the horizon at both ends', () => {
    expect(heightAt(positionAt(2))).toBeLessThan(20);
    expect(heightAt(positionAt(5.45))).toBeGreaterThan(75);
  });

  it('writes the hour of each stop, and the hours between two stops', () => {
    STOPS.forEach((stop, i) => expect(timeAt(i)).toBe(stop.hour));
    expect(timeAt(7.5)).toBe('02:45');
  });

  it('opens on the stop that fits the time in Tunis', () => {
    expect(STOPS[stopAt(6)].city).toBe('Istanbul');
    expect(STOPS[stopAt(12)].city).toBe('Djerba');
    expect(STOPS[stopAt(21.8)].city).toBe('Paris');
    expect(STOPS[stopAt(3)].city).toBe('Dubai');
  });

  it('mixes two colors', () => {
    expect(mix('#000000', '#ffffff', 0)).toBe('#000000');
    expect(mix('#000000', '#ff8800', 0.5)).toBe('rgb(128 68 0)');
  });
});
