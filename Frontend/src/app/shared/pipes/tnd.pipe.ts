import { Pipe, PipeTransform } from '@angular/core';

const FORMAT = new Intl.NumberFormat('en', { maximumFractionDigits: 2 });

/** {{ 1290 | tnd }} gives "1,290 TND" */
@Pipe({ name: 'tnd' })
export class TndPipe implements PipeTransform {
  transform(value: number | null | undefined): string {
    return value == null ? '' : `${FORMAT.format(value)} TND`;
  }
}
