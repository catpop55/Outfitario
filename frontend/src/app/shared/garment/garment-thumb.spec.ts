import { TestBed } from '@angular/core/testing';
import { describe, expect, it } from 'vitest';
import { ColorDto } from '../../core/api/garment.api';
import { GarmentThumb, shapeOf } from './garment-thumb';

const navy: ColorDto = { code: 'NAVY', hex: '#1f3a5f', detectedHex: null, percentage: 100, primary: true };

describe('GarmentThumb', () => {
  it('elige la silueta por tipo de prenda y, si no la conoce, por el hueco que ocupa', () => {
    expect(shapeOf({ categoryCode: 'JEANS', slot: 'BOTTOM' })).toBe('jeans');
    expect(shapeOf({ categoryCode: 'HIGH_HEELS', slot: 'FOOTWEAR' })).toBe('heel');
    expect(shapeOf({ categoryCode: 'NUEVO_TIPO', slot: 'FOOTWEAR' })).toBe('sneaker');
    expect(shapeOf({ categoryCode: 'NUEVO_TIPO', slot: 'OTRO' as never })).toBe('generic');
  });

  it('enseña la foto si la hay y, si no, la silueta pintada con el color de la prenda', () => {
    const fixture = TestBed.createComponent(GarmentThumb);
    fixture.componentRef.setInput('garment', { categoryCode: 'TSHIRT', slot: 'TOP', colors: [navy], thumbnailUrl: null });
    fixture.detectChanges();
    const shape = fixture.nativeElement.querySelector('.shape') as HTMLElement;
    expect(fixture.nativeElement.querySelector('img')).toBeNull();
    expect(shape.style.background).toContain('rgb(31, 58, 95)');

    fixture.componentRef.setInput('garment', { categoryCode: 'TSHIRT', slot: 'TOP', colors: [navy], thumbnailUrl: '/foto.jpg' });
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('img').getAttribute('src')).toBe('/foto.jpg');
    expect(fixture.nativeElement.querySelector('.shape')).toBeNull();
  });
});
