import { HttpErrorResponse } from '@angular/common/http';

/**
 * Convierte cualquier error en una clave i18n para enseñársela al usuario.
 * La API responde con RFC 9457 (problem+json) e incluye "messageKey"; los errores propios del
 * navegador (p. ej. al preparar la foto) usan como mensaje su propia clave.
 */
export function messageKeyOf(error: unknown): string {
  if (error instanceof HttpErrorResponse) {
    if (error.status === 0) return 'error.network';
    const key = (error.error as { messageKey?: unknown } | null)?.messageKey;
    return typeof key === 'string' ? key : 'error.generic';
  }
  if (error instanceof Error && /^[a-z]+\.[a-zA-Z]+$/.test(error.message)) {
    return error.message;
  }
  return 'error.generic';
}
