import { HttpErrorResponse } from '@angular/common/http';
import { messageKeyOf } from '../http/problem';
import { blobErrorToJson } from './me.api';

describe('blobErrorToJson', () => {
  it('convierte el error problem+json que llega como Blob para poder leer su messageKey', async () => {
    const blob = new Blob([JSON.stringify({ messageKey: 'user.notFound' })], { type: 'application/problem+json' });
    const converted = await blobErrorToJson(new HttpErrorResponse({ status: 404, error: blob }));
    expect(messageKeyOf(converted)).toBe('user.notFound');
  });

  it('si el Blob no es JSON deja el error como estaba', async () => {
    const original = new HttpErrorResponse({ status: 500, error: new Blob(['<html>error</html>']) });
    expect(await blobErrorToJson(original)).toBe(original);
  });

  it('los errores que no son Blob no se tocan', async () => {
    const original = new HttpErrorResponse({ status: 0 });
    expect(await blobErrorToJson(original)).toBe(original);
  });
});
