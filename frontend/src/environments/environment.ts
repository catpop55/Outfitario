// Producción: la PWA y la API se sirven desde el mismo dominio (Nginx hace de proxy de /api)
export const environment = {
  production: true,
  apiUrl: '/api/v1',
};
