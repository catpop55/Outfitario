# Outfitario · frontend (Angular 22 · PWA)

```bash
npm install          # instala dependencias (la primera vez)
npm start            # http://localhost:4200 · /api se redirige al backend (proxy.conf.json)
npx ng test --watch=false   # tests unitarios con Vitest
npx ng build         # compilación de producción en dist/ (incluye el service worker)
```

| Carpeta | Contenido |
|---|---|
| `src/app/core/` | Servicios únicos: sesión (`AuthStore` con signals), interceptor JWT, guards, clientes de la API, i18n |
| `src/app/features/` | Pantallas, cargadas bajo demanda (`loadComponent`) |
| `src/app/shared/` | Utilidades y componentes reutilizables (compresión de fotos, tarjetas...) |
| `public/i18n/` | Traducciones (`es.json`, `en.json`). Añadir un idioma = añadir un fichero |
| `public/manifest.webmanifest` | Datos de instalación de la PWA |

El access token se guarda **solo en memoria**; la sesión se recupera con la cookie HttpOnly del refresh token.
