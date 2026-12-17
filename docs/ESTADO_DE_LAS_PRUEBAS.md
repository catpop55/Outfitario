# Estado de las pruebas de Outfitario

> **Para qué sirve:** lista de trabajo para la fase final del proyecto. Recoge qué está probado, qué no y qué riesgos
> (de seguridad o de otro tipo) quedan por comprobar, para dejar la aplicación probada de principio a fin antes de la
> entrega. **Se actualiza cada vez que se añade una funcionalidad o un test.**
>
> **Última actualización:** 16/12/2026 · Ya no queda ningún cuadrado de color en lugar de una prenda: el Armario (rejilla y
> «Sin terminar»), la ficha y el Modo tienda enseñan la silueta (`GarmentThumb`) sobre el gris del armario cuando la
> prenda no tiene foto. Comprobado con 3 prendas sin foto creadas a mano en la BD local (borradas después).
> Antes: Recortes de prendas sin restos del fondo: rembg mezclaba el borde con negro y
> dejaba un aro oscuro (muy visible en prendas blancas); ahora se pide solo la máscara y el color del borde se calcula con
> pymatting (`tryon-service/cutout_utils.py`, test `test_cutout_utils.py`: 3 colores de prenda × 4 fondos, desviación del
> borde ≤ 0,3 niveles frente a 29–149 antes). Las miniaturas y la ficha llevan una sombra suave debajo de la prenda
> (`ImageProcessorTest`). Se volvieron a recortar las 6 prendas de la cuenta demo. Antes: «¿Para qué puedes vestirte hoy?» se puede tocar: las ocasiones cubiertas
> llevan a Outfits con esa ocasión elegida (`?ocasion=`), y las no cubiertas enseñan el básico que bastaría para cubrirla
> (o que hacen falta varias prendas). Comprobado en la app (oficina → botines chelsea; boda → mocasines; `?ocasion=`
> elige «Reunión familiar»). Antes, el mismo día: «¿Qué me falta?»: «Outfits sugeridos» (en lugar de «Mirar en tienda»)
> enseña hasta 5 outfits con el básico (`GET /insights/gaps/{code}/outfits`); la prenda que no tienes va con borde
> discontinuo y la etiqueta «No la tienes». Comprobado en la app con la cuenta demo. **Los tests de outfits, «qué me
> falta» y modo tienda ya no usan la cuenta demo** (fallaban 7 tras borrar sus prendas de ejemplo): cargan su propio armario
> con `src/test/resources/sql/example-wardrobe.sql` dentro de la transacción del test. Antes: «¿Qué me falta?» enseña una foto de producto de cada básico
> (`frontend/public/basics/<CODE>.jpg`, 31 fotos generadas con SDXL y recortadas con `tools/basics/gen_basics.py`; si una
> falta, sale la silueta). Comprobado en la app con la cuenta demo (botines, zapatillas, mocasines). 15/12/2026 · el Probador pasa a ser una pestaña propia de la barra inferior (antes era un
> acceso desde Inicio) y el Perfil deja de serlo: se abre con «Mi perfil» (botón redondo con la inicial) arriba en Inicio, y el perfil vuelve
> con «‹ Inicio». Las tarjetas de outfit (Inicio y Outfits) enseñan, para las prendas sin foto, la silueta de su tipo
> pintada con sus colores en vez de un cuadrado de color; frontend 20/20 en verde. 14/12/2026 · el probador genera en segundo plano (cola de trabajos) sin bloquear la app;
> antes, quitar el fondo a las prendas (ISNet) y el prototipo del probador (FASHN VTON).

## Cómo usar este documento

1. Antes de la entrega, recorrer las secciones 3 a 6 de arriba abajo, convertir cada `[ ]` en un test (o en una
   comprobación manual documentada) y marcarlo `[x]` con el nombre del test.
2. Los puntos marcados **⚠️** son sospechas o defectos ya detectados y aún sin corregir: van primero.
3. Cuando se añada una funcionalidad nueva, apuntar aquí sus tests y lo que quede sin cubrir.

**Cómo se ejecuta todo:**

| Qué | Comando | Requisitos |
|---|---|---|
| Tests del backend | `cd backend && mvnw.cmd test` | WampServer arrancado (MySQL 9.1, puerto 3308). Lo arranca el usuario: pide permisos de administrador. |
| Tests del frontend | `cd frontend && npx ng test --watch=false` | Nada |
| Compilación de producción | `cd frontend && npx ng build` | Nada |
| Integración continua | Pestaña *Actions* de GitHub (`.github/workflows/ci.yml`) | MySQL 8.4 en un contenedor de servicio |

**Reglas de los tests del backend** (aprendidas a base de fallos):
- Son de integración contra la BD real de desarrollo, con `@Transactional`, así que todo se deshace al acabar.
- **No** deben depender de cifras fijas de la cuenta demo (número de prendas, usos, preferencias, exportaciones
  hechas...): el usuario usa esa cuenta para probar la app y los datos cambian. Hay que comparar con la BD o con el
  valor de antes de la acción. (La contraseña de la demo también la cambió el usuario en su BD local; los tests no la usan.)
- Lo que se ejecuta en `afterCommit` (borrar ficheros) **no** se ejecuta en estos tests, porque la transacción se deshace.
- Si el código hace un `UPDATE` masivo (JPQL `@Modifying`) y luego lee entidades en la misma transacción, Hibernate
  puede devolver copias desfasadas: mejor modificar las entidades una a una.

---

## 1. Resumen

