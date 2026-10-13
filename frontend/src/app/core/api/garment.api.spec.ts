import { swatchOf } from './garment.api';

describe('swatchOf', () => {
  it('sin colores usa el color de borde', () => {
    expect(swatchOf({ colors: [] })).toBe('var(--c-border)');
  });

  it('con un color usa el tono medido en la foto si existe', () => {
    expect(swatchOf({ colors: [{ code: 'NAVY', hex: '#1F2A44', detectedHex: '#1E2A45', percentage: 100, primary: true }] }))
      .toBe('#1E2A45');
  });

  it('con varios colores pinta franjas proporcionales a su porcentaje', () => {
    const css = swatchOf({
      colors: [
        { code: 'BURGUNDY', hex: '#7B1E30', detectedHex: null, percentage: 60, primary: true },
        { code: 'NAVY', hex: '#1F2A44', detectedHex: null, percentage: 40, primary: false },
      ],
    });
    expect(css).toBe('linear-gradient(135deg, #7B1E30 0% 60%, #1F2A44 60% 100%)');
  });
});
