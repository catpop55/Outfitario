import { TestBed } from '@angular/core/testing';
import { beforeEach, describe, expect, it } from 'vitest';
import { Garment, Slot } from '../../core/api/garment.api';
import { TodayLook } from './today-look';

const g = (id: string, slot: Slot, categoryCode: string) => ({ id, slot, categoryCode, name: null, cutoutUrl: null }) as unknown as Garment;

function lookWith(pieces: Garment[]) {
  const fixture = TestBed.createComponent(TodayLook);
  fixture.componentRef.setInput('pieces', pieces);
  return fixture.componentInstance;
}

describe('TodayLook', () => {
  // Solo se prueba la lógica de la composición, sin pintar la plantilla
  beforeEach(() => TestBed.overrideComponent(TodayLook, { set: { template: '' } }));

  it('pone 3 láminas por fila y, con 4 prendas, 2 × 2 para que no queden pequeñas', () => {
    const three = [g('top', 'TOP', 'TSHIRT'), g('jeans', 'BOTTOM', 'JEANS'), g('shoes', 'FOOTWEAR', 'SNEAKERS')];
    expect(lookWith(three).columns()).toBe(3);
    expect(lookWith([g('coat', 'OUTERWEAR', 'BLAZER'), ...three]).columns()).toBe(2);
    expect(lookWith([g('dress', 'ONE_PIECE', 'CASUAL_DRESS'), g('flats', 'FOOTWEAR', 'BALLET_FLATS')]).columns()).toBe(2);
  });

  it('cada lámina tiene un fondo suave distinto y la cabecera lleva el número del día', () => {
    const look = lookWith([]);
    expect(look.tone(0)).not.toBe(look.tone(1));
    expect(look.tone(6)).toBe(look.tone(0));
    expect(look.issue).toMatch(new RegExp(`^Nº ${new Date().getDate()} · `));
  });
});