| Ámbito | Tests | Estado |
|---|---|---|
| Backend | 117 en 21 clases | ✅ Todos en verde (16/12/2026) |
| Frontend | 22 en 8 ficheros | ✅ Todos en verde (17/12/2026); salvo la miniatura de prenda y la composición del look del día, solo cubren utilidades: **ninguna pantalla tiene test** |
| Extremo a extremo (navegador) | 0 | ❌ Solo pruebas manuales en el navegador |
| Seguridad automatizada (ZAP, auditoría de dependencias) | 0 | ❌ Solo Dependabot |
| Rendimiento (RNF-01: p95 < 300 ms con 50 usuarios) | 0 | ❌ Sin hacer |
| Accesibilidad | 0 | ❌ Sin hacer |

---

## 2. Lo que YA está probado

### Backend (`backend/src/test/java/com/outfitario/`)

| Clase | Qué cubre |
|---|---|
| `OutfitarioBackendApplicationTests` | El contexto de Spring arranca (`contextLoads`). |
| `auth/RegistrationApiTest` | Alta de un adulto y login inmediato (dev sin verificación); rechazo de menores de 18; sin aceptar términos no hay registro; contraseña común rechazada; email repetido avisado (en dev); perfil: cambiar datos, consentimientos y contraseña. |
| `auth/EmailVerificationTest` | Con verificación activa: no se entra hasta abrir el enlace, el enlace sirve una sola vez; registrarse con un email existente responde igual que un alta nueva (no revela cuentas); una cuenta sin verificar se borra a los 7 días (a los 6 todavía no) y nunca una activa. |
| `auth/PasswordPolicyTest` | Rechaza contraseñas cortas, comunes o triviales, y las que contienen el email o el nombre; acepta frases largas. |
| `auth/PasswordResetTest` | El enlace del email cambia la contraseña y solo sirve una vez; la contraseña vieja deja de valer; un email inexistente recibe la misma respuesta (202) y no se envía nada; pedir otro enlace anula el anterior; la contraseña nueva también debe ser segura. |
| `privacy/PrivacyApiTest` | La exportación es un ZIP con `datos.json` y `LEEME.txt`, sin hash de contraseña, y queda en `gdpr_requests`; sin sesión no se exporta; la baja pide la contraseña, deja la cuenta en `PENDING_DELETION`, permite login y se puede cancelar; a los 13 días no se borra y a los 15 sí, y solo queda el hash del email; una cuenta activa nunca se borra; **con la baja pendiente** solo se puede ver el perfil, exportar, cancelar y consultar catálogos (lo demás da 403, y al cancelar vuelve todo); **una cuenta suspendida o borrada** no puede seguir usando un token que aún no ha caducado (401). |
| `wardrobe/GarmentTest` | Estados de la prenda (unitario): confirmar el borrador, no confirmar dos veces, no confirmar sin tipo, lavadora ida y vuelta, el borrador no cambia de estado, «me la he puesto» suma usos y guarda la fecha más reciente. |
| `wardrobe/GarmentApiTest` | Ciclo completo con foto (subir, confirmar, editar, borrar); **otro usuario recibe 404** en GET y DELETE; sin sesión no se sube nada; un código de catálogo inventado se rechaza. |
| `integration/ImageProcessorTest` | Miniatura de una prenda sin fondo: centrada sobre el gris del armario, con sombra suave justo debajo que se difumina, y sin sombra en las esquinas. |
| `wardrobe/GarmentCutoutTest` | Quitar el fondo (servicio de imágenes simulado con `@MockitoBean`): al subir la foto se guarda el recorte, la miniatura es cuadrada con la prenda entera sobre gris claro y los colores salen de la prenda; volver a la foto original y recortar otra vez; si el servicio no responde, la prenda se guarda igual con su foto y «quitar el fondo» da 503 `garment.cutoutUnavailable`; otro usuario recibe 404. |
| `integration/ColorExtractorTest` | Ignora el fondo blanco; detecta dos colores con su proporción; detecta una prenda del mismo color que el fondo. |
| `integration/MediaSecurityTest` | El almacenamiento rechaza path traversal; las URL firmadas caducan y no se pueden manipular; las fotos se redimensionan y pierden el EXIF; un fichero que no es una imagen se rechaza. |
| `recommendation/ColorHarmonyTest` | Conversión a Lab; neutros con un acento; análogos; complementarios; tres saturados sin relación puntúan bajo; celeste y rosa (138°) son complementarios; los pastel combinan mejor que los vivos; un choque en un complemento pesa menos que en una prenda grande; el motivo principal es el del par más visible; colores casi iguales (blanco y blanco roto) penalizan; todo del mismo tono y blanco/negro valen 0,90 y negro con marengo menos; repetir el acento («color.echo»). |
| `recommendation/FashionRulesTest` | La corbata necesita camisa; nada de verano con invierno (sandalias + plumas, pantalón corto + bufanda); ropa de deporte no va con ropa de vestir ni de noche; las fórmulas clásicas suben la nota y dan motivo; traje completo frente a chaqueta de traje suelta; todo vaquero del mismo lavado; el motor nunca propone una combinación imposible. |
| `shop/ShopSimilarityTest` | La misma foto con los colores en otro orden (negro 53 % + marino 47 % frente a marino 54 % + negro 46 %) es casi igual; polo negro frente a gris marengo es parecido pero no igual, y marino frente a azul eléctrico no; otro color u otra prenda no cuentan; un color del 30 % o más cuenta como de la prenda. |
| `recommendation/OutfitEngineTest` | RN-02 (arriba, abajo y calzado); RN-04 (un solo estampado llamativo); RN-05 (formalidad); aviso si falta calzado; RN-07 (frío y calor); prenda fijada; variedad de los 5 outfits; RN-08 (combinación rechazada); RN-09 (prenda de ayer); OE3 (10 «no me gusta» a un color lo bajan en el ranking); el hash de la combinación no depende del orden; el abrigo puede ser un punto más formal que la ocasión pero no menos (blazer de 5 en «Trabajo casual»); con frío, si ningún abrigo encaja, el outfit sale sin abrigo. |
| `outfit/OutfitApiTest` | Genera outfits completos con puntuación y motivos; en una entrevista solo prendas arregladas; me gusta / me lo pongo / no me gusta (aprende, guarda, suma usos, descarta); **otro usuario recibe 404**; una ocasión inventada se rechaza; sin prendas suficientes se explica qué falta. |
| `insights/InsightsApiTest` | Propone básicos que faltan y nunca los que ya tiene; un básico descartado no vuelve; cada hueco dice cuántos outfits nuevos daría; cobertura de ocasiones y prendas olvidadas; **outfits de ejemplo con el básico que falta** (hasta 5, de mejor a peor, con una sola pieza marcada como `essentialCode` y el resto prendas del armario; básico inexistente → 404); **sin calzado ninguna ocasión está cubierta y cada una dice qué básico la cubriría** (`missingBasic`, p. ej. un calzado para «día a día»); lo ya cubierto no propone nada. |
| `tryon/TryOnServiceTest` | Probador (unitario, con Mockito): viste primero lo de abajo y luego lo de arriba por capas, encadenando la imagen y avisando antes de cada prenda; ignora el calzado; pide al servicio que detecte el tipo de foto (`auto`); sin nada que se pueda probar da `tryon.nothingToWear`; sabe si el resultado ya está guardado (otra semilla, otro resultado); si se cancela a medias no sigue ni guarda nada. |
| `tryon/TryOnJobsTest` | Cola del probador: responde al momento y genera en segundo plano (QUEUED → RUNNING con la prenda en curso → DONE); si ya estaba generada no se encola; una prueba nueva cancela la anterior del mismo usuario pero no las de otros, y la posición en la cola es correcta; otro usuario recibe 404 al consultarla o cancelarla; si el servicio cae, FAILED con `tryon.unavailable`; los errores de la petición salen al momento. |
| `shop/ShopScanApiTest` | Una camisa casi igual a una que ya tiene no se recomienda y da 0 outfits nuevos; una camisa blanca cubre un hueco y se puede comprar, dice para qué ocasiones es ideal (como mucho 3) y la respuesta ya no lleva el coste por puesta; una americana no sale como ideal ni como ocasión nueva para clase, viaje, día a día, playa o deporte; descartar borra el escaneo y la foto; sin decir qué prenda es no se analiza. |

