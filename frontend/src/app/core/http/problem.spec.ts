import { HttpErrorResponse } from '@angular/common/http';
import { messageKeyOf } from './problem';

describe('messageKeyOf', () => {
  it('usa la clave i18n que devuelve la API (RFC 9457)', () => {
    const error = new HttpErrorResponse({ status: 422, error: { messageKey: 'garment.categoryRequired' } });
    expect(messageKeyOf(error)).toBe('garment.categoryRequired');
  });

  it('distingue cuando el servidor no responde', () => {
    expect(messageKeyOf(new HttpErrorResponse({ status: 0 }))).toBe('error.network');
  });

  it('acepta los errores propios del navegador con forma de clave', () => {
    expect(messageKeyOf(new Error('photo.notAnImage'))).toBe('photo.notAnImage');
  });

  it('cualquier otra cosa es un error genérico (nunca se enseñan mensajes técnicos)', () => {
    expect(messageKeyOf(new Error('TypeError: x is undefined'))).toBe('error.generic');
    expect(messageKeyOf(new HttpErrorResponse({ status: 500, error: 'stack trace...' }))).toBe('error.generic');
  });
});