### Frontend (`frontend/src/app/`)

| Fichero | Qué cubre |
|---|---|
| `app.spec.ts` | La app se crea y tiene el `router-outlet`. |
| `core/api/garment.api.spec.ts` | `swatchOf`: muestra de color con 0, 1 o varios colores. |
| `core/http/auth.interceptor.spec.ts` | Sin sesión no añade cabecera; con sesión añade el Bearer. |
| `core/http/problem.spec.ts` | `messageKeyOf`: clave de la API, sin conexión, errores propios del navegador y genérico (nunca mensajes técnicos). |
| `shared/garment/garment-thumb.spec.ts` | Miniatura de prenda: elige la silueta por tipo (vaqueros, tacones…) y, si el tipo es nuevo, por el hueco (calzado → zapatilla) o una genérica; sin foto pinta la silueta con el color de la prenda; con foto enseña la foto. |
| `features/home/today-look.spec.ts` | Look del día (estilo revista): 3 láminas por fila y, con 4 prendas o con vestido + calzado, 2 por fila para que no queden pequeñas; cada lámina con un fondo suave distinto; la cabecera lleva el número del día. |
| `core/tryon/tryon-jobs.spec.ts` | Prueba del probador en segundo plano: consulta el estado cada 1,5 s hasta que está lista y calcula el progreso (prendas + pasos); se retoma al recargar la página; si el servidor ya no la conoce (404), la olvida; cancelar avisa al servidor y deja de consultar. |
| `core/api/me.api.spec.ts` | `blobErrorToJson`: un error que llega como Blob (exportación) se convierte para leer su `messageKey`; si no es JSON o no es Blob, se deja igual. |

### Comprobado a mano en el navegador (sin test automático)

- Sesión anterior (octubre de 2026): armario con foto, outfits, «¿Qué me falta?», modo tienda, registro y perfil, con la cuenta demo.
- 16/11/2026 (probado por el usuario): recuperar la contraseña con el enlace del log, pedir la baja y cancelarla, y descargar el ZIP de datos.
- 14/12/2026: probador de extremo a extremo (login demo → `POST /api/v1/tryon` → `tryon-service` en la GPU): Lucía con la
  camisa del usuario, 53 s, y el resultado queda en caché en `users/{id}/tryon/`.
- 14/12/2026: quitar el fondo con el servicio real (ISNet por CPU, ~1 s; ~2,3 s contando el backend) a los vaqueros
  sobre la cama y a la camisa: recortes limpios. Probador de extremo a extremo con las dos prendas recortadas: correcto.
- 14/12/2026: probador en segundo plano de extremo a extremo (Amara con 3 prendas): `POST` responde 202 en 0,4 s, el
  estado enseña la prenda y el paso reales (1/3 … 3/3, pasos 0-20) y el armario sigue respondiendo en <0,5 s mientras genera.
- 14/12/2026 (fallo encontrado por el usuario y corregido): un polo de manga corta fotografiado en plano salía como chaqueta
  de manga larga con cremallera entera. Causa: la casilla «fotos en plano» estaba desmarcada y en ese modo FASHN busca la
  prenda sobre un cuerpo; al no haberlo, se la inventa. Ahora el servicio lo detecta solo con DWPose (persona: cara ≥ 0,94
  y 17-18 puntos; prenda sola: cara ≤ 0,33 y ≤ 9 puntos) y se quita la casilla. Repetido en la app: polo correcto.
  Comparado también camisa y vaqueros en los dos modos: sin persona, «en plano» nunca es peor que el modo normal.
- 14/12/2026: fuerza de guía (guidance) 1,5 / 2 / 2,5 / 3 con polo, camisa, vaqueros y camiseta con logo: la forma de
  la prenda no cambia y con valores altos los colores se oscurecen (el polo azul marino sale negro). Se queda en 1,5.
- 14/12/2026 (probado por el usuario): pantalla «Probador» con la camisa y unos vaqueros subidos por el usuario: «funciona bastante bien».
- 17/12/2026: Inicio rediseñado como «tu día» (captura en móvil a 390 px con la cuenta demo): outfit de hoy en grande
  sin nota ni desglose, «Me lo pongo» / «Otro», «Dale una vuelta» con la americana sin estrenar y los accesos. Con 6
  prendas solo sale una combinación casual: «Otro» avisa de que no hay más en vez de repetir la misma sin decir nada.
- 17/12/2026 (fallo encontrado por el usuario y corregido): el blazer de la cuenta demo no salía nunca. Causa: el análisis
  de la foto le puso formalidad 5 y ninguna ocasión de 2-4 lo admitía. Ahora el abrigo admite un punto por encima: sale
  en «Trabajo casual», «Cita» y «Oficina» (blazer + polo + vaqueros o pantalón de vestir + zapatillas).
- 17/12/2026 (fallo encontrado por el usuario y corregido): en Outfits, la fila de ocasiones se cortaba en seco por la
  derecha en pantallas anchas («Boda (inv…»). Ahora, a partir de 600 px, las ocasiones ocupan varias líneas; en móvil se
  sigue desplazando con el dedo, con los bordes difuminados y la ocasión elegida centrada. Capturas a 1400 y 390 px.
- 17/12/2026 (fallo encontrado por el usuario y corregido): en el modo tienda, la misma foto del polo que ya estaba en el
  armario salía como compra aconsejable con 5 outfits nuevos y «cubre un básico (polo marino)». Causa: solo se comparaba el
  color principal y el análisis de las dos fotos invirtió el orden (negro 53/marino 47 frente a marino 54/negro 46). Ahora
  se compara la mezcla completa. Repetido con la misma foto: «Mejor no», 0 outfits nuevos, «Ya tienes una casi igual»;
  y «¿Qué me falta?» ya no propone el polo marino. (El escaneo de prueba se borró después.)
- 17/12/2026: modo tienda sin la cifra de coste por puesta (petición del usuario: no le servía). Se sigue calculando por
  dentro y se cuenta con palabras. Después, a petición del usuario (una americana salía «para clase y viaje» y «combina
  con 6 de tus 7» no decía nada), se sustituye por «Ideal para» (máx. 3 ocasiones de su formalidad) y «Ocasiones nuevas»
  (para las que hoy no tiene con qué vestirse). Repetido con su foto de la americana: «Ideal para: Oficina, Entrevista de
  trabajo, Boda (invitado)». Escaneo temporal borrado después. Los escaneos antiguos enseñan los motivos sin importe.
  Falta ver en pantalla el recuadro «Ahora no tienes con qué ir a…» (con el armario demo no sale ninguna ocasión nueva).
- 17/12/2026: nuevo diseño del look del día en Inicio, tras tres intentos que no gustaron al usuario (bloque morado,
  collage con la prenda principal gigante y un «flat lay» que en pantallas anchas quedaba enorme y descuadrado). Ahora
  es estilo revista (componente `TodayLook`): cabecera «Outfitario · Edición diaria · Nº 17 · Dic», titular serif
  «El look de hoy», cada prenda recortada en su lámina (mismo tamaño, fondo suave, numerada y con su nombre), el motivo
  como cita y los botones «Me lo pongo» / «Otra idea». En ordenador, doble página (texto a la izquierda, láminas a la
  derecha, de 560 px como mucho); en el móvil, titular, láminas, cita y botones. Capturas a 390 y 1280 px. El estado
  «Apuntado» no se ha visto para no anotar un uso falso.
- 17/12/2026: el resto de Inicio, al mismo estilo que el look del día, porque el usuario veía demasiada diferencia de
  colores. Saludo con titular serif y la fecha en versalitas, rótulos de sección en mayúsculas con línea fina («Dale
  una vuelta», «Te puede interesar»), tarjetas en papel crema o con los mismos fondos suaves que las láminas, avatar y
  botones en tinta oscura, y las cifras del armario como pie de revista (número serif grande y etiqueta). Capturas de
  la página entera a 390 y 1280 px; 22 pruebas del frontend en verde y build sin avisos. No se han visto en pantalla
  el aviso de prendas sin revisar ni el bloque «Empieza por tu armario», porque la cuenta demo no los muestra.
- 16/11/2026 (probado por el usuario): con la baja pendiente la app se queda en el perfil, sin barra de navegación ni formularios de edición; exportar funciona; al cancelar vuelve todo.

---

## 3. ⚠️ Defectos y sospechas detectados, sin corregir (prioridad alta)

- [x] ~~**⚠️ nginx pierde las cabeceras de seguridad en algunas rutas.**~~ **Corregido el 16/11/2026:** la caché se elige con un `map` y ya no hay `add_header` dentro de los `location`. **Falta verificarlo** con `curl -I` en el despliegue Docker (aquí no hay Docker). En `deploy/nginx.conf`, los `location` de
      `ngsw-worker.js` (línea 43) y de los estáticos (línea 46) tienen su propio `add_header`. En nginx, un `add_header`
      dentro de un `location` anula **todas** las del bloque `server`, así que esas respuestas salen sin CSP, HSTS,
      `nosniff`, etc. Arreglo: repetir las cabeceras con un `include` común en cada `location`. Test: `curl -I` a un `.js` en
      el despliegue Docker y comprobar que llevan todas las cabeceras.
- [ ] **⚠️ No hay límite de peticiones (rate limiting)** en `login`, `register`, `forgot-password`, `reset-password` ni
      `verify-email`. El bloqueo de 15 minutos es por cuenta, no por IP: permite probar muchas cuentas distintas y dejar
      bloqueada la cuenta de otra persona a propósito. Propuesta: Bucket4j en el backend o `limit_req` en nginx. Test:
      muchas peticiones seguidas → 429.
- [x] ~~**⚠️ El estado de la cuenta no se comprueba en cada petición.**~~ **Corregido el 16/11/2026:** `config/AccountStatusFilter` consulta el estado en cada petición con token (test: `unaCuentaSuspendidaOBorradaNoPuedeSeguirUsandoUnTokenQueAunNoHaCaducado`). Coste: una consulta por índice único por petición; revisarlo en la prueba de carga. El JWT dura 15 minutos y solo se mira el estado al
      hacer login o refresh. Una cuenta suspendida por el administrador sigue usando la API hasta que caduque el token.
      Decidir si se acepta (y documentarlo) o se comprueba el estado en un filtro. Test: suspender → la siguiente petición
      con el token antiguo da 401/403.
- [x] ~~**⚠️ Una cuenta pendiente de baja puede usar toda la API**~~ **Corregido el 16/11/2026** en el mismo filtro (test: `conLaBajaPendienteSoloSePuedeVerElPerfilExportarYCancelar`). En el frontend, el `Shell` lleva al perfil y oculta la navegación. (subir prendas, generar outfits...). Se permite el login
      para poder cancelar la baja, pero quizá debería limitarse a `GET /me`, `POST /me/cancel-deletion`, `POST /me/export`
      y `logout`. Decidir y probar.
- [x] ~~**⚠️ Error de la exportación en el frontend.**~~ **Corregido el 16/11/2026** con `blobErrorToJson` en `me.api.ts` (test: `me.api.spec.ts`). Con `responseType: 'blob'` el cuerpo del error es un Blob, así que
      `messageKeyOf` muestra siempre el error genérico. Leer el Blob como JSON antes de traducirlo.
- [x] ~~**⚠️ Las cuentas en `PENDING_VERIFICATION` no se borran nunca.**~~ **Corregido el 16/11/2026:** la limpieza nocturna las borra a los 7 días (test: `unaCuentaSinVerificarSeBorraALos7DiasYElEmailQuedaLibre`). Si alguien se registra y no verifica, el email
      queda ocupado para siempre. Añadir una limpieza (p. ej. a los 7 días) con su test.
- [ ] **⚠️ El borrado de ficheros tras la baja no está probado.** `AccountDeletionService.purge` borra
      `users/{publicId}/` en `afterCommit` y los tests no lo ejecutan. Hace falta un test sin `@Transactional` (o con
      `TestTransaction.flagForCommit()`) que compruebe que la carpeta desaparece.
- [ ] **⚠️ La tarea de bajas no reintenta el borrado de ficheros.** Si `deletePrefix` falla después del commit, las fotos
      quedan huérfanas sin rastro en la BD. Registrar el fallo y añadir un barrido de carpetas huérfanas.
- [ ] **⚠️ La documentación difiere de lo implementado:** la exportación es síncrona (el diseño decía 202 + consulta de
      estado) y la baja se cancela iniciando sesión (el CU-04 decía con un enlace del email). Actualizar la memoria Word.
- [ ] **⚠️ La ruta `/admin`** abre la pantalla del armario como marcador de posición. Revisar cuando exista el panel.
- [ ] **⚠️ `en.json` está casi vacío** (2 claves). Con el idioma en inglés se verían las claves sin traducir.

---

## 4. Seguridad: pendiente de probar

Referencia: OWASP ASVS nivel 2 y OWASP API Security Top 10. Cada punto debe acabar en un test automático o, si no es
posible, en una comprobación manual documentada aquí con la fecha.

### Autenticación y sesiones
- [ ] `POST /auth/refresh`: rota el token (el antiguo deja de valer) y **la reutilización de un token ya rotado revoca
      toda la familia** (detección de robo). Sin ningún test ahora mismo.
- [ ] `POST /auth/logout`: revoca el refresh token y borra la cookie (`Max-Age=0`).
- [ ] Cookie `outfitario_rt`: `HttpOnly`, `Secure`, `SameSite=Strict`, `Path=/api/v1/auth`.
- [ ] `checkOrigin`: refresh y logout con un `Origin` no permitido → 403.
- [ ] Bloqueo tras 5 intentos fallidos: el sexto intento, incluso con la contraseña buena, da 429 durante 15 minutos.
- [ ] Login de una cuenta `SUSPENDED` o `PENDING_VERIFICATION` → mismo 401 que una contraseña errónea.
- [ ] Peticiones a `AccountStatusFilter` sin token o con rutas públicas no hacen consulta a la BD (rendimiento).
- [ ] JWT: caducado → 401; firma alterada → 401; `alg: none` → 401; token firmado con otra clave → 401; sin claim
      `roles` → no da permisos de admin.
- [ ] Cambio y restablecimiento de contraseña: las sesiones de otros dispositivos dejan de poder renovar.
- [ ] Token de restablecimiento caducado (más de 1 hora) → 422 (usar un `Clock` fijo en el test).
- [ ] Token de verificación de email usado para restablecer la contraseña (otro `purpose`) → 422.
- [ ] Enumeración de cuentas por tiempo de respuesta en `login` y `forgot-password` (medir que no hay una diferencia clara).

### Autorización (cada usuario solo ve lo suyo, RN-15)
- [ ] Hay pruebas de 404 entre usuarios en prendas y outfits. **Faltan:** escaneos de tienda (`/shop-scans/{id}`,
      `purchase`, `delete`), huecos (`/insights/gaps/{code}/dismiss`), `PATCH /garments/{id}`, `POST /garments/{id}/worn`,
      `PATCH` y `DELETE /outfits/{id}`, y generar outfits fijando una prenda de otro usuario.
- [ ] `/media`: una URL firmada para la foto de A no sirve para la de B, ni cambiando la clave en la URL.
- [ ] `/api/v1/admin/**` con un usuario normal → 403 (cuando existan endpoints de admin).
- [ ] El administrador nunca puede ver fotos de usuarios (RN-15).
- [ ] Asignación masiva: enviar `status`, `userId`, `roles`, `id`, `timesWorn`... en los JSON de `PATCH` no cambia nada
      que no se deba.

### Entrada de datos
- [ ] Inyección SQL: hay consultas con `JdbcTemplate` (MeService, InsightsService, DataExportService, GdprRequests,
      ShopScanService...). Revisar que **todas** usan parámetros `?` y nunca concatenan datos del usuario. Probar con
      payloads tipo `' OR 1=1 --` en filtros y búsquedas.
- [ ] Validación: cadenas enormes, emojis, caracteres de control, números negativos (precios), fechas absurdas,
      códigos de enum inventados → 400/422 limpio, nunca 500.
- [ ] Subida de ficheros: más de 10 MB → 413; SVG con script; PNG con *polyglot* HTML; imagen gigante en píxeles
      (*decompression bomb*); extensión que no coincide con el contenido.
- [ ] XSS almacenado: nombre de prenda o nombre visible con `<script>`. Angular escapa por defecto; comprobar que no se
      usa `innerHTML` ni `bypassSecurityTrust*` en ningún sitio.
- [ ] Respuestas de error: nunca devuelven trazas, SQL ni rutas internas (`include-stacktrace: never` ya está; probar un 500 forzado).

### Infraestructura y configuración
- [ ] Cabeceras de seguridad en la respuesta real de nginx (ver ⚠️ de la sección 3).
- [ ] CORS: un origen no permitido no recibe `Access-Control-Allow-Origin`.
- [ ] Perfil `prod`: Swagger y `/v3/api-docs` desactivados (404); actuator solo expone `health` e `info`.
- [ ] Ningún secreto en el repositorio (`git log -p | grep` de claves; `.env` ignorado, ya comprobado).
- [ ] `JWT_SECRET` de menos de 32 bytes → la app no arranca (el código ya lo exige; falta un test).
- [ ] Conexión a la BD con `sslMode=REQUIRED` en producción.
- [ ] El usuario `outfitario_app` de MySQL no tiene permisos de DDL ni sobre otras bases de datos.
- [ ] Auditoría de dependencias: `mvnw dependency-check:check` (OWASP) y `npm audit --omit=dev` sin vulnerabilidades altas.
      (17/11/2026: `npm install` avisa de 6 vulnerabilidades, 4 altas, sin revisar si afectan a producción o solo a desarrollo.)
- [ ] Escaneo dinámico con OWASP ZAP (*baseline* y luego *full*) contra el despliegue Docker.

### Privacidad (RGPD)
- [ ] La exportación contiene **todas** las tablas con datos del usuario. Si se añade una tabla nueva con `user_id`,
      añadirla a `DataExportService.sections()`. Test sugerido: comparar con `information_schema` las tablas que tienen
      columna `user_id` y comprobar que todas aparecen en la exportación.
- [ ] La exportación incluye las fotos (el test actual usa la demo, que puede no tener ninguna con fichero real).
- [ ] Tras el borrado definitivo no queda ninguna fila con el `user_id` en ninguna tabla (comprobar con `information_schema`).
- [ ] RN-13: retirar el consentimiento de fotos corporales borra esas fotos (cuando el probador use fotos reales del usuario;
      el prototipo solo usa modelos generados por IA). Antes de usar fotos reales: consentimiento explícito y aviso legal.
- [ ] La exportación de datos no incluye todavía los resultados del probador (`users/{id}/tryon/`); sí se borran con la cuenta.
- [ ] Retirar el consentimiento `PERSONALIZATION` deja de aprender de las valoraciones.
- [ ] Los emails del log están enmascarados (`LoggingMailSender.mask`); falta un test unitario.

---

## 5. Funcionalidad: pendiente de probar

### Backend
- [ ] **Tareas programadas** (`MaintenanceJobs`): `nightlyCleanup` (borradores de 7 días, sugerencias de 24 horas,
      escaneos caducados con su foto), `purgeDeletedAccounts` (incluido que un fallo en una cuenta no frene a las demás)
      y `weeklyTokenCleanup`. Ninguna tiene test directo. Usar un `Clock` fijo.
- [ ] `ManualGarmentAnalyzer` y `ClaudeGarmentAnalyzer`: el de Claude con un cliente simulado (respuesta válida,
      inválida, *timeout*, valores fuera del catálogo).
- [ ] `CatalogController`: todos los catálogos responden sin sesión y con el formato esperado.
- [ ] Filtros y paginación del armario (`?status=`, categoría, color, temporada, páginas fuera de rango).
- [ ] Archivar una prenda (RN-17: conserva el historial pero no se propone).
- [ ] RN-03: las prendas en lavadora, archivadas o candidatas nunca aparecen en los outfits.
- [ ] RN-06: como máximo 3 colores no neutros por outfit.
- [ ] Reglas de estilismo (`FashionRules`): las tablas de combinaciones imposibles, clásicas y desaconsejadas
      cubren las categorías del catálogo actual; si se añaden categorías nuevas hay que darlas de alta ahí.
      Falta revisar con outfits reales que no descartan combinaciones válidas (sobre todo en moda femenina).
- [ ] Armonía de color: los umbrales nuevos (superficie por hueco, croma, claridad L*, CIEDE2000 «casi iguales»)
      están calibrados con los colores del catálogo; falta comprobar con outfits reales que el orden de las
      sugerencias tiene sentido y que el motor no se ha vuelto más lento (las conversiones se cachean).
- [ ] RN-18: la candidata comprada pasa a `ACTIVE` con origen `SHOP_SCAN` y conserva el precio.
- [ ] Zona horaria: «hoy» se calcula en Europe/Madrid (probar a las 00:30 de Madrid, que en UTC aún es ayer).
- [ ] Concurrencia: dos peticiones simultáneas de «me lo pongo» o de compra del mismo escaneo.
- [ ] Funcionalidades F1 aún sin implementar, que necesitarán sus tests: onboarding, outfit manual,
      estadísticas, panel de administración, planes y límites, feature flags, plazos de solicitudes RGPD.

### Frontend (ninguna pantalla tiene test todavía)
- [ ] Inicio: «Otro» pasa a la siguiente idea y manda SKIP; al acabar la tanda pide otra; «Me lo pongo» manda WEAR;
      «Dale una vuelta» elige la prenda principal más olvidada (≥ 21 días) o una sin estrenar, fuera del outfit de hoy.
- [ ] `AuthStore`: login, refresh fallido que limpia la sesión, logout con `queryParams`, lectura de roles del JWT.
- [ ] `authGuard` y `adminGuard`.
- [ ] Interceptor: ante un 401 intenta un refresh y repite la petición una sola vez.
- [ ] Pantallas, una por una: login (incluido el aviso `?baja=`), registro, verificar email, olvidé mi contraseña,
      restablecer, inicio, armario, ficha de prenda, formulario de prenda, outfits, tienda, «¿Qué me falta?», perfil
      (exportar, baja y cancelación), textos legales y aviso de baja en el `Shell`.
- [ ] `compressImage`: reduce la foto y quita metadatos en el navegador.
- [ ] PWA: se instala, el *service worker* no cachea respuestas de `/api`, funciona sin conexión lo que deba.

### Quitar el fondo (`BackgroundRemover`, `/cutout` de `tryon-service`)
- [ ] Los tests de integración desactivan el recorte (`src/test/resources/config/application.yml`): solo
      `GarmentCutoutTest` lo prueba, con el servicio simulado. Falta un test de `BackgroundRemover` contra un servidor
      HTTP simulado (timeout, 422, respuesta vacía) y de `ImageProcessor.cutoutThumbnail` (prenda muy alargada o diminuta).
- [ ] Revisar a ojo el recorte con fotos difíciles: prenda sobre suelo con dibujo, colgada en una percha, con otra
      ropa al lado, prenda del mismo color que el fondo, y prendas con agujeros (encaje, rejilla).
- [ ] Los colores de una prenda nueva salen del recorte; al quitar el fondo a una prenda ya guardada **no** se
      recalculan (el usuario puede haberlos corregido).
- [ ] Al volver a la foto original se borran `cutout.png` y `thumbnail-cutout.jpg` (después del commit; no se prueba,
      como el resto de `afterCommit`). El `thumbnail.jpg` original se queda siempre en el almacenamiento.
- [ ] Rendimiento: el recorte se hace dentro de la petición de subida (+1-3 s; ahora por GPU). Con el servicio apagado, la subida
      espera como mucho 2 s de conexión.
- [ ] Pantalla: botones «✂ Quitar el fondo» y «Usar la foto original» de la ficha de prenda, sin test.

### Probador virtual (prototipo, `tryon/` + `tryon-service/`)
- [ ] Detección automática del tipo de foto (`detect_photo_type` en `server.py`): probada con 6 fotos de prendas y 4 de
      personas. Falta probar con fotos de la prenda puesta pero sin cara (selfie en el espejo, foto del cuerpo
      recortada), que hoy se tratarían como prenda sola.
- [ ] Cola en memoria (`TryOnJobs`): si se reinicia el backend se pierden las pruebas en marcha (la web las olvida al
      recibir 404). Para producción: cola persistente y un trabajador aparte con la GPU.
- [ ] Cancelar una prueba que ya se está generando termina la prenda en curso (no se puede cortar a medias).
- [ ] El aviso global (`TryOnIndicator`) y la pantalla del probador no tienen test de componente.
- [ ] onnxruntime-gpu tiene que ser para CUDA 12 (1.23.2): con la 1.32 (CUDA 13) DWPose iba por CPU y cada prenda
      tardaba ~15 s más. Comprobado el 14/12/2026: DWPose 2,8 s → 0,03 s por imagen; prenda de nuevo en ~35 s.
- [ ] `TryOnController`: test de API (sin sesión 401, modelo inválido 400, más de 3 prendas 400, prenda de otro usuario
      no se usa, servicio caído → 503 `tryon.unavailable`). La imagen de los modelos es pública: comprobar que solo
      acepta ids `[a-z0-9_-]`.
- [ ] `TryOnClient` contra un servidor simulado (timeout de 5 min, error 500 del servicio).
- [ ] Pantalla `tryon-page.ts`: sin test (lista solo prendas con foto, máximo 3, cancelar, libera las URL de los blobs).
- [ ] Licencias: FASHN VTON (Apache-2.0), DWPose (Apache-2.0) y SDXL (OpenRAIL++-M) revisadas; **falta revisar la del
      FASHN Human Parser** antes de cualquier uso comercial.
- [ ] Rendimiento: ~35 s por prenda en la RTX 4060 del portátil con 20 pasos (`outfitario.tryon.steps`; antes 30 pasos y
      ~52 s). Comparado a ojo el 14/12/2026 con una camisa blanca y una camiseta con logo: 15 pasos ≈ 30; con 10 (~18 s)
      la tela y los bordes se ablandan un poco. Falta probarlo con estampados finos (rayas, cuadros).
      La petición se queda bloqueada todo ese tiempo; para
      producción hace falta GPU de servidor y trabajos asíncronos (cola + consulta del estado). DWPose va por CPU
      (onnxruntime no encuentra cuDNN 9).
- [ ] No se puede añadir foto a una prenda ya creada. (Las 19 prendas de ejemplo sin foto que `V100__demo_data.sql`
      mete en la cuenta demo se borraron de la BD local el 15/12/2026, a petición del usuario, con sus outfits y usos;
      en una BD nueva de desarrollo vuelven a crearse.)
- [ ] La pantalla «¿Qué me falta?» (outfits con el básico, borde de «No la tienes») no tiene test de componente.
- [ ] Las fotos de los básicos están atadas a la lista de `essential_items` (V2__seed_catalogs.sql): si se añade un
      básico nuevo hay que generar su foto (`gen_basics.py --only CODE`); mientras tanto sale su silueta. No hay test que
      compruebe que cada básico tiene foto, ni test de componente de la pantalla.
- [ ] Las fotos de modelos (`tryon-service/models/*.png`) pesan ~1 MB cada una: pasarlas a JPG/WebP.
- [ ] `frontend/public/laboratorio/` tiene fotos reales del usuario (pruebas antiguas): está en `.gitignore`, pero
      **`ng build` las copia a `dist`**, así que hay que borrarla (o moverla) antes de construir para producción.

### Extremo a extremo (Playwright, contra el backend real)
- [ ] Registro → verificar email (leyendo el enlace del log) → login → onboarding.
- [ ] Subir una prenda con foto → confirmarla → aparece en el armario.
- [ ] Generar outfits → me gusta → me lo pongo → aparece en guardados.
- [ ] Modo tienda → «la he comprado» → la prenda está en el armario.
- [ ] Olvidé mi contraseña → enlace → contraseña nueva → login.
- [ ] Exportar datos → se descarga un ZIP válido.
- [ ] Pedir la baja → aviso en el login → entrar → cancelar la baja.
- [ ] Recargar la página mantiene la sesión (refresh con la cookie) y cerrar sesión la termina.

### Calidad no funcional
- [ ] Rendimiento (RNF-01): prueba de carga con k6 o JMeter, 50 usuarios, p95 < 300 ms sin IA.
- [ ] Consultas N+1: activar el log de SQL en el armario y en la generación de outfits.
- [ ] Accesibilidad: axe o Lighthouse en cada pantalla (contraste, etiquetas, foco, lector de pantalla).
- [ ] Móvil: pantallas de 360 px de ancho sin scroll horizontal.
- [ ] Navegadores: Chrome, Firefox, Safari iOS y Chrome Android.
- [ ] Despliegue: `docker compose up` desde cero crea la BD, arranca y pasa un *smoke test*.

---

## 6. Antes de la entrega: comprobación final

- [ ] Todos los `[ ]` de las secciones 3 a 5 resueltos o justificados por escrito.
- [ ] `mvnw.cmd test` y `ng test` en verde, en local y en GitHub Actions.
- [ ] Cobertura medida (JaCoCo en el backend y `--coverage` en Vitest) y apuntada aquí.
- [ ] ZAP sin alertas altas ni medias.
- [ ] `npm audit` y OWASP Dependency-Check sin vulnerabilidades altas.
- [ ] La memoria Word actualizada con los resultados de las pruebas (capítulo 11).
