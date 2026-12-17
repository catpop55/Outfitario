<p align="center"><img src="diagramas/logo-outfitario.png" width="420"></p>

# Documentación técnica y funcional del proyecto

**Armario inteligente y estilista personal con inteligencia artificial**

| | |
|---|---|
| **Proyecto** | Outfitario |
| **Alumno** | Catalin Mihai Pop Petrovan |
| **Ciclo formativo** | 2.º Desarrollo de Aplicaciones Web (DAW) |
| **Módulos** | Desarrollo Web en Entorno Servidor · Proyecto Intermodular |
| **Centro** | IES Luis Simarro |
| **Profesor** | Marc Semper Lloret |
| **Curso académico** | 2026-2027 · primer trimestre |
| **Tecnologías** | Java 25 · Spring Boot 4.1 · MySQL · Angular 22 (PWA) |

*Octubre de 2026 · Versión 1.0*

**Control del documento**

| Versión | Fecha | Autor | Cambios |
|---|---|---|---|
| 1.0 | 12/10/2026 | Catalin Mihai Pop Petrovan | Primera versión: análisis, diseño completo, base de datos, arquitectura, seguridad, marco legal, planificación y modelo de negocio. Incluye un esqueleto de backend y frontend verificado. |
| 1.1 | — | — | Reservado: actualización tras la implementación (capturas reales, resultados de las pruebas, conclusiones). |

**Cómo leer este documento**

- Los capítulos 1 a 3 explican **qué** es Outfitario y **para quién**: idea, mercado y requisitos.
- Los capítulos 4 a 8 explican **cómo** se construye: arquitectura, base de datos, backend, motor de recomendación y frontend.
- Los capítulos 9 y 10 cubren la **seguridad** y el **marco legal**, imprescindibles en una app que trata fotos de personas.
- Los capítulos 11 a 16 tratan las pruebas, el despliegue, la planificación, los costes, el modelo de negocio y las mejoras futuras.
- Los capítulos 17 a 20 son las guías de instalación y de uso, las conclusiones y las fuentes. Los anexos recogen los scripts y otros materiales de apoyo.
- Cada tabla de la base de datos y cada endpoint de la API están descritos uno a uno. El código que aparece en el documento está **compilado y probado** contra MySQL 9.1, Spring Boot 4.1.1 y Angular 22.2.
- Las marcas **[F1]**, **[F2]** y **[F3]** indican la fase en la que se implementa cada elemento: F1 = versión del curso (MVP), F2 = versión 1.5, F3 = versión 2.0 o posterior.

> El índice completo está en la versión Word del documento.


# 1. Introducción


## 1.1 Resumen del proyecto

**Outfitario** es una aplicación web progresiva (PWA) de moda, para hombres y mujeres mayores de 18 años, que convierte el armario del usuario en un **armario digital** y actúa como su **estilista personal**. A partir de fotografías de las prendas, identifica su tipo, colores, estampado, estilo y formalidad, las guarda en una base de datos y propone **outfits completos**: parte de arriba, parte de abajo, calzado, capa de abrigo y complementos. Esos outfits se adaptan a la ocasión, a la temporada o al tiempo previsto y a los gustos de cada persona.

Cada vez que el usuario acepta, rechaza o se pone un outfit, Outfitario **aprende** y ajusta sus preferencias. Además, detecta **qué prendas faltan** en el armario para multiplicar las combinaciones posibles. En el **modo tienda**, basta con hacer una foto a una prenda para saber, antes de comprarla, con qué combina, cuántos outfits nuevos permitiría y si se parece demasiado a algo que ya se tiene. Un **avatar 2D** enseña cómo queda cada conjunto. Como función de pago, un **probador virtual** con IA generativa lo muestra sobre una foto real del usuario.

Técnicamente, Outfitario se compone de una **API REST** en Java 25 con Spring Boot 4.1, protegida con JWT; una base de datos **MySQL** gestionada con phpMyAdmin (WampServer en desarrollo); y un frontend **Angular 22** instalable en el móvil. La inteligencia artificial se conecta mediante interfaces intercambiables. Así, la aplicación funciona **gratis** en clase (formulario asistido + detección de color local) y puede activar servicios de IA de pago cuando salga al mercado, sin reescribir código.


## 1.2 Abstract

*Outfitario is a progressive web app (PWA) that turns the user's wardrobe into a digital closet and works as a personal stylist for adults. From photos of each garment it identifies category, colours, pattern, style and formality, stores them in a MySQL database and generates complete outfits (top, bottom, footwear, outer layer and accessories) for each occasion, season or weather forecast. Every like, dislike or "wear" updates a lightweight preference model, so recommendations become more personal over time. Outfitario also detects which missing items would unlock the most new outfits and, in shop mode, evaluates a garment before buying it. The system is built with Java 25 and Spring Boot 4.1 (JWT-secured REST API), MySQL and Angular 22, follows privacy-by-design principles under the EU GDPR and the EU AI Act, and is designed to evolve into a commercial freemium product.*


## 1.3 Motivación y justificación


### El problema

Elegir qué ponerse es una decisión diaria que genera dudas y pérdida de tiempo. Es habitual tener el armario lleno y la sensación de «no tener nada que ponerse»: muchas prendas apenas se usan porque no se sabe con qué combinarlas, y otras se compran por impulso y acaban duplicando lo que ya había. Esto tiene un coste económico para la persona y un coste ambiental, porque la industria textil es una de las más contaminantes y alargar la vida útil de la ropa es una de las formas más eficaces de reducir su impacto.


### Por qué este proyecto

- **Motivación personal:** une el interés por la moda con el desarrollo web, y tiene recorrido real como producto.
- **Justificación académica:** cubre todo el temario de Desarrollo Web en Entorno Servidor. Incluye una API REST, persistencia con JPA, seguridad, subida y procesado de ficheros, integración con servicios externos, tareas programadas, pruebas y despliegue. También toca los demás módulos del ciclo (apartado 1.6).
- **Justificación de mercado:** las aplicaciones de armario digital existentes se centran en catalogar la ropa. Outfitario se diferencia por el aprendizaje continuo, por cuantificar qué prendas faltan y por el modo tienda. Además, es un producto pensado en español y con privacidad desde el diseño (capítulo 2).
- **Justificación social:** fomenta usar más lo que ya se tiene y comprar menos y mejor (consumo responsable).


## 1.4 Objetivos


### Objetivo general

Diseñar, desarrollar y desplegar una aplicación web progresiva que digitalice el armario del usuario y le recomiende outfits personalizados. Para ello usará un motor de reglas de estilismo y aprendizaje de preferencias, sobre una arquitectura segura, conforme al RGPD y preparada para evolucionar a producto comercial sin rehacer el sistema.


### Objetivos específicos

| Código | Objetivo | Cómo se comprueba |
|---|---|---|
| OE1 | Armario digital: dar de alta una prenda con una foto y datos sugeridos automáticamente. | Alta completa en menos de 30 segundos en un móvil de gama media. |
| OE2 | Motor de outfits: generar combinaciones válidas por ocasión y temporada. | Al menos 5 outfits válidos en menos de 2 s con un armario de 100 prendas. |
| OE3 | Aprendizaje: las valoraciones del usuario cambian las recomendaciones. | Test automático: tras 10 «no me gusta» sobre un color, ese color baja en el ranking. |
| OE4 | Qué me falta: detectar las prendas que más combinaciones nuevas aportarían. | Lista de las 5 mejores prendas con el número de outfits que desbloquea cada una. |
| OE5 | Modo tienda: valorar una prenda antes de comprarla. | Veredicto razonado en menos de 10 s desde que se hace la foto. |
| OE6 | Seguridad: autenticación robusta y control de acceso por propietario. | JWT y refresh rotatorio probados; sin alertas altas en OWASP ZAP (baseline). |
| OE7 | Privacidad: cumplir el RGPD desde el diseño. | Consentimientos registrados; exportación y borrado de cuenta funcionales y probados. |
| OE8 | Calidad del código. | Cobertura ≥ 70 % en servicios y motor; integración continua en verde. |
| OE9 | Usabilidad y accesibilidad. | PWA instalable; Lighthouse: accesibilidad ≥ 90 en las pantallas principales. |
| OE10 | Entrega profesional. | Demo accesible por URL, repositorio documentado y esta memoria. |


## 1.5 Alcance y fases

El proyecto se diseña completo, como producto real, pero se implementa por fases. La base de datos y la arquitectura ya contemplan todas las fases. Así, añadir una funcionalidad futura significa activar o completar una pieza prevista, no rehacer la aplicación.

| Fase | Cuándo | Contenido |
|---|---|---|
| **F1 · MVP** | Entrega del primer trimestre (diciembre de 2026) | - Registro e inicio de sesión (+18), consentimientos y textos legales<br>• Perfil de estilo, onboarding y avatar 2D configurable<br>• Armario: alta con foto, análisis asistido (gratis) o con IA (opcional), edición, lavandería y archivo<br>• Motor de outfits por ocasión y temporada, valoración y aprendizaje<br>• Qué me falta y modo tienda<br>• Estadísticas básicas, exportar y borrar cuenta<br>• Panel de administración básico (catálogos y funciones)<br>• PWA instalable y textos preparados para traducir |
| **F2 · v1.5** | Primer semestre de 2027 | - Inicio de sesión con Google y calendario de looks<br>• Outfits según el tiempo y recorte automático del fondo<br>• Probador virtual Premium y suscripciones con Stripe<br>• Notificaciones, etiquetas propias e inglés<br>• App Android con Capacitor |
| **F3 · v2.0+** | Según la tracción del producto | - App iOS y compartir looks y comunidad<br>• Afiliación con tiendas y servicios B2B para comercios<br>• Avatar 3D y recomendación con aprendizaje automático colaborativo<br>• Asistente conversacional de estilo |

> **Fuera de alcance (decisiones conscientes)**
> - Vender ropa directamente: Outfitario recomienda, no es una tienda.
> - Reconocimiento facial o identificación de personas en las fotos.
> - Deducir rasgos físicos o sensibles a partir de las fotos (tono de piel, peso, origen...). Lo que se usa para la colorimetría lo declara el propio usuario de forma opcional (capítulo 10).
> - Red social pública en la fase 1.


## 1.6 Relación con los módulos del ciclo

Como Outfitario es también el **Proyecto Intermodular**, la tabla siguiente relaciona cada módulo de 2.º de DAW con la parte del proyecto donde se aplica. Los nombres de los módulos pueden variar según el currículo del centro.

| Módulo | Aplicación en Outfitario | Capítulos |
|---|---|---|
| Desarrollo Web en Entorno Servidor | API REST con Spring Boot, JPA/Hibernate, Flyway, Spring Security con JWT, subida y procesado de imágenes, integración con IA, tareas programadas, pruebas. | 4, 5, 6, 7, 9, 11 |
| Desarrollo Web en Entorno Cliente | Angular 22: componentes standalone, signals, rutas con carga diferida, interceptores, formularios reactivos, cámara, PWA. | 8 |
| Diseño de Interfaces Web | Guía de estilo, bocetos, diseño mobile-first, usabilidad y accesibilidad WCAG 2.2 AA. | 8 |
| Despliegue de Aplicaciones Web | Git y GitHub, integración continua con GitHub Actions, Docker, Nginx, HTTPS, servidor en la nube. | 12, 13 |
| Empresa / Itinerario para la empleabilidad | Análisis de mercado, DAFO, Lean Canvas, costes, monetización y forma jurídica. | 2, 14, 15 |
| Sostenibilidad aplicada | Alargar la vida útil de la ropa: prendas olvidadas, coste por uso, comprar menos y mejor. | 7, 15, 16 |
| Digitalización aplicada | Inteligencia artificial, servicios en la nube y uso responsable de los datos. | 6, 7, 10 |
| Inglés profesional | Resumen en inglés, código y base de datos en inglés, aplicación preparada para traducir. | 1, 5, 8 |


## 1.7 Glosario

| Término | Significado |
|---|---|
| Outfit | Conjunto de prendas que se llevan a la vez: arriba + abajo (o pieza única) + calzado, con capas y complementos opcionales. |
| Hueco (slot) | Posición que ocupa una prenda en el outfit: TOP, MIDLAYER, BOTTOM, ONE_PIECE, OUTERWEAR, FOOTWEAR, BAG, HEADWEAR, ACCESSORY. |
| Fondo de armario | Prendas básicas y versátiles que combinan con casi todo (camisa blanca, vaqueros oscuros...). |
| PWA | Progressive Web App: web que se instala en el móvil, funciona a pantalla completa y puede trabajar sin conexión parcialmente. |
| API REST | Interfaz HTTP que expone recursos (prendas, outfits...) con métodos estándar (GET, POST, PATCH, DELETE) y JSON. |
| JWT | JSON Web Token: credencial firmada que identifica al usuario en cada petición. En Outfitario dura 15 minutos. |
| Refresh token | Credencial de larga duración (30 días) guardada en una cookie HttpOnly, que sirve para obtener nuevos JWT sin volver a escribir la contraseña. |
| ORM / JPA / Hibernate | Técnica y librerías que traducen objetos Java a filas de la base de datos. |
| Flyway | Herramienta de migraciones: crea y actualiza el esquema de la BD con scripts versionados (V1, V2...). |
| MVP | Producto mínimo viable: la primera versión con las funciones esenciales. |
| RGPD / LOPDGDD | Reglamento General de Protección de Datos (UE) y su ley orgánica española de desarrollo. |
| EIPD | Evaluación de impacto relativa a la protección de datos: análisis de riesgos obligatorio para tratamientos de alto riesgo. |
| Reglamento de IA | Reglamento (UE) 2024/1689 (AI Act), que impone obligaciones de transparencia a quien usa IA generativa. |
| Probador virtual | Virtual try-on: IA generativa que dibuja una prenda sobre la foto de una persona. |
| Feature flag | Interruptor guardado en la BD que activa o desactiva una funcionalidad sin desplegar código. |
| Freemium | Modelo de negocio con versión gratuita limitada y versión de pago con más funciones. |
| CI/CD | Integración y despliegue continuos: compilar, probar y publicar automáticamente con cada cambio. |
| IDOR | Vulnerabilidad en la que un usuario accede a datos de otro cambiando un identificador en la URL. |
| CORS | Mecanismo del navegador que decide qué webs pueden llamar a la API. |
| BCrypt | Algoritmo de hash lento y con sal, diseñado para guardar contraseñas. |
| UUID | Identificador universal aleatorio de 128 bits. Se usa como identificador público para no revelar los ID internos. |
| Colorimetría | Estudio de qué colores favorecen a cada persona según su subtono de piel (cálido, frío o neutro). |
| MMR | Maximal Marginal Relevance: técnica para que una lista de recomendaciones sea variada y no repita lo mismo. |


# 2. Análisis de mercado y propuesta de valor


## 2.1 Problema y oportunidad

El mercado de la moda online en España está muy maduro y el móvil ya es el canal principal para descubrir y comprar ropa. Sin embargo, casi toda la tecnología del sector está pensada para **vender más prendas**, no para **aprovechar mejor las que ya se tienen**. Esa es la oportunidad de Outfitario: un asistente que está del lado del usuario, que ahorra tiempo cada mañana y dinero en cada compra, y que encaja con la creciente preocupación por el consumo responsable.


## 2.2 Público objetivo

| Segmento | Descripción | Necesidad principal |
|---|---|---|
| Primario | Personas de 18 a 35 años, activas en redes sociales, interesadas en la moda y con presupuesto medio o ajustado. | Vestir bien cada día sin comprar más; inspiración rápida. |
| Secundario | Profesionales de 25 a 50 años con poco tiempo y varios códigos de vestimenta (oficina, eventos, viajes). | Resolver «qué me pongo» para cada ocasión en segundos. |
| Terciario | Personas comprometidas con la moda sostenible y el armario cápsula. | Usar más lo que tienen, medir el coste por uso y comprar con criterio. |


### Perfiles tipo (buyer personas)

|  | Lucía · 22 años | Javier · 34 años | Marta · 45 años |
|---|---|---|---|
| Situación | Estudiante universitaria. Comparte piso, presupuesto ajustado. | Consultor. Viaja a menudo, reuniones con clientes. | Profesora. Armario grande acumulado durante años. |
| Frustración | Compra en rebajas cosas que luego no combina con nada. | Pierde tiempo cada mañana y duda en los eventos. | Siente que usa siempre lo mismo; le preocupa el impacto de la moda. |
| Cómo le ayuda Outfitario | Modo tienda: antes de pagar sabe si la prenda combina y si ya tiene algo parecido. | Outfits por ocasión y tiempo; qué le falta para completar los looks de trabajo. | Prendas olvidadas, estadísticas de uso y coste por uso. |
| Disposición a pagar | Baja: usa la versión gratuita. | Alta: Premium por el probador y sin límites. | Media: Premium anual si ve resultados. |


## 2.3 Competencia

Existen varias aplicaciones de «armario digital». La tabla resume su enfoque según la información pública disponible. Es una referencia orientativa: estas apps cambian a menudo sus funciones y precios, así que conviene revisarlas antes de la presentación.

| Aplicación | Enfoque | Qué hace bien | Hueco que deja a Outfitario |
|---|---|---|---|
| Acloset | Armario digital con IA y recorte de fondo; combinaciones por ocasión. | Catalogación rápida y comunidad. | No cuantifica qué comprar ni evalúa compras en tienda. |
| Whering | Armario digital y planificador de looks. | Interfaz cuidada, enfoque en sostenibilidad. | Recomendación poco personalizada y en inglés. |
| Indyx | Armario digital con estilistas humanos de pago. | Asesoría profesional real. | El servicio humano es caro y no escala. |
| Stylebook | Catálogo manual del armario (iOS). | Muy completa para usuarios avanzados. | Requiere mucho trabajo manual; sin IA. |
| Cladwell | Sugerencias diarias con suscripción. | Hábito diario y armario cápsula. | Sin prueba gratuita amplia; no en español. |
| Alta Daily | Estilista con IA, avatar y viajes. | Experiencia moderna con avatar. | Mercado anglosajón; dudas de privacidad al usar fotos. |


### Elementos diferenciadores de Outfitario

1. **Aprendizaje explicable:** cada outfit lleva sus motivos («azul + beige: armonía análoga»), y el usuario ve cómo sus valoraciones cambian las propuestas.
2. **Qué me falta, cuantificado:** no dice solo «compra una camisa blanca», sino «una camisa blanca te daría 14 outfits nuevos».
3. **Modo tienda con veredicto:** compatibilidad, outfits nuevos, prendas parecidas que ya tienes y coste por uso estimado.
4. **Funciona gratis y sin IA de pago:** el motor es propio. La IA mejora la experiencia, pero no es imprescindible.
5. **Privacidad como argumento de venta:** servidores en la UE, fotos privadas, sin venta de datos y borrado real de la cuenta.
6. **Pensada en español** y para el mercado europeo (normativa de consumo, IVA, idioma).


## 2.4 Propuesta de valor

> **«Vístete mejor con lo que ya tienes»**
> Para quien quiere ir bien vestido sin dedicarle tiempo ni dinero de más, Outfitario es el estilista de bolsillo que conoce tu armario, aprende tus gustos y te dice qué ponerte hoy y qué merece la pena comprar.

| Trabajo del usuario | Frustración que elimina | Beneficio que aporta |
|---|---|---|
| Elegir la ropa del día | Indecisión y pérdida de tiempo | Outfit del día en un toque, adaptado al tiempo |
| Vestir adecuadamente para un evento | Inseguridad y compras de última hora | Propuestas según el código de vestimenta |
| Comprar ropa | Compras repetidas o que no combinan | Veredicto antes de pagar y lista de prendas con más impacto |
| Cuidar el presupuesto y el planeta | Prendas olvidadas en el armario | Prendas olvidadas, estadísticas y coste por uso |


## 2.5 Análisis DAFO

| Factores internos |  |
|---|---|
| **Fortalezas**<br>• Motor propio que funciona sin coste de IA<br>• Modo tienda y «qué me falta» cuantificados<br>• Privacidad y cumplimiento legal desde el diseño<br>• Arquitectura modular y escalable<br>• Coste de infraestructura muy bajo al inicio | **Debilidades**<br>• Proyecto individual con tiempo limitado<br>• Digitalizar el armario exige esfuerzo inicial al usuario<br>• Sin marca ni comunidad al arrancar<br>• La calidad del probador depende de proveedores externos |

| Factores externos |  |
|---|---|
| **Oportunidades**<br>• Interés creciente por la moda sostenible y el consumo responsable<br>• La IA de visión es cada vez más barata y precisa<br>• Pocas alternativas pensadas en español<br>• Programas de afiliación de tiendas de moda<br>• Posibles colaboraciones con tiendas pequeñas (B2B) | **Amenazas**<br>• Grandes marcas o tiendas lanzando sus propios asistentes<br>• Cambios de precio o de condiciones de los proveedores de IA<br>• Normativa exigente (RGPD, Reglamento de IA, consumo)<br>• Desconfianza de los usuarios a subir fotos personales |


## 2.6 Lean Canvas

| Bloque | Contenido |
|---|---|
| 1. Problema | No saber qué ponerse; prendas sin usar; compras que no combinan con nada. |
| 2. Segmentos de clientes | Personas de 18 a 35 años interesadas en la moda (primario); profesionales con poco tiempo (secundario). Primeros usuarios: estudiantes universitarios y FP. |
| 3. Propuesta de valor única | Vístete mejor con lo que ya tienes: outfits que aprenden de ti, qué comprar y cuándo no comprar. |
| 4. Solución | Armario digital por fotos, motor de outfits con aprendizaje, qué me falta, modo tienda y probador virtual. |
| 5. Canales | Redes sociales (TikTok, Instagram), creadores de contenido de moda, universidades, boca a boca, tiendas de apps (fase 2). |
| 6. Fuentes de ingresos | Suscripción Premium, packs de pruebas del probador, comisiones de afiliación y servicios B2B (capítulo 15). |
| 7. Estructura de costes | Servidor y almacenamiento, APIs de IA por uso, dominio, email, cuotas de las tiendas de apps, asesoría legal y de marca. |
| 8. Métricas clave | Usuarios activos semanales, prendas por usuario, outfits aceptados, retención a 30 días, conversión a Premium. |
| 9. Ventaja injusta | Datos de preferencias propios y motor explicable; privacidad europea como sello de confianza. |


## 2.7 Plan de validación de la idea

Antes de invertir en funciones avanzadas, la idea se valida con usuarios reales en paralelo al desarrollo:

1. **Encuesta** (Google Forms, 30-50 respuestas): cuánto tiempo dedican a vestirse, cuántas prendas no usan, si pagarían y cuánto, qué les preocupa de subir fotos.
2. **Entrevistas** a 5 personas de cada perfil tipo para conocer su día a día.
3. **Página de lista de espera** con el valor de la app en una frase y un formulario de email (con consentimiento). Se mide la tasa de registro.
4. **Prueba de usabilidad** del MVP con 5 usuarios (capítulo 11): tareas guiadas y cuestionario SUS.


# 3. Requisitos


## 3.1 Actores

| Actor | Descripción | Permisos |
|---|---|---|
| Invitado | Persona sin sesión. | Ver la presentación y los textos legales, registrarse e iniciar sesión. |
| Usuario registrado | Persona mayor de edad con cuenta verificada (ROLE_USER, plan gratuito). | Todas las funciones sobre sus propios datos, con los límites del plan. |
| Usuario Premium | Usuario con suscripción activa (mismo rol; la diferencia la marcan los límites del plan). | Sin límites, probador virtual y estadísticas avanzadas. |
| Administrador | Responsable de la plataforma (ROLE_ADMIN). | Catálogos, usuarios, funciones y métricas. Nunca ve las fotos de los usuarios. |
| Sistema | Tareas programadas del servidor. | Limpiezas, recálculos y plazos legales. |
| Servicios externos | IA de visión, probador virtual, email, meteorología y pagos. | Solo reciben los datos mínimos necesarios. |


## 3.2 Requisitos funcionales

Prioridad según el método MoSCoW: **Imprescindible** (sin ello no hay producto), **Importante** (aporta mucho valor) y **Deseable** (si da tiempo). La columna «Fase» indica cuándo se implementa.


### Cuenta y privacidad

| ID | Requisito | Prioridad | Fase |
|---|---|---|---|
| RF-01 | Registro con email, contraseña, nombre visible y fecha de nacimiento. Rechaza a los menores de 18 años. | Imprescindible | F1 |
| RF-02 | Verificación del email mediante un enlace de un solo uso válido 24 horas. | Imprescindible | F1 |
| RF-03 | Inicio de sesión con email y contraseña; bloqueo temporal de 15 minutos tras 5 intentos fallidos. | Imprescindible | F1 |
| RF-04 | Renovación transparente de la sesión (refresh token) y cierre de sesión en el dispositivo. | Imprescindible | F1 |
| RF-05 | Recuperación de contraseña por email. | Imprescindible | F1 |
| RF-06 | Inicio de sesión con Google. | Deseable | F2 |
| RF-07 | Aceptación de los términos y la política de privacidad (versionados) al registrarse; gestión de consentimientos opcionales: IA, fotos corporales, personalización y comunicaciones. | Imprescindible | F1 |
| RF-08 | Exportar todos los datos personales (JSON + imágenes en un ZIP). | Imprescindible | F1 |
| RF-09 | Eliminar la cuenta con 14 días para cancelar y borrado físico posterior de datos e imágenes. | Imprescindible | F1 |


### Perfil y avatar

| ID | Requisito | Prioridad | Fase |
|---|---|---|---|
| RF-10 | Onboarding: tipo de moda (masculina, femenina o ambas), estilos favoritos, colores que gustan y que no, ocasiones habituales. | Imprescindible | F1 |
| RF-11 | Perfil de estilo opcional: altura, forma del cuerpo, subtono de piel, estación de color, tallas y presupuesto (todo autodeclarado). | Importante | F1 |
| RF-12 | Avatar 2D configurable: plantilla de cuerpo, tono de la ilustración y pelo. | Imprescindible | F1 |
| RF-13 | Subir fotos de cuerpo entero con consentimiento explícito, para el probador virtual. | Importante | F1 |


### Armario

| ID | Requisito | Prioridad | Fase |
|---|---|---|---|
| RF-14 | Añadir prenda con foto desde la cámara o la galería, comprimida en el propio dispositivo. | Imprescindible | F1 |
| RF-15 | Detección local y gratuita de los colores dominantes de la prenda. | Imprescindible | F1 |
| RF-16 | Análisis automático con IA (categoría, colores, estampado, material, estilos, formalidad, abrigo, temporadas) si está activado y hay cuota. | Importante | F1 |
| RF-17 | Revisión y corrección de los datos sugeridos antes de guardar (borrador → activa). | Imprescindible | F1 |
| RF-18 | Listar, buscar y filtrar prendas por hueco, categoría, color, temporada y estado. | Imprescindible | F1 |
| RF-19 | Editar y eliminar prendas. | Imprescindible | F1 |
| RF-20 | Enviar a la lavandería y archivar prendas (vendida, donada, desechada o perdida). | Importante | F1 |
| RF-21 | Recorte automático del fondo de la foto. | Deseable | F2 |
| RF-22 | Etiquetas personales (#viaje, #regalo...). | Deseable | F2 |


### Outfits y aprendizaje

| ID | Requisito | Prioridad | Fase |
|---|---|---|---|
| RF-23 | Generar outfits para una ocasión y una fecha, teniendo en cuenta la temporada. | Imprescindible | F1 |
| RF-24 | Mostrar la puntuación y los motivos de cada outfit. | Imprescindible | F1 |
| RF-25 | Visualizar el outfit sobre el avatar 2D. | Imprescindible | F1 |
| RF-26 | Valorar un outfit: me gusta, no me gusta (con motivo), guardar o «me lo pongo». | Imprescindible | F1 |
| RF-27 | Crear un outfit a mano eligiendo prendas. | Importante | F1 |
| RF-28 | Outfit del día en la pantalla de inicio. | Importante | F1 |
| RF-29 | Aprendizaje de preferencias a partir de las valoraciones y del uso. | Imprescindible | F1 |
| RF-30 | Calendario para planificar y registrar looks. | Deseable | F2 |
| RF-31 | Outfits según la previsión del tiempo. | Importante | F2 |
| RF-32 | Probador virtual con la foto real del usuario (Premium). | Deseable | F2 |


### Qué me falta y estadísticas

| ID | Requisito | Prioridad | Fase |
|---|---|---|---|
| RF-33 | Prendas básicas que más outfits nuevos desbloquearían, con su número. | Imprescindible | F1 |
| RF-34 | Ocasiones sin ningún outfit posible y qué falta para cubrirlas. | Importante | F1 |
| RF-35 | Prendas olvidadas: sin uso en 90 días o que no forman parte de ningún outfit. | Importante | F1 |
| RF-36 | Estadísticas: perfil de estilo, colores, prendas más y menos usadas, coste por uso. | Importante | F1 |


### Modo tienda

| ID | Requisito | Prioridad | Fase |
|---|---|---|---|
| RF-37 | Analizar una prenda de una tienda con una foto y un precio opcional. | Imprescindible | F1 |
| RF-38 | Veredicto con compatibilidad, outfits nuevos, prendas parecidas, huecos que cubre y coste por uso. | Imprescindible | F1 |
| RF-39 | Pasar la prenda al armario si se compra; borrado automático a los 30 días si no. | Imprescindible | F1 |


### Negocio y administración

| ID | Requisito | Prioridad | Fase |
|---|---|---|---|
| RF-40 | Planes y límites (gratis / Premium) configurables desde la base de datos. | Importante | F1 |
| RF-41 | Suscripción de pago con pasarela, facturas y portal de cliente. | Deseable | F2 |
| RF-42 | Gestión de catálogos: categorías, colores, estampados, estilos, ocasiones y básicos. | Importante | F1 |
| RF-43 | Gestión de usuarios: suspender y reactivar cuentas (sin acceso a sus fotos). | Importante | F1 |
| RF-44 | Activar y desactivar funcionalidades (feature flags) sin desplegar. | Importante | F1 |
| RF-45 | Panel de métricas de uso y de costes de IA. | Deseable | F1 |


### Sistema

| ID | Requisito | Prioridad | Fase |
|---|---|---|---|
| RF-46 | Tareas programadas de limpieza: borradores (7 días), escaneos (30 días), imágenes del probador (30 días). | Imprescindible | F1 |
| RF-47 | Ejecución automática de las bajas y control de plazos de las solicitudes RGPD. | Imprescindible | F1 |
| RF-48 | Notificaciones dentro de la aplicación. | Deseable | F2 |
| RF-49 | Interfaz traducible: español en F1 e inglés en F2. | Importante | F1 |


## 3.3 Requisitos no funcionales

| ID | Tipo | Requisito | Cómo se mide |
|---|---|---|---|
| RNF-01 | Rendimiento | Las respuestas de la API (sin IA) son rápidas con 50 usuarios simultáneos. | Percentil 95 < 300 ms (prueba de carga) |
| RNF-02 | Rendimiento | El motor genera outfits con rapidez. | < 2 s con 100 prendas |
| RNF-03 | Rendimiento | La PWA carga rápido en el móvil. | LCP < 2,5 s en 4G; JS inicial < 100 KB comprimido |
| RNF-04 | Seguridad | Mitigación de los riesgos del OWASP Top 10:2025. | Revisión del capítulo 9 y OWASP ZAP sin alertas altas |
| RNF-05 | Seguridad | Sesiones seguras. | JWT de 15 min, refresh rotatorio de 30 días, BCrypt coste 12 |
| RNF-06 | Privacidad | Fotos privadas, sin metadatos y alojadas en la UE. | URL firmadas ≤ 10 min; EXIF eliminado; proveedor UE |
| RNF-07 | Legal | Transparencia en el uso de IA. | Toda imagen generada lleva la marca «Generada con IA» |
| RNF-08 | Disponibilidad | Servicio estable en producción. | 99 % mensual; copia diaria; RPO 24 h, RTO 4 h |
| RNF-09 | Escalabilidad | Backend sin estado y archivos fuera de la BD. | Se pueden añadir instancias sin cambios |
| RNF-10 | Usabilidad | Las tareas principales son rápidas e intuitivas. | ≤ 3 toques; cuestionario SUS ≥ 75 |
| RNF-11 | Accesibilidad | Cumplimiento de WCAG 2.2 nivel AA. | Contraste ≥ 4,5:1; teclado; lector de pantalla; modo daltónico |
| RNF-12 | Compatibilidad | Navegadores y móviles actuales. | 2 últimas versiones de Chrome, Edge, Firefox y Safari; Android 10+, iOS 16.4+ |
| RNF-13 | Diseño | Mobile-first y adaptable. | Correcto de 360 px a escritorio |
| RNF-14 | Internacionalización | Textos fuera del código y Unicode completo. | Ficheros i18n; utf8mb4; formatos según idioma |
| RNF-15 | Mantenibilidad | Código ordenado, probado y documentado. | Cobertura ≥ 70 %; OpenAPI; integración continua |
| RNF-16 | Portabilidad | Configuración externa (12-factor) y contenedores. | Mismo artefacto en dev y prod; Docker |
| RNF-17 | Extensibilidad | Proveedores externos intercambiables y catálogos en BD. | Cambiar de proveedor de IA sin tocar servicios |
| RNF-18 | Trazabilidad | Auditoría de acciones sensibles sin datos personales. | Tabla audit_logs; logs sin emails ni tokens |
| RNF-19 | Coste | Coste de IA acotado por usuario. | Límites por plan y registro de costes en ai_requests |
| RNF-20 | Sostenibilidad | Uso eficiente de recursos. | Imágenes comprimidas, caché y consultas indexadas |


## 3.4 Historias de usuario

Formato: «Como [rol] quiero [acción] para [beneficio]». Los criterios de aceptación siguen el esquema *Dado / Cuando / Entonces* y se convierten directamente en pruebas.

| ID | Historia | Criterios de aceptación | RF |
|---|---|---|---|
| HU-01 | Como persona nueva quiero registrarme para guardar mi armario. | Dado un formulario válido y edad ≥ 18, cuando lo envío, entonces recibo un email de verificación. Si soy menor, se rechaza sin crear la cuenta. | RF-01, 02, 07 |
| HU-02 | Como usuario quiero hacer una foto a una prenda y que la app rellene sus datos. | Dada una foto válida, cuando la subo, entonces veo categoría, colores y estilo sugeridos en < 10 s y puedo corregirlos antes de guardar. | RF-14 a 17 |
| HU-03 | Como usuario quiero ver outfits para mañana en el trabajo. | Dada la ocasión «trabajo» y una fecha, cuando pulso Generar, entonces veo al menos 3 outfits válidos con su puntuación y sus motivos. | RF-23, 24, 25 |
| HU-04 | Como usuario quiero decir que no me gusta un outfit y por qué. | Cuando marco «no me gusta» con el motivo «colores», entonces esa combinación no vuelve a salir en 30 días y esos colores juntos bajan en el ranking. | RF-26, 29 |
| HU-05 | Como usuario quiero saber qué prenda me conviene comprar. | Dado un armario con huecos, cuando abro «Qué me falta», entonces veo hasta 5 prendas ordenadas por outfits nuevos que desbloquean. | RF-33, 34 |
| HU-06 | Como usuario en una tienda quiero saber si una camisa combina con mi ropa. | Cuando hago la foto, entonces recibo un veredicto con outfits de ejemplo y prendas parecidas que ya tengo. Si no la compro, desaparece a los 30 días. | RF-37, 38, 39 |
| HU-07 | Como usuario quiero marcar prendas como «en la lavandería». | Cuando lo hago, entonces dejan de aparecer en los outfits hasta que las marco como limpias. | RF-20 |
| HU-08 | Como usuario quiero ver el outfit sobre mi avatar. | Dado un outfit, cuando lo abro, entonces las prendas se dibujan en su posición (torso, piernas, pies) sobre mi avatar. | RF-12, 25 |
| HU-09 | Como usuario quiero descargar mis datos o borrar mi cuenta. | Cuando lo pido, entonces recibo un ZIP con mis datos, o mi cuenta queda pendiente de baja 14 días y después se borra todo, incluidas las fotos. | RF-08, 09 |
| HU-10 | Como usuario quiero retirar el permiso para usar mis fotos corporales. | Cuando lo retiro, entonces se borran mis fotos y las imágenes del probador, y el probador queda desactivado. | RF-07, 13 |
| HU-11 | Como administrador quiero desactivar el análisis con IA si los costes se disparan. | Cuando apago el flag AI_GARMENT_ANALYSIS, entonces las altas siguen funcionando en modo manual sin desplegar nada. | RF-44, 45 |
| HU-12 | Como usuario quiero instalar Outfitario en mi móvil. | Dado un navegador compatible, cuando elijo «Instalar», entonces la app se abre a pantalla completa con su icono. | RNF-12 |


## 3.5 Reglas de negocio

| ID | Regla |
|---|---|
| RN-01 | Solo se pueden registrar personas mayores de 18 años (se comprueba con la fecha de nacimiento). |
| RN-02 | Un outfit válido tiene (parte de arriba + parte de abajo) o una pieza única, y exactamente un calzado. Como máximo lleva 1 capa intermedia, 1 prenda de abrigo, 1 bolso, 1 prenda para la cabeza y 2 complementos. |
| RN-03 | Solo las prendas ACTIVE aparecen en los outfits. Las que están en borrador, en la lavandería, archivadas o candidatas no aparecen; la excepción es la candidata en su propio escaneo de tienda. |
| RN-04 | Como máximo hay un estampado llamativo por outfit, y la suma de «intensidades» de los estampados no supera 3. |
| RN-05 | Todas las prendas están dentro del rango de formalidad de la ocasión (±1 en los complementos), y la diferencia entre la más y la menos formal es ≤ 2. |
| RN-06 | Un outfit tiene como máximo 3 colores no neutros. |
| RN-07 | Por debajo de 16 °C o con lluvia se exige una capa de abrigo. Por encima de 26 °C se excluyen las prendas de abrigo 4 o 5. |
| RN-08 | Una combinación marcada como «no me gusta» no se vuelve a proponer durante 30 días. |
| RN-09 | No se proponen prendas usadas en los últimos 2 días, salvo que el usuario las fije. |
| RN-10 | Los borradores se eliminan a los 7 días; los escaneos de tienda y las imágenes del probador, a los 30 días. |
| RN-11 | Los límites de cada plan están en `plan_entitlements`. Al alcanzarlos se informa y se ofrece Premium. Exportar o borrar los datos nunca se limita. |
| RN-12 | La baja tiene 14 días de cancelación. Después se borran los datos y las imágenes de forma irreversible, salvo lo que la ley obligue a conservar (por ejemplo, las facturas). |
| RN-13 | Retirar el consentimiento de fotos corporales borra esas fotos y las imágenes generadas con ellas. |
| RN-14 | Toda imagen generada por IA lleva la marca visible «Generada con IA» y los metadatos correspondientes. |
| RN-15 | Cada usuario solo accede a sus propios recursos. El administrador gestiona cuentas, pero nunca ve las fotos. |
| RN-16 | Los precios se muestran con IVA incluido. La renovación anual se avisa con 7 días de antelación. |
| RN-17 | Las prendas archivadas conservan su historial, pero no se proponen. |
| RN-18 | Una candidata comprada pasa a ser una prenda ACTIVE con origen SHOP_SCAN y conserva el precio. |


## 3.6 Casos de uso

Los casos de uso se agrupan en tres diagramas para que sean legibles: cuenta y privacidad, armario y estilismo, y funciones avanzadas y operación. Después se detallan los cuatro más importantes.

![Figura 1. Casos de uso de cuenta y privacidad](diagramas/02a-casos-uso-cuenta.png)

*Figura 1. Casos de uso de cuenta y privacidad*

![Figura 2. Casos de uso de armario, outfits y modo tienda](diagramas/02b-casos-uso-armario.png)

*Figura 2. Casos de uso de armario, outfits y modo tienda*

![Figura 3. Casos de uso Premium, de administración y del sistema](diagramas/02c-casos-uso-premium-admin.png)

*Figura 3. Casos de uso Premium, de administración y del sistema*


### CU-06 · Añadir prenda con foto

| Campo | Descripción |
|---|---|
| Actores | Usuario registrado (principal); servicio de IA de visión (secundario, opcional). |
| Precondiciones | Sesión iniciada. No se ha alcanzado el límite de prendas del plan. |
| Flujo principal | 1. El usuario pulsa «+» y hace una foto o la elige de la galería.<br>2. La app la redimensiona y comprime, y la sube.<br>3. El sistema valida el fichero (tipo real, tamaño), corrige la orientación, elimina los metadatos EXIF y GPS, y genera la miniatura.<br>4. Detecta los colores dominantes en local.<br>5. Si la IA está activada, hay cuota y consentimiento, la analiza y obtiene los atributos sugeridos.<br>6. Guarda la prenda como borrador y muestra el formulario rellenado.<br>7. El usuario revisa, corrige y confirma: la prenda pasa a ACTIVE.<br>8. El sistema recalcula los huecos del armario en segundo plano. |
| Flujos alternativos | 3a. Fichero no válido o > 10 MB: mensaje de error y se pide otra foto.<br>5a. IA desactivada, sin cuota o con error: se sigue en modo manual con los colores detectados.<br>5b. La IA indica que no es una prenda: se avisa al usuario.<br>7a. El usuario cancela: el borrador se elimina a los 7 días. |
| Postcondiciones | Prenda ACTIVE con imágenes, colores, estilos y temporadas. Se registra el uso de IA (ai_requests y usage_counters). |
| Requisitos | RF-14, RF-15, RF-16, RF-17 · RN-03, RN-10, RN-11 |


### CU-09 · Generar outfits

| Campo | Descripción |
|---|---|
| Actores | Usuario registrado; servicio meteorológico (opcional). |
| Precondiciones | Al menos una parte de arriba y una de abajo (o una pieza única) y un calzado ACTIVE. |
| Flujo principal | 1. El usuario elige la ocasión y el día.<br>2. Si el clima está activado, el sistema consulta la previsión (con caché).<br>3. El motor filtra las prendas, genera los candidatos, aplica las reglas, puntúa, diversifica y redacta los motivos (capítulo 7).<br>4. Se guardan los 5 mejores como SUGGESTED y se muestran sobre el avatar.<br>5. El usuario valora uno o varios: el sistema registra el feedback y actualiza sus preferencias. |
| Flujos alternativos | 3a. Faltan prendas imprescindibles: se explica qué falta y se enlaza con «Qué me falta».<br>3b. Ninguna combinación supera el umbral: se muestran las mejores con un aviso.<br>4a. Límite diario del plan alcanzado: se informa y se ofrece Premium. |
| Postcondiciones | Outfits sugeridos guardados; preferencias actualizadas si hubo valoración. |
| Requisitos | RF-23 a RF-29 · RN-02 a RN-09 |


### CU-12 · Modo tienda

| Campo | Descripción |
|---|---|
| Actores | Usuario registrado; servicio de IA de visión. |
| Precondiciones | Sesión iniciada; cuota mensual de escaneos disponible. |
| Flujo principal | 1. El usuario hace una foto a la prenda y, si quiere, indica el precio.<br>2. El sistema la analiza y crea una prenda CANDIDATE, invisible en el armario.<br>3. Calcula los mejores outfits con ella y cuántos outfits nuevos desbloquea.<br>4. Busca prendas parecidas en el armario y comprueba si cubre algún hueco.<br>5. Emite el veredicto (recomendada / piénsatelo / no recomendada) con sus motivos y el coste por uso estimado.<br>6. El usuario indica si la compra: pasa al armario como ACTIVE. |
| Flujos alternativos | 6a. No la compra: el escaneo y la imagen se borran a los 30 días.<br>2a. La foto no muestra una prenda: se avisa y no se consume cuota. |
| Postcondiciones | Escaneo guardado con su análisis; si se compra, nueva prenda en el armario. |
| Requisitos | RF-37, RF-38, RF-39 · RN-10, RN-18 |


### CU-04 · Borrar mi cuenta

| Campo | Descripción |
|---|---|
| Actores | Usuario registrado; Sistema. |
| Precondiciones | Sesión iniciada. |
| Flujo principal | 1. El usuario pide borrar su cuenta y confirma su contraseña.<br>2. La cuenta pasa a PENDING_DELETION, se cierran todas las sesiones y se envía un email con un enlace de cancelación.<br>3. Pasados 14 días, una tarea nocturna borra las imágenes del almacenamiento y las filas del usuario (en cascada), deja la solicitud RGPD como COMPLETED y registra la auditoría sin datos personales. |
| Flujos alternativos | 2a. El usuario cancela dentro del plazo: la cuenta vuelve a ACTIVE.<br>3a. Hay suscripción activa: se cancela en la pasarela antes del borrado. |
| Postcondiciones | No queda ningún dato personal del usuario (solo el hash del email en gdpr_requests, como prueba de que se atendió). |
| Requisitos | RF-09, RF-47 · RN-12 |


# 4. Arquitectura y diseño del sistema


## 4.1 Visión general

Outfitario sigue una arquitectura **cliente-servidor desacoplada**. El frontend Angular es una PWA que se ejecuta en el navegador o instalada en el móvil, y se comunica con el backend solo a través de una **API REST** (JSON sobre HTTPS). El backend es un **monolito modular** de Spring Boot organizado en capas y en paquetes por funcionalidad. Guarda los datos en MySQL y las imágenes en un almacenamiento de ficheros privado. Los servicios externos (IA, email, clima, pagos) se usan a través de **interfaces propias** y se pueden cambiar o desactivar sin afectar al resto.

![Figura 4. Arquitectura general de Outfitario: cliente, servidor por capas, datos y servicios externos](diagramas/01-arquitectura.png)

*Figura 4. Arquitectura general de Outfitario: cliente, servidor por capas, datos y servicios externos*


### Recorrido de una petición

Qué ocurre cuando la app pide la lista de prendas (`GET /api/v1/garments`):

1. El **interceptor** de Angular añade la cabecera `Authorization: Bearer <JWT>`.
2. En producción, **Nginx** recibe la petición por HTTPS y la reenvía al backend. En desarrollo lo hace el proxy de `ng serve`.
3. La **cadena de filtros de Spring Security** comprueba la firma y la caducidad del JWT y crea el contexto de seguridad con el usuario y sus roles. Sin un token válido, la respuesta es 401.
4. El **controlador** recibe la petición, convierte los parámetros y valida la entrada con Bean Validation.
5. El **servicio** aplica las reglas de negocio dentro de una transacción. Siempre filtra por el propietario (protección IDOR).
6. El **repositorio** de Spring Data genera la consulta. Hibernate la ejecuta en MySQL y devuelve entidades.
7. El servicio convierte las entidades en **DTO** (records) y Jackson los serializa a JSON.
8. Si algo falla, el **manejador global de errores** responde con el formato estándar RFC 9457 (`application/problem+json`) y una clave i18n que el frontend traduce.


## 4.2 Tecnologías y versiones

Las versiones son las estables a octubre de 2026 y se han comprobado compilando y ejecutando el esqueleto del proyecto. Las versiones de las librerías que gestiona Spring Boot (Hibernate, Jackson, Flyway, Tomcat...) **no se fijan a mano**: las decide el `spring-boot-starter-parent`, así siempre son compatibles entre sí.

| Componente | Tecnología | Versión | Motivo de la elección |
|---|---|---|---|
| Lenguaje backend | Java (OpenJDK) | 25 LTS | Versión de soporte largo instalada en el equipo de desarrollo. Records, pattern matching y text blocks. También funciona con Java 21 LTS. |
| Framework | Spring Boot | 4.1.1 | Estándar del sector y exigido en el módulo. Trae Spring Framework 7, Spring Security 7 y Jakarta EE 11. |
| Persistencia | Spring Data JPA + Hibernate | 7.4 (gestionada) | Repositorios sin SQL repetitivo; validación del esquema al arrancar. |
| Migraciones | Flyway | 12.4 (gestionada) | El esquema evoluciona con scripts versionados, igual en todos los entornos. |
| Base de datos | MySQL | 9.1 (dev) · 8.4 LTS (prod) | Requisito del proyecto. Gestión con phpMyAdmin (WampServer). InnoDB, utf8mb4 y JSON. |
| Driver JDBC | MySQL Connector/J | 9.7 (gestionada) | Driver oficial; zona horaria UTC forzada en la conexión. |
| JSON | Jackson | 3.1 (gestionada) | Serialización de la API y de las columnas JSON de la BD. |
| Seguridad | Spring Security + OAuth2 Resource Server | 7.1 (gestionada) | Validación de JWT estándar (Nimbus) sin librerías de terceros. |
| Validación | Jakarta Bean Validation | gestionada | Reglas declarativas en los DTO (@NotBlank, @Size, @Min...). |
| Documentación API | springdoc-openapi (Swagger UI) | 3.1.1 | OpenAPI 3.1 generado a partir del código; la línea 3.x es la compatible con Spring Boot 4. |
| IA (opcional) | SDK oficial de Anthropic para Java | 2.71.0 | Análisis de prendas con salida JSON estructurada y tipada. |
| Imágenes | Thumbnailator | 0.4.21 | Redimensionar, corregir orientación y re-codificar (elimina metadatos). |
| Compilación | Maven (wrapper incluido) | 3.10 | No hace falta instalar Maven: `mvnw` lo descarga. |
| Tests backend | JUnit 5, Mockito, AssertJ, Spring Boot Test | gestionadas | Pruebas unitarias y de integración. |
| Frontend | Angular | 22.2 | Componentes standalone, signals, detección de cambios sin zone.js. |
| Lenguaje frontend | TypeScript | 6.0 | Tipado estricto que coincide con los DTO del backend. |
| PWA | @angular/service-worker | 22.2 | Instalación, caché y funcionamiento parcial sin conexión. |
| Internacionalización | Transloco | 8.4 | Cambio de idioma en caliente y ficheros JSON por idioma. |
| Componentes UI | Angular Material | 22.2 | Componentes accesibles y consistentes (Material Design 3). |
| Tests frontend | Vitest | 5.x | Ejecutor por defecto en Angular 22, rápido y moderno. |
| Entorno | Node.js | 24 LTS | Requerido por Angular CLI 22. |
| Servidor local | WampServer + phpMyAdmin | 3.3 | Requisito del módulo; incluye MySQL 9.1 y MariaDB 11.5. |
| Editor | Visual Studio Code | actual | Extensiones para Java, Spring Boot y Angular (capítulo 13). |
| Control de versiones | Git + GitHub | actual | Repositorio, issues, proyecto Kanban, CI y Dependabot. |
| Despliegue | Docker, Nginx, Let's Encrypt | actual | Mismo artefacto en todos los entornos y HTTPS gratuito. |


## 4.3 Decisiones de arquitectura

Cada decisión importante queda registrada con sus alternativas y su motivo (formato ADR simplificado). Esto ayuda a defender el proyecto y a no repetir debates más adelante.

| # | Decisión | Alternativas | Motivo |
|---|---|---|---|
| 1 | Monolito modular con paquetes por funcionalidad | Microservicios | Un solo desarrollador y un solo despliegue. Las fronteras entre módulos permiten separar servicios en el futuro si hiciera falta. |
| 2 | API REST + aplicación Angular | Páginas generadas en el servidor (Thymeleaf) | La misma API sirve a la PWA, a la futura app nativa y a posibles socios B2B. |
| 3 | JWT de 15 min + refresh token rotatorio en cookie HttpOnly | Sesión con cookie en el servidor; JWT en localStorage | Backend sin estado y escalable. El token no es accesible por JavaScript (protege frente a XSS) y la rotación detecta robos. |
| 4 | Flyway + `ddl-auto=validate` | `ddl-auto=update` | `update` puede romper datos y no deja historial. Flyway versiona cada cambio y Hibernate comprueba que el código coincide con la BD. |
| 5 | Enumerados como VARCHAR + CHECK | ENUM nativo de MySQL | Añadir un valor es una migración trivial y evita conflictos de validación con Hibernate (`@JdbcTypeCode(SqlTypes.VARCHAR)`). |
| 6 | Id interno BIGINT + UUID público | Exponer el id autoincremental | No revela cuántos usuarios o prendas hay ni permite recorrer IDs. Los índices internos siguen siendo compactos. |
| 7 | Imágenes fuera de la BD (solo la ruta en la tabla) | Columnas BLOB | BD ligera y copias de seguridad rápidas; las imágenes se sirven con URL firmada y pueden ir a un CDN. |
| 8 | Motor de reglas + aprendizaje ligero | Modelo de machine learning | Funciona desde el primer día sin datos de entrenamiento, es explicable y no cuesta nada. Está preparado para añadir ML en la fase 3. |
| 9 | Servicios externos detrás de interfaces (puertos y adaptadores) | Llamar a cada API directamente desde los servicios | Permite cambiar de proveedor, funcionar gratis en modo manual y hacer tests sin red. |
| 10 | PWA primero, Capacitor después | App nativa desde el inicio | Un solo código, sin cuotas de tiendas en el MVP. Capacitor reutiliza el mismo proyecto en la fase 2. |
| 11 | Atributos corporales autodeclarados y opcionales | Deducirlos de las fotos con IA | Evita tratar datos de categorías especiales (art. 9 RGPD) y los sesgos de los modelos. |
| 12 | Catálogos con códigos; textos traducidos en el frontend | Nombres en la BD | Añadir un idioma no exige tocar la base de datos. |


## 4.4 Arquitectura del backend

El código se organiza **por funcionalidad** (auth, user, wardrobe, outfit...) y no por tipo técnico (todos los controladores juntos, todos los servicios juntos). Dentro de cada funcionalidad se respetan las capas: el controlador solo traduce HTTP, el servicio contiene las reglas, el repositorio accede a datos y el dominio guarda el estado y el comportamiento de las entidades.

![Figura 5. Paquetes del backend y capas dentro de cada paquete](diagramas/10-paquetes-backend.png)

*Figura 5. Paquetes del backend y capas dentro de cada paquete*


### Patrones de diseño utilizados

| Patrón | Dónde se aplica | Para qué sirve |
|---|---|---|
| Arquitectura en capas | Controller → Service → Repository → Entity | Cada capa tiene una responsabilidad y se prueba por separado. |
| DTO | Records como `GarmentResponse` o `GarmentUpdateRequest` | No exponer entidades JPA, controlar qué entra y qué sale de la API y versionarla. |
| Repository | Interfaces de Spring Data JPA | Acceso a datos sin SQL repetitivo y fácil de simular en los tests. |
| Puertos y adaptadores | `GarmentAnalyzer`, `StorageService`, `TryOnProvider`... | Aislar los servicios externos e intercambiarlos con configuración. |
| Strategy | `ScoringRule` con 7 implementaciones | Añadir o cambiar criterios de puntuación sin modificar el motor. |
| Factory condicional | `@ConditionalOnProperty` en los adaptadores | Crear la implementación correcta según `outfitario.ai.provider`. |
| Observer (eventos) | `ApplicationEventPublisher` y `@TransactionalEventListener` | Recalcular huecos o notificar sin acoplar los módulos. |
| Builder | Parámetros del SDK de IA, `JwtClaimsSet`, `ResponseCookie` | Construir objetos complejos de forma legible. |
| Template Method | `ResponseEntityExceptionHandler` | Unificar el formato de errores y sobrescribir solo lo necesario. |
| Inyección de dependencias | Constructores con `final` (Lombok `@RequiredArgsConstructor`) | Bajo acoplamiento y tests sencillos. |


## 4.5 Diagramas de clases

El modelo de dominio refleja las tablas principales, con su comportamiento (por ejemplo, `Garment.confirm()` o `Garment.markWorn()`). Los servicios del motor usan el patrón Strategy, y los servicios externos se representan como interfaces con varias implementaciones.

![Figura 6. Clases del dominio: usuario y armario](diagramas/08a-clases-usuario-armario.png)

*Figura 6. Clases del dominio: usuario y armario*

![Figura 7. Clases del dominio: outfits, aprendizaje y modo tienda](diagramas/08b-clases-outfits.png)

*Figura 7. Clases del dominio: outfits, aprendizaje y modo tienda*

![Figura 8. Clases del motor de recomendación](diagramas/09a-clases-motor.png)

*Figura 8. Clases del motor de recomendación*

![Figura 9. Puertos y adaptadores intercambiables](diagramas/09b-clases-adaptadores.png)

*Figura 9. Puertos y adaptadores intercambiables*


## 4.6 Diagramas de secuencia

Los cinco flujos más importantes, de principio a fin. Los mensajes numerados permiten seguirlos en la defensa del proyecto.

![Figura 10. Registro, verificación, inicio de sesión y renovación de la sesión](diagramas/11-secuencia-autenticacion.png)

*Figura 10. Registro, verificación, inicio de sesión y renovación de la sesión*

![Figura 11. Alta de una prenda con foto y análisis de IA](diagramas/12-secuencia-alta-prenda.png)

*Figura 11. Alta de una prenda con foto y análisis de IA*

![Figura 12. Generación de outfits y aprendizaje](diagramas/13-secuencia-generar-outfits.png)

*Figura 12. Generación de outfits y aprendizaje*

![Figura 13. Modo tienda](diagramas/14-secuencia-modo-tienda.png)

*Figura 13. Modo tienda*

![Figura 14. Probador virtual asíncrono (fase 2)](diagramas/15-secuencia-probador.png)

*Figura 14. Probador virtual asíncrono (fase 2)*


## 4.7 Diagramas de estados

Las entidades con ciclo de vida tienen un campo `status` cuyas transiciones válidas se controlan en el dominio (por ejemplo, `Garment.confirm()` lanza un error si la prenda no está en borrador).

![Figura 15. Estados de una prenda](diagramas/18-estados-prenda.png)

*Figura 15. Estados de una prenda*

![Figura 16. Estados de una cuenta de usuario](diagramas/19a-estados-cuenta.png)

*Figura 16. Estados de una cuenta de usuario*

![Figura 17. Estados de una imagen del probador virtual](diagramas/19b-estados-probador.png)

*Figura 17. Estados de una imagen del probador virtual*


# 5. Base de datos

La base de datos `outfitario` tiene **45 tablas** organizadas en 7 módulos, con **61 claves foráneas**, **76 restricciones CHECK** y **85 índices** además de las claves primarias. Todo el esquema se ha **ejecutado y probado** en MySQL 9.1.0 (el de WampServer): creación, carga de datos, rechazo de datos inválidos, borrado en cascada y permisos del usuario de la aplicación. Las migraciones también funcionan en MariaDB 11.5.


## 5.1 Decisiones de diseño y convenciones

| Aspecto | Decisión | Motivo |
|---|---|---|
| Motor | InnoDB | Transacciones, claves foráneas y bloqueo por fila. |
| Juego de caracteres | `utf8mb4` (colación `utf8mb4_0900_ai_ci` en MySQL) | Admite tildes, ñ y emojis; las búsquedas no distinguen mayúsculas ni acentos. |
| Nombres | Inglés, snake_case, tablas en plural, comentarios en español | Convención profesional; evita problemas con tildes; encaja con el código Java. |
| Claves primarias | `id BIGINT AUTO_INCREMENT` | Índices compactos y rápidos. |
| Identificador público | `public_id CHAR(36)` (UUID v4) en las entidades expuestas | La API nunca muestra ids secuenciales (protección frente a enumeración). |
| Enumerados | `VARCHAR` + `CHECK (col IN (...))` | Integridad en la BD y ampliable con una migración ligera. |
| Fechas | `DATETIME(6)` en UTC; `DATE` para días | Sin ambigüedad de zona horaria; precisión de microsegundos. |
| Dinero | `DECIMAL(10,2)` o céntimos en `INT` | Nunca `FLOAT` para importes. |
| Datos flexibles | Columnas `JSON` solo para detalles no consultados (desglose de puntuación, metadatos) | Ampliable sin migraciones, sin abusar del modelo relacional. |
| Ficheros | Fuera de la BD; la tabla guarda la ruta, el tipo, el tamaño y el hash | BD ligera y copias rápidas. |
| Borrado | Físico con `ON DELETE CASCADE` en los datos del usuario | El derecho de supresión del RGPD exige borrar de verdad. |
| Auditoría | `created_at` / `updated_at` automáticos | Trazabilidad sin código extra. |
| Fases | Todas las tablas existen desde la V1, aunque algunas se usen en F2/F3 | Añadir funciones no exige rediseñar el modelo. |


## 5.2 Modelo conceptual

El diagrama muestra las entidades principales y sus relaciones (sin atributos). El usuario es el centro: es propietario de sus prendas, outfits, fotos, preferencias, escaneos y huecos detectados. Las prendas se describen con los catálogos (categoría, colores, estilos) y forman outfits a través de `outfit_items`.

![Figura 18. Modelo entidad-relación conceptual de las entidades principales](diagramas/00-er-general.png)

*Figura 18. Modelo entidad-relación conceptual de las entidades principales*


## 5.3 Modelo lógico por módulos

Diagramas generados automáticamente a partir del script SQL, de modo que **siempre coinciden con la base de datos real**. Para que sean legibles muestran las claves (PK, FK y UK); el resto de columnas está en el diccionario de datos (apartado 5.6). La notación es la de «pata de gallo»: `||` uno obligatorio, `|o` cero o uno, `o{` cero o muchos.

![Figura 19. Modelo E-R · Usuarios y sesiones](diagramas/03a-er-usuarios-sesiones.png)

*Figura 19. Modelo E-R · Usuarios y sesiones*

![Figura 20. Modelo E-R · Cumplimiento legal, ajustes y auditoría](diagramas/03b-er-cumplimiento.png)

*Figura 20. Modelo E-R · Cumplimiento legal, ajustes y auditoría*

![Figura 21. Modelo E-R · Perfil, avatar y armario](diagramas/04-er-perfil-armario.png)

*Figura 21. Modelo E-R · Perfil, avatar y armario*

![Figura 22. Modelo E-R · Catálogos](diagramas/05-er-catalogos.png)

*Figura 22. Modelo E-R · Catálogos*

![Figura 23. Modelo E-R · Outfits, modo tienda y aprendizaje](diagramas/06-er-outfits-tienda.png)

*Figura 23. Modelo E-R · Outfits, modo tienda y aprendizaje*

![Figura 24. Modelo E-R · Negocio y plataforma](diagramas/07-er-negocio.png)

*Figura 24. Modelo E-R · Negocio y plataforma*


## 5.4 Modelo relacional

Notación: **clave primaria** subrayada y en negrita; *clave foránea* en cursiva con la tabla a la que apunta.


### Módulo 1 · Usuarios, seguridad y cumplimiento

- **users** (<u>id</u>, public_id, email, password_hash, display_name, birth_date, fashion_preference, locale, timezone, country_code, status, email_verified_at, last_login_at, failed_login_attempts, locked_until, created_at, updated_at, deleted_at)
- **roles** (<u>id</u>, name, description)
- **user_roles** (<u>user_id</u>, <u>role_id</u>)
- **user_identities** (<u>id</u>, *user_id* → users, provider, provider_subject, created_at)
- **refresh_tokens** (<u>id</u>, *user_id* → users, token_hash, family_id, expires_at, revoked_at, *replaced_by_id* → refresh_tokens, user_agent, created_at)
- **verification_tokens** (<u>id</u>, *user_id* → users, token_hash, purpose, expires_at, used_at, created_at)
- **legal_documents** (<u>id</u>, doc_type, version, locale, url, content_hash, published_at, is_current)
- **user_consents** (<u>id</u>, *user_id* → users, consent_type, granted, *legal_document_id* → legal_documents, source, user_agent, created_at)
- **user_settings** (<u>user_id</u>, theme, notifications_email, notifications_push, weather_enabled, weather_city, weather_lat, weather_lon, colorblind_mode, updated_at)
- **audit_logs** (<u>id</u>, *user_id* → users, actor_type, action, entity_type, entity_id, metadata, ip_hash, created_at)
- **gdpr_requests** (<u>id</u>, *user_id* → users, email_hash, request_type, status, export_file_key, requested_at, due_at, completed_at, notes)
- **notifications** (<u>id</u>, *user_id* → users, type, title_key, payload, read_at, created_at)


### Módulo 2 · Perfil de estilo y avatar

- **user_profiles** (<u>user_id</u>, height_cm, body_shape, skin_undertone, color_season, preferred_fit, top_size, bottom_size, shoe_size_eu, budget_level, onboarding_completed_at, updated_at)
- **user_photos** (<u>id</u>, public_id, *user_id* → users, photo_type, storage_key, mime_type, width_px, height_px, size_bytes, sha256, created_at)
- **avatars** (<u>id</u>, *user_id* → users, avatar_type, *base_photo_id* → user_photos, body_template, skin_tone_hex, hair_style, hair_color_hex, config, is_active, created_at, updated_at)


### Módulo 3 · Catálogos

- **categories** (<u>id</u>, *parent_id* → categories, code, slot, layer_level, target, default_formality, default_warmth, sort_order, is_active)
- **colors** (<u>id</u>, code, hex, family, is_neutral, sort_order)
- **patterns** (<u>id</u>, code, boldness)
- **materials** (<u>id</u>, code, warmth)
- **styles** (<u>id</u>, code, sort_order)
- **occasions** (<u>id</u>, code, min_formality, max_formality, icon, sort_order)
- **brands** (<u>id</u>, name, created_at)
- **essential_items** (<u>id</u>, code, *category_id* → categories, *color_id* → colors, *pattern_id* → patterns, *style_id* → styles, target, formality, warmth, priority, is_active)


### Módulo 4 · Armario

- **garments** (<u>id</u>, public_id, *user_id* → users, *category_id* → categories, *brand_id* → brands, *pattern_id* → patterns, *material_id* → materials, name, notes, fit, formality, warmth, size_label, purchase_price, currency, purchased_on, status, archive_reason, is_favorite, times_worn, last_worn_on, source, ai_confidence, ai_analyzed_at, user_confirmed_at, created_at, updated_at)
- **garment_images** (<u>id</u>, *garment_id* → garments, image_type, storage_key, mime_type, width_px, height_px, size_bytes, created_at)
- **garment_colors** (<u>garment_id</u>, <u>color_id</u>, percentage, detected_hex, is_primary)
- **garment_styles** (<u>garment_id</u>, <u>style_id</u>)
- **garment_seasons** (<u>garment_id</u>, <u>season</u>)
- **tags** (<u>id</u>, *user_id* → users, name)
- **garment_tags** (<u>garment_id</u>, <u>tag_id</u>)


### Módulo 5 · Modo tienda

- **shop_scans** (<u>id</u>, public_id, *user_id* → users, *candidate_garment_id* → garments, store_name, price, currency, compatibility_score, new_outfits_count, similar_garments_count, verdict, analysis, decision, created_at, expires_at)


### Módulo 6 · Outfits, probador y aprendizaje

- **outfits** (<u>id</u>, public_id, *user_id* → users, name, source, status, *occasion_id* → occasions, season, target_temp_c, score, score_breakdown, explanation, algorithm_version, combination_hash, *shop_scan_id* → shop_scans, is_favorite, created_at, updated_at)
- **outfit_items** (<u>outfit_id</u>, <u>garment_id</u>, slot, layer_order)
- **outfit_feedback** (<u>id</u>, *user_id* → users, *outfit_id* → outfits, feedback_type, reason, rating, features, created_at)
- **user_preferences** (<u>id</u>, *user_id* → users, feature_type, feature_key, weight, source, interactions, updated_at)
- **calendar_entries** (<u>id</u>, *user_id* → users, *outfit_id* → outfits, entry_date, entry_type, *occasion_id* → occasions, event_name, weather_temp_c, notes, created_at, updated_at)
- **tryon_renders** (<u>id</u>, public_id, *user_id* → users, *outfit_id* → outfits, *user_photo_id* → user_photos, provider, provider_job_id, status, result_storage_key, error_code, cost_usd, ai_generated, created_at, completed_at, expires_at)
- **wardrobe_gaps** (<u>id</u>, *user_id* → users, gap_type, *essential_item_id* → essential_items, *occasion_id* → occasions, unlock_count, priority_score, status, *resolved_garment_id* → garments, computed_at)


### Módulo 7 · Negocio y plataforma

- **plans** (<u>id</u>, code, price_cents, currency, billing_interval, is_active, created_at)
- **plan_entitlements** (<u>plan_id</u>, <u>entitlement_code</u>, limit_value, is_enabled)
- **subscriptions** (<u>id</u>, *user_id* → users, *plan_id* → plans, status, provider, provider_customer_id, provider_subscription_id, current_period_start, current_period_end, cancel_at_period_end, canceled_at, created_at, updated_at)
- **payments** (<u>id</u>, *subscription_id* → subscriptions, amount_cents, currency, status, provider_payment_id, invoice_url, paid_at, created_at)
- **usage_counters** (<u>user_id</u>, <u>metric_code</u>, <u>period</u>, used)
- **feature_flags** (<u>id</u>, code, description, is_enabled, rollout_percent, updated_at)
- **ai_requests** (<u>id</u>, *user_id* → users, request_type, provider, model, status, input_tokens, output_tokens, cost_usd, latency_ms, error_code, created_at)


## 5.5 Normalización

El esquema está en **tercera forma normal (3FN)**:

- **1FN:** todos los atributos son atómicos. Los valores múltiples (colores, estilos y temporadas de una prenda) van en tablas propias (`garment_colors`, `garment_styles`, `garment_seasons`) en lugar de listas en una columna.
- **2FN:** en las tablas con clave compuesta (`garment_colors`, `outfit_items`, `usage_counters`...) cada atributo depende de la clave completa. Por ejemplo, `percentage` depende de la prenda y del color a la vez.
- **3FN:** no hay dependencias transitivas. El nombre de una categoría no se repite en `garments`: se guarda solo `category_id`. Los rangos de formalidad de una ocasión están en `occasions`.

**Desnormalizaciones conscientes**, documentadas y justificadas:

| Dato | Por qué se desnormaliza | Cómo se mantiene coherente |
|---|---|---|
| `garments.times_worn`, `last_worn_on` | Las estadísticas y la regla de rotación se consultan en cada generación de outfits. | Se actualizan en la misma transacción que registra un «me lo pongo». |
| `outfits.combination_hash` | Detectar en O(1) si una combinación ya se propuso o se rechazó. | SHA-256 de los ids ordenados, calculado al crear el outfit. |
| `outfit_feedback.features` (JSON) | Conservar qué se valoró aunque luego se borre la prenda o el outfit (historial de aprendizaje). | Copia inmutable en el momento de la valoración. |
| `outfits.score_breakdown` (JSON) | Mostrar por qué se recomendó sin recalcular. | Se guarda junto con la versión del algoritmo. |


## 5.6 Diccionario de datos

Descripción de todas las tablas y columnas, generada a partir del propio script SQL. Los valores permitidos y los rangos salen de las restricciones CHECK.


### Módulo 1 · Usuarios, seguridad y cumplimiento


#### users

Cuentas de usuario. **Fase:** F1 · MVP. **Clave primaria:** id. **Únicos:** (public_id), (email).

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `id` | BIGINT<br>AUTO_INCREMENT | No | PK |  | Identificador interno (clave primaria autoincremental). |
| `public_id` | CHAR(36) | No | UK |  | UUID expuesto en la API |
| `email` | VARCHAR(254) | No | UK |  | Email de acceso (único). |
| `password_hash` | VARCHAR(255) | Sí |  |  | BCrypt/Argon2. NULL si solo usa login social |
| `display_name` | VARCHAR(60) | No |  |  | Nombre que se muestra en la app. |
| `birth_date` | DATE | No |  |  | Solo para comprobar mayoría de edad (+18) |
| `fashion_preference` | VARCHAR(20) | No |  | BOTH | Tipo de moda que quiere ver, no el género Valores: MENSWEAR, WOMENSWEAR, BOTH. |
| `locale` | VARCHAR(10) | No |  | es-ES | Idioma y región (BCP 47, p. ej. es-ES). |
| `timezone` | VARCHAR(50) | No |  | Europe/Madrid | Zona horaria IANA del usuario. |
| `country_code` | CHAR(2) | No |  | ES | País (ISO 3166-1 alfa-2). |
| `status` | VARCHAR(30) | No |  | PENDING_VERIFICATION | Estado. Valores: PENDING_VERIFICATION, ACTIVE, SUSPENDED, PENDING_DELETION. |
| `email_verified_at` | DATETIME(6) | Sí |  |  | Fecha en que se verificó el email. |
| `last_login_at` | DATETIME(6) | Sí |  |  | Último inicio de sesión correcto. |
| `failed_login_attempts` | INT | No |  | 0 | Intentos fallidos consecutivos de inicio de sesión. |
| `locked_until` | DATETIME(6) | Sí |  |  | Bloqueo temporal por intentos fallidos |
| `created_at` | DATETIME(6) | No |  | ahora | Fecha y hora de creación (UTC). |
| `updated_at` | DATETIME(6) | No |  | ahora (auto) | Fecha y hora de la última modificación (UTC). |
| `deleted_at` | DATETIME(6) | Sí |  |  | Solicitud de baja (periodo de gracia antes del borrado físico) |


#### roles

Roles de Spring Security. **Fase:** F1 · MVP. **Clave primaria:** id. **Únicos:** (name).

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `id` | BIGINT<br>AUTO_INCREMENT | No | PK |  | Identificador interno (clave primaria autoincremental). |
| `name` | VARCHAR(30) | No | UK |  | ROLE_USER, ROLE_ADMIN |
| `description` | VARCHAR(150) | Sí |  |  | Descripción para el panel de administración. |


#### user_roles

Roles asignados a cada usuario. **Fase:** F1 · MVP. **Clave primaria:** user_id + role_id.

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `user_id` | BIGINT | No | PK<br>FK → users |  | Usuario propietario. |
| `role_id` | BIGINT | No | PK<br>FK → roles |  | Rol. |


#### user_identities

Cuentas vinculadas de proveedores OAuth2/OIDC. **Fase:** F2 · v1.5. **Clave primaria:** id. **Únicos:** (provider, provider_subject).

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `id` | BIGINT<br>AUTO_INCREMENT | No | PK |  | Identificador interno (clave primaria autoincremental). |
| `user_id` | BIGINT | No | FK → users |  | Usuario propietario. |
| `provider` | VARCHAR(20) | No | UK (comp.) |  | Proveedor externo. Valores: GOOGLE, APPLE. |
| `provider_subject` | VARCHAR(255) | No | UK (comp.) |  | Identificador del usuario en el proveedor (claim sub) |
| `created_at` | DATETIME(6) | No |  | ahora | Fecha y hora de creación (UTC). |


#### refresh_tokens

Sesiones de larga duración. **Fase:** F1 · MVP. **Clave primaria:** id. **Únicos:** (token_hash).

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `id` | BIGINT<br>AUTO_INCREMENT | No | PK |  | Identificador interno (clave primaria autoincremental). |
| `user_id` | BIGINT | No | FK → users |  | Usuario propietario. |
| `token_hash` | CHAR(64) | No | UK |  | SHA-256 del token; el token en claro nunca se guarda |
| `family_id` | CHAR(36) | No |  |  | Cadena de rotación: si se reutiliza uno revocado se revoca toda la familia |
| `expires_at` | DATETIME(6) | No |  |  | Fecha de caducidad. |
| `revoked_at` | DATETIME(6) | Sí |  |  | Fecha de revocación (NULL = vigente). |
| `replaced_by_id` | BIGINT | Sí | FK → refresh_tokens |  | Token que sustituyó a este en la rotación. |
| `user_agent` | VARCHAR(255) | Sí |  |  | Navegador o dispositivo (recortado). |
| `created_at` | DATETIME(6) | No |  | ahora | Fecha y hora de creación (UTC). |


#### verification_tokens

Tokens temporales enviados por email. **Fase:** F1 · MVP. **Clave primaria:** id. **Únicos:** (token_hash).

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `id` | BIGINT<br>AUTO_INCREMENT | No | PK |  | Identificador interno (clave primaria autoincremental). |
| `user_id` | BIGINT | No | FK → users |  | Usuario propietario. |
| `token_hash` | CHAR(64) | No | UK |  | SHA-256 del token; el token en claro nunca se guarda. |
| `purpose` | VARCHAR(30) | No |  |  | Finalidad del token. Valores: EMAIL_VERIFICATION, PASSWORD_RESET, EMAIL_CHANGE, ACCOUNT_DELETION. |
| `expires_at` | DATETIME(6) | No |  |  | Fecha de caducidad. |
| `used_at` | DATETIME(6) | Sí |  |  | Fecha en que se usó (NULL = sin usar). |
| `created_at` | DATETIME(6) | No |  | ahora | Fecha y hora de creación (UTC). |


#### legal_documents

Aviso legal, privacidad, cookies, términos.... **Fase:** F1 · MVP. **Clave primaria:** id. **Únicos:** (doc_type, version, locale).

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `id` | BIGINT<br>AUTO_INCREMENT | No | PK |  | Identificador interno (clave primaria autoincremental). |
| `doc_type` | VARCHAR(30) | No | UK (comp.) |  | Tipo de texto legal. Valores: TERMS, PRIVACY, COOKIES, AI_NOTICE, ACCEPTABLE_USE, SUBSCRIPTION_TERMS. |
| `version` | VARCHAR(20) | No | UK (comp.) |  | Versión del documento. |
| `locale` | VARCHAR(10) | No | UK (comp.) | es-ES | Idioma y región (BCP 47, p. ej. es-ES). |
| `url` | VARCHAR(500) | No |  |  | Ruta pública del texto legal. |
| `content_hash` | CHAR(64) | Sí |  |  | SHA-256 del texto publicado (prueba de qué se aceptó) |
| `published_at` | DATETIME(6) | No |  | ahora | Fecha de publicación. |
| `is_current` | BOOLEAN | No |  | FALSE | Es la versión vigente. |


#### user_consents

Historial de consentimientos RGPD. **Fase:** F1 · MVP. **Clave primaria:** id.

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `id` | BIGINT<br>AUTO_INCREMENT | No | PK |  | Identificador interno (clave primaria autoincremental). |
| `user_id` | BIGINT | No | FK → users |  | Usuario propietario. |
| `consent_type` | VARCHAR(40) | No |  |  | Tipo de consentimiento. Valores: TERMS, PRIVACY, BODY_PHOTO_PROCESSING, AI_GARMENT_ANALYSIS, VIRTUAL_TRY_ON, PERSONALIZATION, MARKETING_EMAIL, ANALYTICS. |
| `granted` | BOOLEAN | No |  |  | TRUE = otorga · FALSE = retira |
| `legal_document_id` | BIGINT | Sí | FK → legal_documents |  | Versión del texto legal aceptado. |
| `source` | VARCHAR(20) | No |  | WEB | Origen del registro. Valores: WEB, PWA, ANDROID, IOS. |
| `user_agent` | VARCHAR(255) | Sí |  |  | Navegador o dispositivo (recortado). |
| `created_at` | DATETIME(6) | No |  | ahora | Fecha y hora de creación (UTC). |


#### user_settings

Ajustes de la app por usuario. **Fase:** F1 · MVP. **Clave primaria:** user_id.

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `user_id` | BIGINT | No | PK<br>FK → users |  | Usuario propietario. |
| `theme` | VARCHAR(10) | No |  | SYSTEM | Tema visual. Valores: SYSTEM, LIGHT, DARK. |
| `notifications_email` | BOOLEAN | No |  | TRUE | Recibir avisos por email. |
| `notifications_push` | BOOLEAN | No |  | FALSE | Recibir notificaciones push. |
| `weather_enabled` | BOOLEAN | No |  | FALSE | Usar el tiempo en las recomendaciones. |
| `weather_city` | VARCHAR(100) | Sí |  |  | Ciudad para la previsión del tiempo. |
| `weather_lat` | DECIMAL(5,2) | Sí |  |  | Redondeada a 2 decimales (~1 km) por privacidad |
| `weather_lon` | DECIMAL(6,2) | Sí |  |  | Longitud redondeada a 2 decimales (~1 km). |
| `colorblind_mode` | BOOLEAN | No |  | FALSE | Muestra el nombre de cada color |
| `updated_at` | DATETIME(6) | No |  | ahora (auto) | Fecha y hora de la última modificación (UTC). |


#### audit_logs

Registro de seguridad. **Fase:** F1 · MVP. **Clave primaria:** id.

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `id` | BIGINT<br>AUTO_INCREMENT | No | PK |  | Identificador interno (clave primaria autoincremental). |
| `user_id` | BIGINT | Sí | FK → users |  | Usuario propietario. |
| `actor_type` | VARCHAR(10) | No |  | USER | Quién hace la acción: usuario, administrador o sistema. Valores: USER, ADMIN, SYSTEM. |
| `action` | VARCHAR(60) | No |  |  | LOGIN_OK, LOGIN_FAILED, PASSWORD_CHANGED, DATA_EXPORTED... |
| `entity_type` | VARCHAR(40) | Sí |  |  | Tipo de entidad afectada (garment, outfit...). |
| `entity_id` | BIGINT | Sí |  |  | Id de la entidad afectada. |
| `metadata` | JSON | Sí |  |  | Detalles adicionales en JSON, sin datos personales. |
| `ip_hash` | CHAR(64) | Sí |  |  | Hash con sal de la IP (seudonimizada) |
| `created_at` | DATETIME(6) | No |  | ahora | Fecha y hora de creación (UTC). |


#### gdpr_requests

Ejercicio de derechos de protección de datos. **Fase:** F1 · MVP. **Clave primaria:** id.

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `id` | BIGINT<br>AUTO_INCREMENT | No | PK |  | Identificador interno (clave primaria autoincremental). |
| `user_id` | BIGINT | Sí | FK → users |  | NULL tras completar una supresión |
| `email_hash` | CHAR(64) | No |  |  | Para poder acreditar que se atendió la solicitud |
| `request_type` | VARCHAR(20) | No |  |  | Tipo de solicitud. Valores: ACCESS, PORTABILITY, RECTIFICATION, ERASURE, RESTRICTION, OBJECTION. |
| `status` | VARCHAR(20) | No |  | RECEIVED | Estado. Valores: RECEIVED, IN_PROGRESS, COMPLETED, REJECTED. |
| `export_file_key` | VARCHAR(255) | Sí |  |  | Ruta del ZIP de exportación (se borra tras la descarga o a los 7 días). |
| `requested_at` | DATETIME(6) | No |  | ahora | Fecha de la solicitud. |
| `due_at` | DATETIME(6) | No |  |  | Plazo legal: 1 mes |
| `completed_at` | DATETIME(6) | Sí |  |  | Fecha en que terminó el proceso. |
| `notes` | VARCHAR(500) | Sí |  |  | Notas libres. |


#### notifications

Avisos para el usuario. **Fase:** F2 · v1.5. **Clave primaria:** id.

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `id` | BIGINT<br>AUTO_INCREMENT | No | PK |  | Identificador interno (clave primaria autoincremental). |
| `user_id` | BIGINT | No | FK → users |  | Usuario propietario. |
| `type` | VARCHAR(40) | No |  |  | OUTFIT_OF_THE_DAY, TRYON_READY, GAP_DETECTED... |
| `title_key` | VARCHAR(100) | No |  |  | Clave i18n del título |
| `payload` | JSON | Sí |  |  | Datos de la notificación en JSON. |
| `read_at` | DATETIME(6) | Sí |  |  | Fecha de lectura (NULL = no leída). |
| `created_at` | DATETIME(6) | No |  | ahora | Fecha y hora de creación (UTC). |


### Módulo 2 · Perfil de estilo y avatar


#### user_profiles

Perfil de estilo del usuario. **Fase:** F1 · MVP. **Clave primaria:** user_id.

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `user_id` | BIGINT | No | PK<br>FK → users |  | Usuario propietario. |
| `height_cm` | SMALLINT | Sí |  |  | Altura en centímetros (opcional). Rango: 100–250. |
| `body_shape` | VARCHAR(30) | Sí |  |  | Autodeclarado; nunca se infiere de las fotos Valores: RECTANGLE, TRIANGLE, INVERTED_TRIANGLE, HOURGLASS, OVAL, PREFER_NOT_TO_SAY. |
| `skin_undertone` | VARCHAR(10) | Sí |  |  | Subtono para colorimetría (cálido/frío/neutro), autodeclarado Valores: WARM, COOL, NEUTRAL. |
| `color_season` | VARCHAR(10) | Sí |  |  | Estación de color: SPRING, SUMMER, AUTUMN, WINTER Valores: SPRING, SUMMER, AUTUMN, WINTER. |
| `preferred_fit` | VARCHAR(20) | Sí |  |  | Corte preferido. Valores: SLIM, REGULAR, RELAXED, OVERSIZED. |
| `top_size` | VARCHAR(10) | Sí |  |  | Talla habitual de la parte de arriba. |
| `bottom_size` | VARCHAR(10) | Sí |  |  | Talla habitual de la parte de abajo. |
| `shoe_size_eu` | DECIMAL(3,1) | Sí |  |  | Número de calzado europeo. |
| `budget_level` | VARCHAR(10) | Sí |  |  | Presupuesto orientativo para las recomendaciones de compra. Valores: LOW, MEDIUM, HIGH. |
| `onboarding_completed_at` | DATETIME(6) | Sí |  |  | Fecha en que terminó el cuestionario inicial. |
| `updated_at` | DATETIME(6) | No |  | ahora (auto) | Fecha y hora de la última modificación (UTC). |


#### user_photos

Fotos personales (dato delicado: almacenamiento privado). **Fase:** F1 · MVP. **Clave primaria:** id. **Únicos:** (public_id).

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `id` | BIGINT<br>AUTO_INCREMENT | No | PK |  | Identificador interno (clave primaria autoincremental). |
| `public_id` | CHAR(36) | No | UK |  | Identificador público (UUID v4) que se usa en la API en lugar del id interno. |
| `user_id` | BIGINT | No | FK → users |  | Usuario propietario. |
| `photo_type` | VARCHAR(20) | No |  |  | Tipo de foto (frontal, lateral, medio cuerpo). Valores: FULL_BODY_FRONT, FULL_BODY_SIDE, HALF_BODY. |
| `storage_key` | VARCHAR(255) | No |  |  | Ruta en el almacenamiento privado (nunca pública) |
| `mime_type` | VARCHAR(30) | No |  |  | Tipo de fichero. Valores: image/jpeg, image/png, image/webp. |
| `width_px` | INT | No |  |  | Ancho de la imagen en píxeles. |
| `height_px` | INT | No |  |  | Alto de la imagen en píxeles. |
| `size_bytes` | INT | No |  |  | Tamaño del fichero en bytes. |
| `sha256` | CHAR(64) | No |  |  | Huella SHA-256 del fichero (detecta duplicados y alteraciones). |
| `created_at` | DATETIME(6) | No |  | ahora | Fecha y hora de creación (UTC). |


#### avatars

Avatar 2D o fotográfico. **Fase:** F1 · MVP. **Clave primaria:** id.

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `id` | BIGINT<br>AUTO_INCREMENT | No | PK |  | Identificador interno (clave primaria autoincremental). |
| `user_id` | BIGINT | No | FK → users |  | Usuario propietario. |
| `avatar_type` | VARCHAR(20) | No |  | ILLUSTRATED_2D | Avatar ilustrado 2D o basado en una foto real. Valores: ILLUSTRATED_2D, PHOTO_BASED. |
| `base_photo_id` | BIGINT | Sí | FK → user_photos |  | Foto base si el avatar es fotográfico |
| `body_template` | VARCHAR(30) | No |  | NEUTRAL_REGULAR | Plantilla de silueta del avatar. |
| `skin_tone_hex` | CHAR(7) | Sí |  |  | Tono de la ilustración elegido por el usuario |
| `hair_style` | VARCHAR(30) | Sí |  |  | Peinado de la ilustración. |
| `hair_color_hex` | CHAR(7) | Sí |  |  | Color del pelo de la ilustración. |
| `config` | JSON | Sí |  |  | Parámetros extra de dibujo (ampliable sin migraciones) |
| `is_active` | BOOLEAN | No |  | TRUE | Indica si el elemento está disponible. |
| `created_at` | DATETIME(6) | No |  | ahora | Fecha y hora de creación (UTC). |
| `updated_at` | DATETIME(6) | No |  | ahora (auto) | Fecha y hora de la última modificación (UTC). |


### Módulo 3 · Catálogos


#### categories

Tipos de prenda (camiseta, vaquero, zapatilla...). **Fase:** F1 · MVP. **Clave primaria:** id. **Únicos:** (code).

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `id` | BIGINT<br>AUTO_INCREMENT | No | PK |  | Identificador interno (clave primaria autoincremental). |
| `parent_id` | BIGINT | Sí | FK → categories |  | Categoría padre (grupo). |
| `code` | VARCHAR(40) | No | UK |  | Clave estable; el nombre visible sale de i18n (catalog.category.CODE) |
| `slot` | VARCHAR(20) | No |  |  | Hueco que ocupa en un outfit Valores: TOP, MIDLAYER, BOTTOM, ONE_PIECE, OUTERWEAR, FOOTWEAR, BAG, HEADWEAR, ACCESSORY. |
| `layer_level` | TINYINT | No |  | 0 | Orden de dibujo en el avatar |
| `target` | VARCHAR(12) | No |  | UNISEX | Público al que se dirige: masculino, femenino o unisex. Valores: MENSWEAR, WOMENSWEAR, UNISEX. |
| `default_formality` | TINYINT | No |  | 3 | Formalidad por defecto que se propone al crear una prenda de este tipo. Rango: 1–5. |
| `default_warmth` | TINYINT | No |  | 3 | Abrigo por defecto que se propone al crear una prenda de este tipo. Rango: 1–5. |
| `sort_order` | SMALLINT | No |  | 0 | Orden de aparición en la interfaz. |
| `is_active` | BOOLEAN | No |  | TRUE | Indica si el elemento está disponible. |


#### colors

Colores con nombre (el tono exacto detectado se guarda en garment_colors). **Fase:** F1 · MVP. **Clave primaria:** id. **Únicos:** (code).

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `id` | BIGINT<br>AUTO_INCREMENT | No | PK |  | Identificador interno (clave primaria autoincremental). |
| `code` | VARCHAR(30) | No | UK |  | Código estable en inglés; el frontend lo traduce con la clave i18n correspondiente. |
| `hex` | CHAR(7) | No |  |  | Color de referencia en hexadecimal (#RRGGBB). |
| `family` | VARCHAR(10) | No |  |  | NEUTRAL, WARM, COOL, EARTH, METALLIC Valores: NEUTRAL, WARM, COOL, EARTH, METALLIC. |
| `is_neutral` | BOOLEAN | No |  | FALSE | Combina con casi todo |
| `sort_order` | SMALLINT | No |  | 0 | Orden de aparición en la interfaz. |


#### patterns

Liso, rayas, cuadros, flores.... **Fase:** F1 · MVP. **Clave primaria:** id. **Únicos:** (code).

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `id` | BIGINT<br>AUTO_INCREMENT | No | PK |  | Identificador interno (clave primaria autoincremental). |
| `code` | VARCHAR(30) | No | UK |  | Código estable en inglés; el frontend lo traduce con la clave i18n correspondiente. |
| `boldness` | TINYINT | No |  | 0 | 0 liso · 1 sutil · 2 medio · 3 llamativo Rango: 0–3. |


#### materials

Algodón, lino, lana, cuero.... **Fase:** F1 · MVP. **Clave primaria:** id. **Únicos:** (code).

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `id` | BIGINT<br>AUTO_INCREMENT | No | PK |  | Identificador interno (clave primaria autoincremental). |
| `code` | VARCHAR(30) | No | UK |  | Código estable en inglés; el frontend lo traduce con la clave i18n correspondiente. |
| `warmth` | TINYINT | No |  | 3 | 1 muy fresco · 5 muy abrigado Rango: 1–5. |


#### styles

Casual, formal, streetwear, minimalista.... **Fase:** F1 · MVP. **Clave primaria:** id. **Únicos:** (code).

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `id` | BIGINT<br>AUTO_INCREMENT | No | PK |  | Identificador interno (clave primaria autoincremental). |
| `code` | VARCHAR(30) | No | UK |  | Código estable en inglés; el frontend lo traduce con la clave i18n correspondiente. |
| `sort_order` | SMALLINT | No |  | 0 | Orden de aparición en la interfaz. |


#### occasions

Trabajo, cita, boda, deporte.... **Fase:** F1 · MVP. **Clave primaria:** id. **Únicos:** (code).

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `id` | BIGINT<br>AUTO_INCREMENT | No | PK |  | Identificador interno (clave primaria autoincremental). |
| `code` | VARCHAR(30) | No | UK |  | Código estable en inglés; el frontend lo traduce con la clave i18n correspondiente. |
| `min_formality` | TINYINT | No |  |  | Formalidad mínima admitida en la ocasión. |
| `max_formality` | TINYINT | No |  |  | Formalidad máxima admitida en la ocasión. |
| `icon` | VARCHAR(40) | Sí |  |  | Nombre del icono (Material Symbols) |
| `sort_order` | SMALLINT | No |  | 0 | Orden de aparición en la interfaz. |


#### brands

Marcas introducidas por los usuarios. **Fase:** F1 · MVP. **Clave primaria:** id. **Únicos:** (name).

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `id` | BIGINT<br>AUTO_INCREMENT | No | PK |  | Identificador interno (clave primaria autoincremental). |
| `name` | VARCHAR(80) | No | UK |  | Nombre normalizado de la marca. |
| `created_at` | DATETIME(6) | No |  | ahora | Fecha y hora de creación (UTC). |


#### essential_items

Fondo de armario de referencia. **Fase:** F1 · MVP. **Clave primaria:** id. **Únicos:** (code).

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `id` | BIGINT<br>AUTO_INCREMENT | No | PK |  | Identificador interno (clave primaria autoincremental). |
| `code` | VARCHAR(40) | No | UK |  | Código estable en inglés; el frontend lo traduce con la clave i18n correspondiente. |
| `category_id` | BIGINT | No | FK → categories |  | Categoría de la prenda. |
| `color_id` | BIGINT | Sí | FK → colors |  | Color del catálogo. |
| `pattern_id` | BIGINT | Sí | FK → patterns |  | Estampado. |
| `style_id` | BIGINT | Sí | FK → styles |  | Estilo. |
| `target` | VARCHAR(12) | No |  | UNISEX | Público al que se dirige: masculino, femenino o unisex. Valores: MENSWEAR, WOMENSWEAR, UNISEX. |
| `formality` | TINYINT | No |  | 3 | Formalidad de 1 (deportivo) a 5 (etiqueta). Rango: 1–5. |
| `warmth` | TINYINT | No |  | 3 | Abrigo de 1 (muy fresco) a 5 (muy abrigado). Rango: 1–5. |
| `priority` | TINYINT | No |  | 3 | 1 imprescindible · 5 opcional Rango: 1–5. |
| `is_active` | BOOLEAN | No |  | TRUE | Indica si el elemento está disponible. |


### Módulo 4 · Armario


#### garments

Armario digital. **Fase:** F1 · MVP. **Clave primaria:** id. **Únicos:** (public_id).

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `id` | BIGINT<br>AUTO_INCREMENT | No | PK |  | Identificador interno (clave primaria autoincremental). |
| `public_id` | CHAR(36) | No | UK |  | Identificador público (UUID v4) que se usa en la API en lugar del id interno. |
| `user_id` | BIGINT | No | FK → users |  | Usuario propietario. |
| `category_id` | BIGINT | No | FK → categories |  | Categoría de la prenda. |
| `brand_id` | BIGINT | Sí | FK → brands |  | Marca de la prenda (opcional). |
| `pattern_id` | BIGINT | Sí | FK → patterns |  | Estampado. |
| `material_id` | BIGINT | Sí | FK → materials |  | Material principal. |
| `name` | VARCHAR(80) | Sí |  |  | Nombre que el usuario da a la prenda (opcional). |
| `notes` | VARCHAR(500) | Sí |  |  | Notas libres. |
| `fit` | VARCHAR(20) | Sí |  |  | Corte o ajuste de la prenda. Valores: SLIM, REGULAR, RELAXED, OVERSIZED. |
| `formality` | TINYINT | No |  | 3 | 1 deportivo · 3 smart casual · 5 etiqueta Rango: 1–5. |
| `warmth` | TINYINT | No |  | 3 | 1 muy fresco · 5 muy abrigado Rango: 1–5. |
| `size_label` | VARCHAR(20) | Sí |  |  | Talla de la etiqueta. |
| `purchase_price` | DECIMAL(10,2) | Sí |  |  | Precio de compra (para el coste por uso). |
| `currency` | CHAR(3) | No |  | EUR | Moneda (ISO 4217). |
| `purchased_on` | DATE | Sí |  |  | Fecha de compra. |
| `status` | VARCHAR(20) | No |  | DRAFT | Estado. Valores: DRAFT, ACTIVE, IN_LAUNDRY, ARCHIVED, CANDIDATE. |
| `archive_reason` | VARCHAR(20) | Sí |  |  | Motivo del archivo: vendida, donada, desechada o perdida. Valores: SOLD, DONATED, DISCARDED, LOST. |
| `is_favorite` | BOOLEAN | No |  | FALSE | Marcado como favorito. |
| `times_worn` | INT | No |  | 0 | Veces que se ha llevado (contador desnormalizado para estadísticas rápidas). |
| `last_worn_on` | DATE | Sí |  |  | Último día en que se llevó. |
| `source` | VARCHAR(20) | No |  | PHOTO | Origen del registro. Valores: PHOTO, MANUAL, SHOP_SCAN. |
| `ai_confidence` | DECIMAL(4,3) | Sí |  |  | Confianza global del análisis IA (0-1) Rango: 0–1. |
| `ai_analyzed_at` | DATETIME(6) | Sí |  |  | Fecha del último análisis con IA. |
| `user_confirmed_at` | DATETIME(6) | Sí |  |  | El usuario revisó los datos sugeridos |
| `created_at` | DATETIME(6) | No |  | ahora | Fecha y hora de creación (UTC). |
| `updated_at` | DATETIME(6) | No |  | ahora (auto) | Fecha y hora de la última modificación (UTC). |


#### garment_images

Ficheros de imagen de las prendas. **Fase:** F1 · MVP. **Clave primaria:** id. **Únicos:** (garment_id, image_type).

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `id` | BIGINT<br>AUTO_INCREMENT | No | PK |  | Identificador interno (clave primaria autoincremental). |
| `garment_id` | BIGINT | No | FK → garments<br>UK (comp.) |  | Prenda. |
| `image_type` | VARCHAR(20) | No | UK (comp.) |  | Original, recortada sin fondo o miniatura. Valores: ORIGINAL, CUTOUT, THUMBNAIL. |
| `storage_key` | VARCHAR(255) | No |  |  | Ruta en el almacenamiento privado. |
| `mime_type` | VARCHAR(30) | No |  |  | Tipo de fichero. Valores: image/jpeg, image/png, image/webp. |
| `width_px` | INT | No |  |  | Ancho de la imagen en píxeles. |
| `height_px` | INT | No |  |  | Alto de la imagen en píxeles. |
| `size_bytes` | INT | No |  |  | Tamaño del fichero en bytes. |
| `created_at` | DATETIME(6) | No |  | ahora | Fecha y hora de creación (UTC). |


#### garment_colors

Composición de color de la prenda. **Fase:** F1 · MVP. **Clave primaria:** garment_id + color_id.

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `garment_id` | BIGINT | No | PK<br>FK → garments |  | Prenda. |
| `color_id` | BIGINT | No | PK<br>FK → colors |  | Color del catálogo. |
| `percentage` | TINYINT | No |  | 100 | % de superficie de la prenda Rango: 1–100. |
| `detected_hex` | CHAR(7) | Sí |  |  | Tono exacto medido en la foto |
| `is_primary` | BOOLEAN | No |  | FALSE | Es el color principal de la prenda. |


#### garment_styles

Estilos a los que pertenece la prenda. **Fase:** F1 · MVP. **Clave primaria:** garment_id + style_id.

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `garment_id` | BIGINT | No | PK<br>FK → garments |  | Prenda. |
| `style_id` | BIGINT | No | PK<br>FK → styles |  | Estilo. |


#### garment_seasons

Primavera, verano, otoño, invierno. **Fase:** F1 · MVP. **Clave primaria:** garment_id + season.

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `garment_id` | BIGINT | No | PK<br>FK → garments |  | Prenda. |
| `season` | VARCHAR(10) | No | PK |  | Temporada. Valores: SPRING, SUMMER, AUTUMN, WINTER. |


#### tags

Etiquetas personales (#viaje, #regalo...). **Fase:** F2 · v1.5. **Clave primaria:** id. **Únicos:** (user_id, name).

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `id` | BIGINT<br>AUTO_INCREMENT | No | PK |  | Identificador interno (clave primaria autoincremental). |
| `user_id` | BIGINT | No | FK → users<br>UK (comp.) |  | Usuario propietario. |
| `name` | VARCHAR(40) | No | UK (comp.) |  | Texto de la etiqueta (único por usuario). |


#### garment_tags

Etiquetas asignadas a prendas. **Fase:** F2 · v1.5. **Clave primaria:** garment_id + tag_id.

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `garment_id` | BIGINT | No | PK<br>FK → garments |  | Prenda. |
| `tag_id` | BIGINT | No | PK<br>FK → tags |  | Etiqueta. |


### Módulo 5 · Modo tienda


#### shop_scans

Análisis de prendas vistas en tienda. **Fase:** F1 · MVP. **Clave primaria:** id. **Únicos:** (public_id).

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `id` | BIGINT<br>AUTO_INCREMENT | No | PK |  | Identificador interno (clave primaria autoincremental). |
| `public_id` | CHAR(36) | No | UK |  | Identificador público (UUID v4) que se usa en la API en lugar del id interno. |
| `user_id` | BIGINT | No | FK → users |  | Usuario propietario. |
| `candidate_garment_id` | BIGINT | Sí | FK → garments |  | Prenda en estado CANDIDATE creada a partir de la foto |
| `store_name` | VARCHAR(100) | Sí |  |  | Nombre de la tienda (opcional). |
| `price` | DECIMAL(10,2) | Sí |  |  | Precio en la tienda (opcional). |
| `currency` | CHAR(3) | No |  | EUR | Moneda (ISO 4217). |
| `compatibility_score` | DECIMAL(5,2) | Sí |  |  | 0-100 |
| `new_outfits_count` | INT | No |  | 0 | Outfits nuevos que permitiría crear |
| `similar_garments_count` | INT | No |  | 0 | Prendas parecidas que ya tiene |
| `verdict` | VARCHAR(20) | Sí |  |  | Veredicto del modo tienda. Valores: RECOMMENDED, CONSIDER, NOT_RECOMMENDED. |
| `analysis` | JSON | Sí |  |  | Detalle del cálculo y explicaciones |
| `decision` | VARCHAR(20) | No |  | UNDECIDED | Decisión del usuario tras el análisis. Valores: UNDECIDED, BOUGHT, DISCARDED. |
| `created_at` | DATETIME(6) | No |  | ahora | Fecha y hora de creación (UTC). |
| `expires_at` | DATETIME(6) | No |  |  | Fecha de caducidad. |


### Módulo 6 · Outfits, probador y aprendizaje


#### outfits

Conjuntos de prendas. **Fase:** F1 · MVP. **Clave primaria:** id. **Únicos:** (public_id).

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `id` | BIGINT<br>AUTO_INCREMENT | No | PK |  | Identificador interno (clave primaria autoincremental). |
| `public_id` | CHAR(36) | No | UK |  | Identificador público (UUID v4) que se usa en la API en lugar del id interno. |
| `user_id` | BIGINT | No | FK → users |  | Usuario propietario. |
| `name` | VARCHAR(80) | Sí |  |  | Nombre opcional del outfit (p. ej. «Oficina de los lunes»). |
| `source` | VARCHAR(20) | No |  | GENERATED | Origen del registro. Valores: GENERATED, MANUAL, SHOP_SCAN. |
| `status` | VARCHAR(20) | No |  | SUGGESTED | Estado. Valores: SUGGESTED, SAVED, DISCARDED. |
| `occasion_id` | BIGINT | Sí | FK → occasions |  | Ocasión. |
| `season` | VARCHAR(10) | Sí |  |  | Temporada. Valores: SPRING, SUMMER, AUTUMN, WINTER. |
| `target_temp_c` | DECIMAL(4,1) | Sí |  |  | Temperatura prevista para la que se generó el outfit. |
| `score` | DECIMAL(5,2) | Sí |  |  | Puntuación 0-100 del motor Rango: 0–100. |
| `score_breakdown` | JSON | Sí |  |  | Puntuación por criterio (color, estilo, clima...) |
| `explanation` | JSON | Sí |  |  | Claves i18n con los motivos de la recomendación |
| `algorithm_version` | VARCHAR(20) | Sí |  |  | Versión del motor que generó el outfit (para comparar versiones del algoritmo). |
| `combination_hash` | CHAR(64) | No |  |  | SHA-256 de los IDs de prenda ordenados (detecta repetidos) |
| `shop_scan_id` | BIGINT | Sí | FK → shop_scans |  | Escaneo de tienda que originó el outfit. |
| `is_favorite` | BOOLEAN | No |  | FALSE | Marcado como favorito. |
| `created_at` | DATETIME(6) | No |  | ahora | Fecha y hora de creación (UTC). |
| `updated_at` | DATETIME(6) | No |  | ahora (auto) | Fecha y hora de la última modificación (UTC). |


#### outfit_items

Composición de cada outfit. **Fase:** F1 · MVP. **Clave primaria:** outfit_id + garment_id.

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `outfit_id` | BIGINT | No | PK<br>FK → outfits |  | Outfit. |
| `garment_id` | BIGINT | No | PK<br>FK → garments |  | Prenda. |
| `slot` | VARCHAR(20) | No |  |  | Hueco que ocupa en el outfit. Valores: TOP, MIDLAYER, BOTTOM, ONE_PIECE, OUTERWEAR, FOOTWEAR, BAG, HEADWEAR, ACCESSORY. |
| `layer_order` | TINYINT | No |  | 0 | Orden de dibujo sobre el avatar. |


#### outfit_feedback

Me gusta / no me gusta / me lo he puesto. **Fase:** F1 · MVP. **Clave primaria:** id.

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `id` | BIGINT<br>AUTO_INCREMENT | No | PK |  | Identificador interno (clave primaria autoincremental). |
| `user_id` | BIGINT | No | FK → users |  | Usuario propietario. |
| `outfit_id` | BIGINT | Sí | FK → outfits |  | NULL si el outfit se borró (el aprendizaje se conserva) |
| `feedback_type` | VARCHAR(20) | No |  |  | Tipo de reacción del usuario. Valores: LIKE, DISLIKE, SAVE, WEAR, SKIP, DISCARD. |
| `reason` | VARCHAR(30) | Sí |  |  | Motivo del rechazo. Valores: COLORS, STYLE, FORMALITY, WEATHER, COMFORT, NOT_MY_STYLE, REPEATED, OTHER. |
| `rating` | TINYINT | Sí |  |  | Valoración de 1 a 5 (opcional). Rango: 1–5. |
| `features` | JSON | No |  |  | Copia de las características del outfit en ese momento |
| `created_at` | DATETIME(6) | No |  | ahora | Fecha y hora de creación (UTC). |


#### user_preferences

Modelo de gustos del usuario. **Fase:** F1 · MVP. **Clave primaria:** id. **Únicos:** (user_id, feature_type, feature_key).

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `id` | BIGINT<br>AUTO_INCREMENT | No | PK |  | Identificador interno (clave primaria autoincremental). |
| `user_id` | BIGINT | No | FK → users<br>UK (comp.) |  | Usuario propietario. |
| `feature_type` | VARCHAR(20) | No | UK (comp.) |  | Tipo de rasgo aprendido. Valores: COLOR, COLOR_PAIR, STYLE, CATEGORY, PATTERN, MATERIAL, FORMALITY, GARMENT, GARMENT_PAIR, BRAND, OCCASION. |
| `feature_key` | VARCHAR(100) | No | UK (comp.) |  | Ej.: NAVY, NAVY\|WHITE, CASUAL, 152\|318 |
| `weight` | DECIMAL(7,4) | No |  | 0 | Entre -3 y +3. Positivo = le gusta Rango: -3–3. |
| `source` | VARCHAR(10) | No |  | LEARNED | Origen del registro. Valores: EXPLICIT, LEARNED. |
| `interactions` | INT | No |  | 0 | Número de interacciones que han ajustado este peso. |
| `updated_at` | DATETIME(6) | No |  | ahora (auto) | Fecha y hora de la última modificación (UTC). |


#### calendar_entries

Agenda de looks. **Fase:** F2 · v1.5. **Clave primaria:** id.

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `id` | BIGINT<br>AUTO_INCREMENT | No | PK |  | Identificador interno (clave primaria autoincremental). |
| `user_id` | BIGINT | No | FK → users |  | Usuario propietario. |
| `outfit_id` | BIGINT | Sí | FK → outfits |  | Outfit. |
| `entry_date` | DATE | No |  |  | Día del calendario. |
| `entry_type` | VARCHAR(10) | No |  |  | Look planificado o look llevado. Valores: PLANNED, WORN. |
| `occasion_id` | BIGINT | Sí | FK → occasions |  | Ocasión. |
| `event_name` | VARCHAR(100) | Sí |  |  | Nombre del evento (opcional). |
| `weather_temp_c` | DECIMAL(4,1) | Sí |  |  | Temperatura del día. |
| `notes` | VARCHAR(500) | Sí |  |  | Notas libres. |
| `created_at` | DATETIME(6) | No |  | ahora | Fecha y hora de creación (UTC). |
| `updated_at` | DATETIME(6) | No |  | ahora (auto) | Fecha y hora de la última modificación (UTC). |


#### tryon_renders

Resultados del probador virtual. **Fase:** F2 · v1.5. **Clave primaria:** id. **Únicos:** (public_id).

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `id` | BIGINT<br>AUTO_INCREMENT | No | PK |  | Identificador interno (clave primaria autoincremental). |
| `public_id` | CHAR(36) | No | UK |  | Identificador público (UUID v4) que se usa en la API en lugar del id interno. |
| `user_id` | BIGINT | No | FK → users |  | Usuario propietario. |
| `outfit_id` | BIGINT | Sí | FK → outfits |  | Outfit. |
| `user_photo_id` | BIGINT | No | FK → user_photos |  | Foto del usuario usada como base. |
| `provider` | VARCHAR(30) | No |  |  | Proveedor externo. |
| `provider_job_id` | VARCHAR(100) | Sí |  |  | Id del trabajo en el proveedor. |
| `status` | VARCHAR(20) | No |  | PENDING | Estado. Valores: PENDING, PROCESSING, COMPLETED, FAILED, EXPIRED. |
| `result_storage_key` | VARCHAR(255) | Sí |  |  | Ruta privada de la imagen generada. |
| `error_code` | VARCHAR(60) | Sí |  |  | Código del error, si lo hubo. |
| `cost_usd` | DECIMAL(8,4) | Sí |  |  | Coste estimado de la llamada en dólares. |
| `ai_generated` | BOOLEAN | No |  | TRUE | Siempre TRUE: obliga a etiquetar la imagen (Reglamento de IA) |
| `created_at` | DATETIME(6) | No |  | ahora | Fecha y hora de creación (UTC). |
| `completed_at` | DATETIME(6) | Sí |  |  | Fecha en que terminó el proceso. |
| `expires_at` | DATETIME(6) | Sí |  |  | Fecha de caducidad. |


#### wardrobe_gaps

Qué le falta al armario. **Fase:** F1 · MVP. **Clave primaria:** id.

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `id` | BIGINT<br>AUTO_INCREMENT | No | PK |  | Identificador interno (clave primaria autoincremental). |
| `user_id` | BIGINT | No | FK → users |  | Usuario propietario. |
| `gap_type` | VARCHAR(20) | No |  |  | Básico que falta u ocasión sin cubrir. Valores: ESSENTIAL_ITEM, OCCASION_UNCOVERED. |
| `essential_item_id` | BIGINT | Sí | FK → essential_items |  | Prenda básica de referencia que falta. |
| `occasion_id` | BIGINT | Sí | FK → occasions |  | Ocasión. |
| `unlock_count` | INT | No |  | 0 | Outfits nuevos que desbloquearía |
| `priority_score` | DECIMAL(6,2) | No |  | 0 | Prioridad calculada para ordenar las sugerencias. |
| `status` | VARCHAR(20) | No |  | OPEN | Estado. Valores: OPEN, DISMISSED, RESOLVED. |
| `resolved_garment_id` | BIGINT | Sí | FK → garments |  | Prenda que cubrió el hueco. |
| `computed_at` | DATETIME(6) | No |  | ahora | Fecha del último cálculo. |


### Módulo 7 · Negocio y plataforma


#### plans

Gratis, Premium mensual, Premium anual. **Fase:** F2 · v1.5. **Clave primaria:** id. **Únicos:** (code).

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `id` | BIGINT<br>AUTO_INCREMENT | No | PK |  | Identificador interno (clave primaria autoincremental). |
| `code` | VARCHAR(30) | No | UK |  | Código estable en inglés; el frontend lo traduce con la clave i18n correspondiente. |
| `price_cents` | INT | No |  | 0 | IVA incluido |
| `currency` | CHAR(3) | No |  | EUR | Moneda (ISO 4217). |
| `billing_interval` | VARCHAR(10) | No |  | NONE | Periodicidad del cobro. Valores: NONE, MONTH, YEAR. |
| `is_active` | BOOLEAN | No |  | TRUE | Indica si el elemento está disponible. |
| `created_at` | DATETIME(6) | No |  | ahora | Fecha y hora de creación (UTC). |


#### plan_entitlements

MAX_GARMENTS, MONTHLY_TRY_ONS.... **Fase:** F2 · v1.5. **Clave primaria:** plan_id + entitlement_code.

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `plan_id` | BIGINT | No | PK<br>FK → plans |  | Plan. |
| `entitlement_code` | VARCHAR(40) | No | PK |  | Ventaja o límite del plan (MAX_GARMENTS, MONTHLY_TRY_ONS...). |
| `limit_value` | INT | Sí |  |  | NULL = ilimitado |
| `is_enabled` | BOOLEAN | No |  | TRUE | Está activado. |


#### subscriptions

Estado de la suscripción. **Fase:** F2 · v1.5. **Clave primaria:** id. **Únicos:** (provider, provider_subscription_id).

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `id` | BIGINT<br>AUTO_INCREMENT | No | PK |  | Identificador interno (clave primaria autoincremental). |
| `user_id` | BIGINT | No | FK → users |  | Usuario propietario. |
| `plan_id` | BIGINT | No | FK → plans |  | Plan. |
| `status` | VARCHAR(20) | No |  |  | Estado. Valores: TRIALING, ACTIVE, PAST_DUE, CANCELED, EXPIRED. |
| `provider` | VARCHAR(20) | No | UK (comp.) | INTERNAL | Proveedor externo. Valores: INTERNAL, STRIPE, APP_STORE, GOOGLE_PLAY. |
| `provider_customer_id` | VARCHAR(100) | Sí |  |  | Id del cliente en la pasarela de pago. |
| `provider_subscription_id` | VARCHAR(100) | Sí | UK (comp.) |  | Id de la suscripción en la pasarela. |
| `current_period_start` | DATETIME(6) | Sí |  |  | Inicio del periodo de facturación actual. |
| `current_period_end` | DATETIME(6) | Sí |  |  | Fin del periodo de facturación actual. |
| `cancel_at_period_end` | BOOLEAN | No |  | FALSE | La suscripción se cancelará al final del periodo pagado. |
| `canceled_at` | DATETIME(6) | Sí |  |  | Fecha de cancelación. |
| `created_at` | DATETIME(6) | No |  | ahora | Fecha y hora de creación (UTC). |
| `updated_at` | DATETIME(6) | No |  | ahora (auto) | Fecha y hora de la última modificación (UTC). |


#### payments

Historial de cobros. **Fase:** F3 · v2.0+. **Clave primaria:** id. **Únicos:** (provider_payment_id).

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `id` | BIGINT<br>AUTO_INCREMENT | No | PK |  | Identificador interno (clave primaria autoincremental). |
| `subscription_id` | BIGINT | No | FK → subscriptions |  | Suscripción. |
| `amount_cents` | INT | No |  |  | Importe en céntimos (evita errores de redondeo). |
| `currency` | CHAR(3) | No |  | EUR | Moneda (ISO 4217). |
| `status` | VARCHAR(20) | No |  |  | Estado. Valores: PENDING, SUCCEEDED, FAILED, REFUNDED. |
| `provider_payment_id` | VARCHAR(100) | No | UK |  | Id del cobro en la pasarela (único). |
| `invoice_url` | VARCHAR(500) | Sí |  |  | Enlace a la factura en la pasarela de pago. |
| `paid_at` | DATETIME(6) | Sí |  |  | Fecha del cobro. |
| `created_at` | DATETIME(6) | No |  | ahora | Fecha y hora de creación (UTC). |


#### usage_counters

Consumo mensual por usuario. **Fase:** F1 · MVP. **Clave primaria:** user_id + metric_code + period.

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `user_id` | BIGINT | No | PK<br>FK → users |  | Usuario propietario. |
| `metric_code` | VARCHAR(40) | No | PK |  | AI_ANALYSIS, TRY_ON, SHOP_SCAN... |
| `period` | CHAR(7) | No | PK |  | YYYY-MM |
| `used` | INT | No |  | 0 | Unidades consumidas en el periodo. |


#### feature_flags

Feature toggles. **Fase:** F1 · MVP. **Clave primaria:** id. **Únicos:** (code).

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `id` | BIGINT<br>AUTO_INCREMENT | No | PK |  | Identificador interno (clave primaria autoincremental). |
| `code` | VARCHAR(50) | No | UK |  | Código estable en inglés; el frontend lo traduce con la clave i18n correspondiente. |
| `description` | VARCHAR(200) | Sí |  |  | Descripción para el panel de administración. |
| `is_enabled` | BOOLEAN | No |  | FALSE | Está activado. |
| `rollout_percent` | TINYINT | No |  | 100 | % de usuarios que la ven Rango: 0–100. |
| `updated_at` | DATETIME(6) | No |  | ahora (auto) | Fecha y hora de la última modificación (UTC). |


#### ai_requests

Costes y errores de IA. **Fase:** F1 · MVP. **Clave primaria:** id.

| Columna | Tipo | Nulo | Clave | Por defecto | Descripción |
|---|---|---|---|---|---|
| `id` | BIGINT<br>AUTO_INCREMENT | No | PK |  | Identificador interno (clave primaria autoincremental). |
| `user_id` | BIGINT | Sí | FK → users |  | Usuario propietario. |
| `request_type` | VARCHAR(30) | No |  |  | Tipo de solicitud. Valores: GARMENT_ANALYSIS, SHOP_ANALYSIS, BACKGROUND_REMOVAL, TRY_ON, STYLE_CHAT. |
| `provider` | VARCHAR(30) | No |  |  | Proveedor externo. |
| `model` | VARCHAR(60) | Sí |  |  | Modelo de IA utilizado. |
| `status` | VARCHAR(20) | No |  |  | Estado. Valores: SUCCESS, ERROR, REFUSED, TIMEOUT, RATE_LIMITED. |
| `input_tokens` | INT | Sí |  |  | Tokens de entrada facturados. |
| `output_tokens` | INT | Sí |  |  | Tokens de salida facturados. |
| `cost_usd` | DECIMAL(10,6) | Sí |  |  | Coste estimado de la llamada en dólares. |
| `latency_ms` | INT | Sí |  |  | Tiempo de respuesta en milisegundos. |
| `error_code` | VARCHAR(60) | Sí |  |  | Código del error, si lo hubo. |
| `created_at` | DATETIME(6) | No |  | ahora | Fecha y hora de creación (UTC). |


## 5.7 Índices y rendimiento

Además de los índices de las claves primarias y únicas, cada clave foránea tiene su índice (InnoDB lo necesita para comprobar la integridad sin recorrer la tabla). Los índices compuestos se han diseñado para las consultas más frecuentes:

| Índice | Consulta que acelera |
|---|---|
| `garments (user_id, status)` | Armario activo de un usuario: es la base del motor de outfits. |
| `garments (user_id, category_id)` | Filtro del armario por tipo de prenda. |
| `outfits (user_id, status, created_at)` | Outfits guardados ordenados por fecha. |
| `outfits (user_id, combination_hash)` | Saber si una combinación ya se propuso o se rechazó. |
| `user_preferences (user_id, feature_type, feature_key)` único | Leer y actualizar (UPSERT) el peso de un rasgo. |
| `refresh_tokens (token_hash)` único | Validar un refresh token en una sola búsqueda. |
| `shop_scans (expires_at)`, `refresh_tokens (expires_at)` | Tareas nocturnas de limpieza. |
| `audit_logs (user_id, created_at)`, `(action, created_at)` | Historial de seguridad de un usuario y alertas por tipo de evento. |
| `ai_requests (request_type, created_at)` | Costes de IA por mes y tipo en el panel de administración. |

Otras medidas: paginación en todos los listados, `@EntityGraph` y `default_batch_fetch_size` para evitar el problema N+1, caché en memoria de los catálogos (cambian muy poco) y `EXPLAIN` en phpMyAdmin para revisar las consultas lentas.


## 5.8 Integridad referencial

La política de borrado de cada clave foránea sigue tres reglas:

| Política | Cuándo se usa | Claves |
|---|---|---|
| CASCADE | Datos que pertenecen a otro y no tienen sentido sin él (las prendas de un usuario, las imágenes de una prenda...). Garantiza el derecho de supresión. | 35 |
| SET NULL | Historial que debe sobrevivir al borrado del elemento (el feedback de un outfit borrado, la auditoría de un usuario eliminado). | 15 |
| RESTRICT | Catálogos y planes: no se puede borrar una categoría o un color en uso (se desactiva con `is_active`). | 11 |

> **Comprobado**
> Al borrar el usuario de demostración se eliminaron automáticamente sus 19 prendas, colores, estilos, temporadas, outfits, preferencias y consentimientos. Las filas de otros usuarios no se tocaron.


## 5.9 Datos iniciales y de demostración

| Migración | Contenido |
|---|---|
| `V1__schema.sql` | Las 45 tablas con claves, índices y restricciones. |
| `V2__seed_catalogs.sql` | 2 roles · 70 categorías (9 grupos + 61 tipos) · 32 colores · 15 estampados · 18 materiales · 13 estilos · 13 ocasiones · 31 prendas básicas · 3 planes con 21 ventajas · 7 interruptores de funciones · 5 textos legales. |
| `V100__demo_data.sql` (solo perfil `dev`) | 2 cuentas de prueba (usuario y administrador) · 19 prendas con colores, estilos y temporadas · 1 outfit guardado · preferencias iniciales. Las contraseñas de prueba están documentadas en el propio fichero. |

> **Los datos de demostración nunca van a producción**
> Están en la carpeta `db/dev`, que solo carga el perfil `dev`. El perfil `prod` solo ejecuta `db/migration`.


## 5.10 Instalación en WampServer y phpMyAdmin

> **MySQL está en el puerto 3308, no en el 3306**
> En el WampServer de este equipo hay dos gestores de bases de datos: **MariaDB 11.5.2 en el puerto 3306** (el predeterminado) y **MySQL 9.1.0 en el puerto 3308**. Outfitario usa MySQL. Si se conecta al 3306 sin darse cuenta, la aplicación estará usando MariaDB.

1. Arranca WampServer y espera a que el icono de la bandeja se ponga **verde**.
2. Clic izquierdo en el icono → **MySQL** → comprueba que la versión es 9.1.0 y el puerto 3308. Si MySQL no está activo, actívalo en el menú.
3. Abre `http://localhost/phpmyadmin`. En la pantalla de acceso elige el servidor **MySQL**, usuario `root`. En WampServer, root no tiene contraseña por defecto: **ponle una** desde *Cuentas de usuarios → root → Cambiar contraseña*.
4. Abre la pestaña **SQL**, pega el contenido de `database/00_crear_bd_y_usuario.sql`, **cambia la contraseña** del usuario `outfitario_app` y pulsa *Continuar*. Se crean la base de datos `outfitario` y el usuario de la aplicación.
5. Copia `backend/.env.example` como `backend/.env` y escribe esa misma contraseña en `DB_PASSWORD`.
6. Arranca el backend (`mvnw.cmd spring-boot:run`). **Flyway crea las 45 tablas** y carga los catálogos; en el perfil `dev` también carga los datos de demostración.
7. Recarga phpMyAdmin: verás las tablas y `flyway_schema_history`, que registra qué migraciones se han aplicado.
8. Para enseñar el modelo: base de datos `outfitario` → **Más → Diseñador**. phpMyAdmin dibuja las tablas y sus relaciones a partir de las claves foráneas.

También se pueden importar las migraciones a mano (*Importar* → `V1`, luego `V2`), pero entonces Flyway encontrará una base de datos ya llena. Lo recomendado es dejar que Flyway la cree.


## 5.11 Conexión desde Spring Boot

La configuración vive en `application.yml`. Las credenciales **no** se escriben en el fichero: llegan por variables de entorno o desde el fichero `.env`, que Spring Boot importa con `spring.config.import` y que está excluido de Git.

*backend/src/main/resources/application.yml*
```yaml
# =====================================================================
#  Outfitario · configuración común (los secretos llegan por variables de
#  entorno o por el fichero .env, que NUNCA se sube a GitHub)
# =====================================================================
spring:
  application:
    name: outfitario-backend
  config:
    import: optional:file:.env[.properties]
  profiles:
    active: ${SPRING_PROFILES_ACTIVE:dev}
  datasource:
    url: jdbc:mysql://${DB_HOST:localhost}:${DB_PORT:3308}/${DB_NAME:outfitario}?connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true&characterEncoding=UTF-8
    username: ${DB_USER:outfitario_app}
    password: ${DB_PASSWORD}
    hikari:
      maximum-pool-size: 10
  jpa:
    open-in-view: false
    hibernate:
      ddl-auto: validate          # el esquema lo crea Flyway, Hibernate solo lo comprueba
    properties:
      hibernate.jdbc.time_zone: UTC
  flyway:
    locations: classpath:db/migration
  servlet:
    multipart:
      max-file-size: 10MB
      max-request-size: 12MB

server:
  error:
    include-stacktrace: never
    include-message: never

management:
  endpoints:
    web:
      exposure:
        include: health,info

outfitario:
  security:
    jwt-secret: ${JWT_SECRET}      # Base64 de al menos 32 bytes aleatorios
    access-token-minutes: 15
  cors:
    allowed-origins: ${CORS_ORIGINS:http://localhost:4200}
  storage:
    local-dir: ${STORAGE_DIR:../outfitario-uploads}
  ai:
    provider: ${AI_PROVIDER:manual}  # manual (gratis) | claude
    model: ${AI_MODEL:claude-opus-5-5}

---
# Perfil de desarrollo: datos de demo y trazas detalladas
spring:
  config:
    activate:
      on-profile: dev
  datasource:
    url: jdbc:mysql://${DB_HOST:localhost}:${DB_PORT:3308}/${DB_NAME:outfitario}?connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true&characterEncoding=UTF-8&allowPublicKeyRetrieval=true
  flyway:
    locations: classpath:db/migration,classpath:db/dev
logging:
  level:
    com.outfitario: DEBUG

---
# Perfil de producción: conexión cifrada obligatoria
spring:
  config:
    activate:
      on-profile: prod
  datasource:
    url: jdbc:mysql://${DB_HOST}:${DB_PORT:3306}/${DB_NAME:outfitario}?connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true&characterEncoding=UTF-8&sslMode=REQUIRED
springdoc:
  api-docs:
    enabled: false        # en producción no se publica la documentación de la API
  swagger-ui:
    enabled: false
```

| Parámetro de la URL JDBC | Para qué sirve |
|---|---|
| `connectionTimeZone=UTC` + `forceConnectionTimeZoneToSession=true` | La sesión de MySQL trabaja en UTC, igual que Java (`hibernate.jdbc.time_zone=UTC`). Sin esto, `CURRENT_TIMESTAMP` guardaría la hora local y las fechas no cuadrarían. Comprobado: las filas creadas a las 16:55 de España se guardan como 14:55 UTC. |
| `characterEncoding=UTF-8` | Las tildes y la ñ viajan bien entre Java y MySQL. |
| `allowPublicKeyRetrieval=true` (solo `dev`) | MySQL 8+ usa `caching_sha2_password`; sin TLS, el driver necesita obtener la clave pública del servidor. Es aceptable en local, **nunca en producción**. |
| `sslMode=REQUIRED` (solo `prod`) | Obliga a cifrar la conexión con la base de datos. |


### Correspondencia entre tipos MySQL y Java

Con `ddl-auto: validate`, Hibernate comprueba al arrancar que cada entidad coincide con su tabla. Estas son las correspondencias usadas, **verificadas** arrancando la aplicación contra el esquema real:

| MySQL | Java | Anotación necesaria |
|---|---|---|
| BIGINT AUTO_INCREMENT | Long | `@Id @GeneratedValue(strategy = GenerationType.IDENTITY)` |
| CHAR(36), CHAR(64), CHAR(7) | String | `@JdbcTypeCode(SqlTypes.CHAR)` |
| VARCHAR + CHECK (enumerado) | enum | `@Enumerated(EnumType.STRING)` + `@JdbcTypeCode(SqlTypes.VARCHAR)` |
| TINYINT | int | `@JdbcTypeCode(SqlTypes.TINYINT)` |
| SMALLINT | short | — |
| BOOLEAN (TINYINT(1)) | boolean | — |
| DECIMAL(10,2) | BigDecimal | `@Column(precision = 10, scale = 2)` |
| DATE | LocalDate | — |
| DATETIME(6) | Instant | Zona UTC en la conexión y en Hibernate |
| JSON | Map<String, Object> | `@JdbcTypeCode(SqlTypes.JSON)` |
| Columnas con DEFAULT de la BD | cualquiera | `insertable = false, updatable = false` si las rellena MySQL |


## 5.12 Consultas de ejemplo

El fichero `database/consultas_ejemplo.sql` contiene 11 consultas útiles para la defensa: armario con colores, prendas aptas para una ocasión, perfil de estilo, prendas infrautilizadas, coste por uso, básicos que faltan, consentimientos vigentes, límites del plan, UPSERT de contadores y costes de IA. Todas se han ejecutado sobre los datos de demostración. Dos ejemplos:

*Perfil de estilo del armario*
```sql
-- 4. Perfil de estilo del armario (% de prendas por estilo)
SELECT s.code AS estilo,
       COUNT(*) AS prendas,
       ROUND(100 * COUNT(*) / (SELECT COUNT(*) FROM garments WHERE user_id = @user AND status = 'ACTIVE'), 1) AS porcentaje
FROM garment_styles gs
JOIN garments g ON g.id = gs.garment_id
JOIN styles s   ON s.id = gs.style_id
WHERE g.user_id = @user AND g.status = 'ACTIVE'
GROUP BY s.code
ORDER BY prendas DESC;
```

Resultado con los datos de demo: CASUAL 47,4 %, SMART_CASUAL 21,1 %, CLASSIC 21,1 %, MINIMALIST 15,8 %...

*Prendas básicas que faltan*
```sql
-- 7. Fondo de armario: básicos que el usuario todavía no tiene (misma categoría y color)
SELECT e.code AS basico, c.code AS categoria, col.code AS color, e.priority AS prioridad
FROM essential_items e
JOIN categories c   ON c.id = e.category_id
LEFT JOIN colors col ON col.id = e.color_id
WHERE e.is_active = TRUE
  AND e.target IN ('UNISEX', (SELECT CASE fashion_preference WHEN 'BOTH' THEN 'UNISEX' ELSE fashion_preference END FROM users WHERE id = @user))
  AND NOT EXISTS (
      SELECT 1 FROM garments g
      JOIN garment_colors gc ON gc.garment_id = g.id AND gc.is_primary = TRUE
      WHERE g.user_id = @user AND g.status = 'ACTIVE'
        AND g.category_id = e.category_id
        AND (e.color_id IS NULL OR gc.color_id = e.color_id))
ORDER BY e.priority, e.code;
```

Resultado con los datos de demo: camisa blanca (prioridad 1), gabardina beige, cinturón negro, mocasines negros, jersey azul marino... Es la base de la función «Qué me falta», que después cuantifica cuántos outfits nuevos aporta cada una (capítulo 7).


## 5.13 Copias de seguridad y restauración

**En desarrollo** (WampServer), desde una terminal:

*Copia y restauración en local*
```bash
"C:\wamp64\bin\mysql\mysql9.1.0\bin\mysqldump.exe" -u root -p --port=3308 --single-transaction --routines --databases outfitario > outfitario_backup.sql
"C:\wamp64\bin\mysql\mysql9.1.0\bin\mysql.exe" -u root -p --port=3308 < outfitario_backup.sql
```

**En producción:** copia completa diaria con `mysqldump --single-transaction` (sin bloquear la app), comprimida y **cifrada** (contiene datos personales), guardada fuera del servidor (otro proveedor de la UE) y conservada 30 días. Una vez al mes se **prueba la restauración** en una base de datos temporal: una copia que nunca se ha probado no es una copia fiable. Las imágenes del almacenamiento S3 se protegen con el versionado del bucket.


# 6. Backend: API REST con Spring Boot

> **Esqueleto verificado**
> El repositorio incluye un esqueleto del backend con las piezas más delicadas ya hechas y probadas: configuración, seguridad (login, refresh rotatorio, bloqueo), catálogo, armario (listar, ver y editar), imágenes privadas y la integración de IA intercambiable. Se ha compilado con Spring Boot 4.1.1 y Java 25 y se ha ejecutado contra MySQL 9.1. Todo el código de este capítulo procede de ese esqueleto.


## 6.1 Creación del proyecto

Se genera con **Spring Initializr** (<https://start.spring.io> o, en VS Code, con el comando *Spring Initializr: Create a Maven Project* de la extensión Spring Boot Extension Pack):

| Opción | Valor |
|---|---|
| Project · Language | Maven · Java |
| Spring Boot | 4.1.1 |
| Group · Artifact · Package | `com.outfitario` · `outfitario-backend` · `com.outfitario` |
| Packaging · Java | Jar · 25 |
| Dependencias | Spring Web · Spring Data JPA · MySQL Driver · Flyway Migration · Spring Security · OAuth2 Resource Server · Validation · Spring Boot Actuator · Lombok · Spring Boot DevTools |

Initializr ya incluye los artefactos correctos de Spring Boot 4: `spring-boot-starter-webmvc` (antes `-web`), `spring-boot-starter-flyway` + `flyway-mysql` y `spring-boot-starter-security-oauth2-resource-server`. A mano solo se añaden tres dependencias:

*backend/pom.xml (dependencias añadidas)*
```xml
		<!-- Documentación OpenAPI / Swagger UI (línea 3.x = Spring Boot 4) -->
		<dependency>
			<groupId>org.springdoc</groupId>
			<artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
			<version>3.1.1</version>
		</dependency>
		<!-- SDK oficial de la API de Claude (análisis de prendas) -->
		<dependency>
			<groupId>com.anthropic</groupId>
			<artifactId>anthropic-java</artifactId>
			<version>2.71.0</version>
		</dependency>
		<!-- Redimensionado y miniaturas (re-codifica la imagen y elimina EXIF) -->
		<dependency>
			<groupId>net.coobird</groupId>
			<artifactId>thumbnailator</artifactId>
```

> **Avisos al compilar con Java 25**
> Maven puede mostrar avisos `sun.misc.Unsafe` procedentes de Lombok. Son inofensivos y desaparecerán cuando Lombok actualice su implementación.


## 6.2 Estructura de carpetas

```text
backend/
├── .env.example                 plantilla de secretos (el .env real no se sube a Git)
├── pom.xml · mvnw · mvnw.cmd    Maven con wrapper
└── src/
    ├── main/java/com/outfitario/
    │   ├── OutfitarioBackendApplication.java
    │   ├── config/               SecurityConfig, TimeConfig, (AsyncConfig, OpenApiConfig)
    │   ├── common/               GlobalExceptionHandler, PageResponse, NotFoundException
    │   ├── auth/                 AuthController, AuthService, TokenService, RefreshToken*
    │   ├── user/                 User, Role, UserRepository (+ perfil, ajustes, RGPD)
    │   ├── catalog/              Category, Color, Style, Pattern, CatalogController
    │   ├── wardrobe/             Garment, GarmentColor, GarmentService, GarmentController
    │   ├── audit/                AuditLog, AuditLogRepository
    │   ├── outfit/               (F1) generación, feedback, calendario
    │   ├── recommendation/       (F1) OutfitEngine, ScoringRule, PreferenceLearner, GapAnalyzer
    │   ├── shop/                 (F1) modo tienda
    │   ├── tryon/                (F2) probador virtual
    │   ├── billing/              (F2) planes, límites y suscripciones
    │   ├── admin/                (F1) catálogos, flags y métricas
    │   └── integration/
    │       ├── ai/               GarmentAnalyzer, ManualGarmentAnalyzer, ClaudeGarmentAnalyzer
    │       ├── imaging/          ImageProcessor
    │       └── storage/          StorageService, LocalStorageService, SignedUrlService, MediaController
    ├── main/resources/
    │   ├── application.yml
    │   └── db/migration/ (V1, V2...)  ·  db/dev/ (V100 datos demo)
    └── test/java/com/outfitario/     GarmentTest, MediaSecurityTest, OutfitarioBackendApplicationTests
```


## 6.3 Configuración y secretos

La configuración completa está en el apartado 5.11. Los valores secretos o que cambian entre entornos se leen de variables de entorno, siguiendo el principio *12-factor*. En local se escriben en un fichero `.env` a partir de esta plantilla:

*backend/.env.example*
```properties
# =====================================================================
#  Copia este fichero como .env (en esta misma carpeta) y rellénalo.
#  .env está en .gitignore: tus contraseñas nunca llegarán a GitHub.
# =====================================================================

# --- Base de datos (MySQL de WampServer: puerto 3308; el 3306 es MariaDB) ---
DB_HOST=localhost
DB_PORT=3308
DB_NAME=outfitario
DB_USER=outfitario_app
# Usa solo caracteres ASCII (sin ñ ni tildes): este fichero se lee como .properties
DB_PASSWORD=pon_aqui_la_contrasena_de_00_crear_bd_y_usuario

# --- Firma de los JWT: 48 bytes aleatorios en Base64 ---
# Genera uno con:  node -e "console.log(require('crypto').randomBytes(48).toString('base64'))"
JWT_SECRET=

# --- Origen permitido para CORS (la app Angular) ---
CORS_ORIGINS=http://localhost:4200

# --- Inteligencia artificial: manual (gratis) | claude ---
AI_PROVIDER=manual
# Solo si AI_PROVIDER=claude. Se obtiene en la consola de Anthropic.
ANTHROPIC_API_KEY=
AI_MODEL=claude-opus-5-5

# --- Carpeta de imágenes en desarrollo ---
STORAGE_DIR=../outfitario-uploads
```


## 6.4 Ejemplo completo: el armario

Así se implementa una funcionalidad de principio a fin. El resto de módulos siguen exactamente el mismo esquema.


### Entidad con comportamiento

La entidad no es una simple bolsa de datos: protege sus propias reglas. Por ejemplo, solo se puede confirmar una prenda en borrador. Las anotaciones `@JdbcTypeCode` hacen que Hibernate valide sin errores los tipos CHAR, TINYINT y VARCHAR del esquema.

*wardrobe/Garment.java (extracto: mapeo)*
```java
@Entity
@Table(name = "garments")
@Getter
@Setter
@NoArgsConstructor
public class Garment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "public_id", nullable = false, unique = true, length = 36, updatable = false)
    private String publicId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, updatable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pattern_id")
    private Pattern pattern;

    @Column(length = 80)
    private String name;

    @Column(length = 500)
    private String notes;

    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(nullable = false)
    private int formality = 3;

    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(nullable = false)
    private int warmth = 3;

    @Column(name = "purchase_price", precision = 10, scale = 2)
    private BigDecimal purchasePrice;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private GarmentStatus status = GarmentStatus.DRAFT;
```

*wardrobe/Garment.java (extracto: reglas)*
```java
    // ---- Comportamiento de dominio (reglas de negocio junto a los datos) ----

    public void confirm(Instant now) {
        if (status != GarmentStatus.DRAFT) {
            throw new IllegalStateException("Solo se confirman prendas en borrador");
        }
        status = GarmentStatus.ACTIVE;
        userConfirmedAt = now;
    }

    public void markWorn(LocalDate day) {
        timesWorn++;
        if (lastWornOn == null || day.isAfter(lastWornOn)) {
            lastWornOn = day;
        }
    }
}
```


### Repositorio

*wardrobe/GarmentRepository.java*
```java
package com.outfitario.wardrobe;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface GarmentRepository extends JpaRepository<Garment, Long> {

    /** Siempre se filtra por el propietario: así un usuario nunca puede leer prendas ajenas (IDOR). */
    @EntityGraph(attributePaths = "category")
    @Query("""
            select g from Garment g
            where g.user.publicId = :userPublicId
              and (:status is null or g.status = :status)
              and (:categoryCode is null or g.category.code = :categoryCode)
            """)
    Page<Garment> search(@Param("userPublicId") String userPublicId,
                         @Param("status") GarmentStatus status,
                         @Param("categoryCode") String categoryCode,
                         Pageable pageable);

    Optional<Garment> findByPublicIdAndUser_PublicId(String publicId, String userPublicId);
}
```


### DTO

*wardrobe/GarmentDtos.java*
```java
package com.outfitario.wardrobe;

import com.outfitario.catalog.Slot;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** DTOs como records: inmutables y sin exponer las entidades JPA en la API. */
public final class GarmentDtos {

    private GarmentDtos() {}

    public record ColorDto(String code, String hex, int percentage, boolean primary) {}

    public record GarmentResponse(
            String id,
            String name,
            String categoryCode,
            Slot slot,
            GarmentStatus status,
            int formality,
            int warmth,
            boolean favorite,
            int timesWorn,
            List<ColorDto> colors,
            Set<String> styles,
            Set<Season> seasons) {

        public static GarmentResponse from(Garment g) {
            return new GarmentResponse(
                    g.getPublicId(),
                    g.getName(),
                    g.getCategory().getCode(),
                    g.getCategory().getSlot(),
                    g.getStatus(),
                    g.getFormality(),
                    g.getWarmth(),
                    g.isFavorite(),
                    g.getTimesWorn(),
                    g.getColors().stream()
                            .sorted(Comparator.comparingInt(GarmentColor::getPercentage).reversed())
                            .map(c -> new ColorDto(c.getColor().getCode(), c.getColor().getHex(),
                                    c.getPercentage(), c.isPrimary()))
                            .toList(),
                    g.getStyles().stream().map(s -> s.getCode()).collect(Collectors.toSet()),
                    Set.copyOf(g.getSeasons()));
        }
    }

    /** PATCH parcial: los campos null no se modifican. */
    public record GarmentUpdateRequest(
            @Size(max = 80) String name,
            @Size(max = 500) String notes,
            @Min(1) @Max(5) Integer formality,
            @Min(1) @Max(5) Integer warmth,
            Boolean favorite,
            Set<Season> seasons,
            Boolean confirm) {}
}
```


### Servicio

*wardrobe/GarmentService.java*
```java
package com.outfitario.wardrobe;

import com.outfitario.common.NotFoundException;
import com.outfitario.common.PageResponse;
import com.outfitario.wardrobe.GarmentDtos.GarmentResponse;
import com.outfitario.wardrobe.GarmentDtos.GarmentUpdateRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class GarmentService {

    private final GarmentRepository garmentRepository;
    private final Clock clock;

    @Transactional(readOnly = true)
    public PageResponse<GarmentResponse> list(String userPublicId, GarmentStatus status,
                                              String categoryCode, Pageable pageable) {
        return PageResponse.of(garmentRepository.search(userPublicId, status, categoryCode, pageable)
                .map(GarmentResponse::from));
    }

    @Transactional(readOnly = true)
    public GarmentResponse get(String userPublicId, String garmentId) {
        return GarmentResponse.from(findOwned(userPublicId, garmentId));
    }

    @Transactional
    public GarmentResponse update(String userPublicId, String garmentId, GarmentUpdateRequest req) {
        Garment g = findOwned(userPublicId, garmentId);
        if (req.name() != null) g.setName(req.name().strip());
        if (req.notes() != null) g.setNotes(req.notes().strip());
        if (req.formality() != null) g.setFormality(req.formality());
        if (req.warmth() != null) g.setWarmth(req.warmth());
        if (req.favorite() != null) g.setFavorite(req.favorite());
        if (req.seasons() != null) {
            g.getSeasons().clear();
            g.getSeasons().addAll(req.seasons());
        }
        if (Boolean.TRUE.equals(req.confirm())) g.confirm(Instant.now(clock));
        return GarmentResponse.from(g);   // los cambios se guardan al cerrar la transacción
    }

    private Garment findOwned(String userPublicId, String garmentId) {
        // 404 tanto si no existe como si es de otro usuario: no se revela su existencia
        return garmentRepository.findByPublicIdAndUser_PublicId(garmentId, userPublicId)
                .orElseThrow(() -> new NotFoundException("garment.notFound"));
    }
}
```


### Controlador

*wardrobe/GarmentController.java*
```java
package com.outfitario.wardrobe;

import com.outfitario.common.PageResponse;
import com.outfitario.wardrobe.GarmentDtos.GarmentResponse;
import com.outfitario.wardrobe.GarmentDtos.GarmentUpdateRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/garments")
@RequiredArgsConstructor
public class GarmentController {

    private final GarmentService garmentService;

    @GetMapping
    public PageResponse<GarmentResponse> list(@AuthenticationPrincipal Jwt jwt,
                                              @RequestParam(required = false) GarmentStatus status,
                                              @RequestParam(required = false) String category,
                                              @PageableDefault(size = 30, sort = "createdAt", direction = Sort.Direction.DESC)
                                              Pageable pageable) {
        return garmentService.list(jwt.getSubject(), status, category, pageable);
    }

    @GetMapping("/{id}")
    public GarmentResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        return garmentService.get(jwt.getSubject(), id);
    }

    @PatchMapping("/{id}")
    public GarmentResponse update(@AuthenticationPrincipal Jwt jwt, @PathVariable String id,
                                  @Valid @RequestBody GarmentUpdateRequest request) {
        return garmentService.update(jwt.getSubject(), id, request);
    }
}
```

El usuario se obtiene del token (`jwt.getSubject()` es su UUID público), **nunca** de un parámetro de la petición. Por eso un usuario no puede pedir el armario de otro aunque cambie la URL.


## 6.5 Convenciones de la API

| Aspecto | Convención |
|---|---|
| Ruta base y versión | `/api/v1/...`. Un cambio incompatible crearía `/api/v2` sin romper las apps instaladas. |
| Formato | JSON en UTF-8; propiedades en camelCase; nunca se devuelven entidades JPA, siempre DTO. |
| Identificadores | UUID públicos (`id` en el JSON = `public_id` en la BD). |
| Fechas | ISO-8601 en UTC (`2026-11-20T09:30:00Z`); días como `2026-11-20`. |
| Paginación | `?page=0&size=30&sort=createdAt,desc` → `{ content, page, size, totalElements, totalPages }`. |
| Errores | RFC 9457 (`application/problem+json`) con `type`, `title`, `status`, `messageKey` (clave i18n) y, en validaciones, `errors[]` con el campo y la regla. |
| Idioma | Los textos visibles los traduce el frontend; la API devuelve códigos y claves. |
| Operaciones largas | `202 Accepted` + id del trabajo + consulta del estado (probador, exportación). |
| Subida de ficheros | `multipart/form-data`, máximo 10 MB por fichero. |

| Código HTTP | Cuándo |
|---|---|
| 200 OK · 201 Created · 204 No Content | Lectura o modificación correcta · recurso creado · borrado o logout |
| 202 Accepted | Trabajo asíncrono aceptado |
| 400 Bad Request | Datos no válidos (con la lista de campos erróneos) |
| 401 Unauthorized | Sin token, token caducado o manipulado, credenciales incorrectas |
| 403 Forbidden | Autenticado pero sin permiso (rol, origen no permitido, URL firmada no válida) |
| 404 Not Found | No existe o **no es tuyo** (no se distingue a propósito) |
| 409 Conflict | Transición de estado no válida (p. ej. confirmar dos veces) |
| 413 · 415 | Fichero demasiado grande · formato no admitido |
| 429 Too Many Requests | Cuenta bloqueada temporalmente, límite de peticiones o cuota del plan |
| 500 Internal Server Error | Error inesperado (sin detalles internos en la respuesta; sí en el log) |

*common/GlobalExceptionHandler.java*
```java
package com.outfitario.common;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.context.request.WebRequest;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.net.URI;
import java.util.Map;

/**
 * Errores en formato estándar RFC 9457 (application/problem+json).
 * Los errores de validación de Spring MVC los resuelve la clase padre con el mismo formato.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    /** 400 con la lista de campos erróneos para que el formulario los marque. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail pd = problem(HttpStatus.BAD_REQUEST, "validation", "error.validation");
        pd.setProperty("errors", ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> Map.of("field", fe.getField(), "code", String.valueOf(fe.getCode())))
                .toList());
        return ResponseEntity.badRequest().body(pd);
    }

    @ExceptionHandler(NotFoundException.class)
    ProblemDetail notFound(NotFoundException ex) {
        return problem(HttpStatus.NOT_FOUND, "not-found", ex.getMessage());
    }

    @ExceptionHandler({BadCredentialsException.class, DisabledException.class})
    ProblemDetail badCredentials() {
        // Mismo mensaje para email inexistente, contraseña errónea o cuenta sin verificar
        return problem(HttpStatus.UNAUTHORIZED, "invalid-credentials", "auth.invalidCredentials");
    }

    @ExceptionHandler(LockedException.class)
    ProblemDetail locked() {
        return problem(HttpStatus.TOO_MANY_REQUESTS, "account-locked", "auth.temporarilyLocked");
    }

    @ExceptionHandler(IllegalStateException.class)
    ProblemDetail conflict(IllegalStateException ex) {
        return problem(HttpStatus.CONFLICT, "conflict", "error.invalidState");
    }

    private static ProblemDetail problem(HttpStatus status, String type, String messageKey) {
        ProblemDetail pd = ProblemDetail.forStatus(status);
        pd.setType(URI.create("urn:outfitario:problem:" + type));
        pd.setTitle(status.getReasonPhrase());
        pd.setProperty("messageKey", messageKey);   // el frontend lo traduce con i18n
        return pd;
    }
}
```


## 6.6 Catálogo de endpoints

Todas las rutas cuelgan de `/api/v1`. «Acceso» indica quién puede llamarlas: **Público** (sin sesión), **Cookie** (refresh token), **Usuario** (JWT), **Premium** (JWT + plan), **Admin** (ROLE_ADMIN) o **Firma** (URL o webhook firmados). La columna «Estado» indica qué está ya hecho en el esqueleto.


### Autenticación

| Método | Ruta | Descripción | Acceso | Fase | Estado |
|---|---|---|---|---|---|
| POST | /auth/register | Registro (+18) y envío del email de verificación | Público | F1 | Pendiente |
| POST | /auth/verify-email | Verificar el email con el token recibido | Público | F1 | Pendiente |
| POST | /auth/login | Inicio de sesión: access token en el cuerpo y refresh token en cookie HttpOnly | Público | F1 | ✔ Hecho |
| POST | /auth/refresh | Renueva el access token y rota la cookie | Cookie | F1 | ✔ Hecho |
| POST | /auth/logout | Revoca el refresh token y borra la cookie | Cookie | F1 | ✔ Hecho |
| POST | /auth/forgot-password | Envía un enlace para restablecer la contraseña (respuesta siempre igual) | Público | F1 | Pendiente |
| POST | /auth/reset-password | Nueva contraseña con el token del email | Público | F1 | Pendiente |
| GET | /auth/oauth2/google | Inicio de sesión con Google | Público | F2 | Pendiente |


### Cuenta y privacidad

| Método | Ruta | Descripción | Acceso | Fase | Estado |
|---|---|---|---|---|---|
| GET | /me | Datos de la cuenta | Usuario | F1 | Pendiente |
| PATCH | /me | Cambiar nombre, idioma o tipo de moda | Usuario | F1 | Pendiente |
| PUT | /me/password | Cambiar la contraseña (pide la actual; cierra el resto de sesiones) | Usuario | F1 | Pendiente |
| GET · PUT | /me/profile | Perfil de estilo | Usuario | F1 | Pendiente |
| GET · PUT | /me/settings | Ajustes de la app | Usuario | F1 | Pendiente |
| GET | /me/consents | Estado actual de cada consentimiento | Usuario | F1 | Pendiente |
| PUT | /me/consents/{type} | Otorgar o retirar un consentimiento | Usuario | F1 | Pendiente |
| POST | /me/export | Solicitar la exportación de datos (202 Accepted) | Usuario | F1 | Pendiente |
| GET | /me/export/{id} | Estado y enlace firmado del ZIP | Usuario | F1 | Pendiente |
| DELETE | /me | Solicitar la baja (pide la contraseña): PENDING_DELETION | Usuario | F1 | Pendiente |
| POST | /me/cancel-deletion | Cancelar la baja dentro del plazo | Usuario | F1 | Pendiente |
| GET | /me/stats | Estadísticas de estilo y uso | Usuario | F1 | Pendiente |


### Fotos y avatar

| Método | Ruta | Descripción | Acceso | Fase | Estado |
|---|---|---|---|---|---|
| POST | /me/photos | Subir una foto corporal (requiere el consentimiento BODY_PHOTO_PROCESSING) | Usuario | F1 | Pendiente |
| GET | /me/photos | Listar mis fotos (con URL firmada) | Usuario | F1 | Pendiente |
| DELETE | /me/photos/{id} | Borrar una foto y sus imágenes del probador | Usuario | F1 | Pendiente |
| GET · PUT | /avatar | Consultar y configurar el avatar 2D | Usuario | F1 | Pendiente |


### Catálogos

| Método | Ruta | Descripción | Acceso | Fase | Estado |
|---|---|---|---|---|---|
| GET | /catalog/categories | Categorías activas (cacheable) | Público | F1 | ✔ Hecho |
| GET | /catalog/colors · /patterns · /materials · /styles · /occasions | Resto de catálogos | Público | F1 | Pendiente |


### Armario

| Método | Ruta | Descripción | Acceso | Fase | Estado |
|---|---|---|---|---|---|
| GET | /garments | Listar prendas con filtros (status, category) y paginación | Usuario | F1 | ✔ Hecho |
| POST | /garments | Alta con foto (multipart): crea un borrador con datos sugeridos | Usuario | F1 | Pendiente |
| GET | /garments/{id} | Detalle de una prenda propia (404 si es de otro usuario) | Usuario | F1 | ✔ Hecho |
| PATCH | /garments/{id} | Editar y confirmar una prenda (cambios parciales validados) | Usuario | F1 | ✔ Hecho |
| DELETE | /garments/{id} | Eliminar una prenda y sus imágenes | Usuario | F1 | Pendiente |
| PUT | /garments/{id}/image | Sustituir la foto | Usuario | F1 | Pendiente |
| POST | /garments/{id}/reanalyze | Repetir el análisis con IA | Usuario | F1 | Pendiente |
| POST | /garments/{id}/worn | Registrar que se ha llevado (fecha) | Usuario | F1 | Pendiente |
| GET | /garments/{id}/outfits | Outfits en los que aparece la prenda | Usuario | F1 | Pendiente |


### Outfits

| Método | Ruta | Descripción | Acceso | Fase | Estado |
|---|---|---|---|---|---|
| POST | /outfits/generate | Generar outfits (ocasión, fecha, número, prendas fijadas o excluidas) | Usuario | F1 | Pendiente |
| GET | /outfits | Listar outfits (por defecto los guardados) | Usuario | F1 | Pendiente |
| GET | /outfits/today | Outfit del día | Usuario | F1 | Pendiente |
| GET | /outfits/{id} | Detalle con prendas, puntuación y motivos | Usuario | F1 | Pendiente |
| POST | /outfits | Crear un outfit a mano | Usuario | F1 | Pendiente |
| PATCH | /outfits/{id} | Renombrar, guardar o marcar como favorito | Usuario | F1 | Pendiente |
| DELETE | /outfits/{id} | Eliminar un outfit | Usuario | F1 | Pendiente |
| POST | /outfits/{id}/feedback | Valorar: LIKE, DISLIKE (+ motivo), SAVE, WEAR, SKIP | Usuario | F1 | Pendiente |
| POST | /outfits/{id}/try-on | Probador virtual (202 Accepted + id del trabajo) | Premium | F2 | Pendiente |
| GET | /try-on/{id} | Estado y resultado del probador | Premium | F2 | Pendiente |


### Qué me falta y calendario

| Método | Ruta | Descripción | Acceso | Fase | Estado |
|---|---|---|---|---|---|
| GET | /insights/gaps | Básicos que faltan, con los outfits que desbloquean | Usuario | F1 | Pendiente |
| POST | /insights/gaps/{id}/dismiss | Descartar una sugerencia | Usuario | F1 | Pendiente |
| GET | /insights/underused | Prendas olvidadas | Usuario | F1 | Pendiente |
| GET | /insights/occasions | Cobertura de ocasiones | Usuario | F1 | Pendiente |
| GET · POST | /calendar | Consultar (rango de fechas) y crear entradas | Usuario | F2 | Pendiente |
| PATCH · DELETE | /calendar/{id} | Modificar o borrar una entrada | Usuario | F2 | Pendiente |


### Modo tienda

| Método | Ruta | Descripción | Acceso | Fase | Estado |
|---|---|---|---|---|---|
| POST | /shop-scans | Analizar una prenda de una tienda (multipart + precio) | Usuario | F1 | Pendiente |
| GET | /shop-scans | Historial de escaneos | Usuario | F1 | Pendiente |
| GET | /shop-scans/{id} | Veredicto, motivos, outfits y prendas parecidas | Usuario | F1 | Pendiente |
| POST | /shop-scans/{id}/purchase | La he comprado: la candidata pasa al armario | Usuario | F1 | Pendiente |
| DELETE | /shop-scans/{id} | Descartar el escaneo | Usuario | F1 | Pendiente |


### Ficheros, textos legales y tiempo

| Método | Ruta | Descripción | Acceso | Fase | Estado |
|---|---|---|---|---|---|
| GET | /media?key&exp&sig | Imagen privada con URL firmada y caducidad | Firma | F1 | ✔ Hecho |
| GET | /legal/{type} | Texto legal vigente en el idioma pedido | Público | F1 | Pendiente |
| GET | /weather?date | Previsión para la ubicación guardada (con caché) | Usuario | F2 | Pendiente |


### Planes y pagos

| Método | Ruta | Descripción | Acceso | Fase | Estado |
|---|---|---|---|---|---|
| GET | /plans | Planes y ventajas | Público | F2 | Pendiente |
| GET | /me/subscription | Mi suscripción | Usuario | F2 | Pendiente |
| POST | /billing/checkout | Iniciar el pago en la pasarela | Usuario | F2 | Pendiente |
| POST | /billing/portal | Abrir el portal de cliente (facturas, cancelar) | Usuario | F2 | Pendiente |
| POST | /billing/webhook | Avisos de la pasarela (firma verificada) | Firma | F2 | Pendiente |
| GET · PATCH | /notifications · /notifications/{id}/read | Notificaciones | Usuario | F2 | Pendiente |


### Administración

| Método | Ruta | Descripción | Acceso | Fase | Estado |
|---|---|---|---|---|---|
| GET | /admin/users | Buscar usuarios (sin datos sensibles) | Admin | F1 | Pendiente |
| PATCH | /admin/users/{id}/status | Suspender o reactivar una cuenta | Admin | F1 | Pendiente |
| GET · POST · PATCH | /admin/catalog/{tipo} | Gestionar catálogos | Admin | F1 | Pendiente |
| GET · PATCH | /admin/feature-flags | Ver y cambiar interruptores de funciones | Admin | F1 | Pendiente |
| GET | /admin/metrics · /admin/ai-usage | Métricas de uso y costes de IA | Admin | F1 | Pendiente |
| GET | /actuator/health | Estado del servicio (fuera de /api/v1) | Público | F1 | ✔ Hecho |

La documentación interactiva (OpenAPI 3.1) se genera sola con springdoc y se consulta en `http://localhost:8080/swagger-ui/index.html`. En producción está desactivada.


## 6.7 Seguridad: Spring Security, JWT y refresh token


### Diseño

- **Access token (JWT HS256) de 15 minutos**, firmado con una clave de 256 bits o más que solo conoce el servidor. Contiene el UUID público (`sub`), los roles y las fechas. Se envía en `Authorization: Bearer`. El frontend lo guarda **solo en memoria**.
- **Refresh token opaco de 30 días** (256 bits aleatorios) en una cookie `HttpOnly; Secure; SameSite=Strict; Path=/api/v1/auth`. JavaScript no puede leerlo y el navegador no lo envía desde otras webs. En la BD solo se guarda su hash SHA-256.
- **Rotación con detección de robo:** cada renovación invalida el token usado y emite otro de la misma «familia». Si alguien reutiliza uno ya usado, se revoca la familia entera y hay que volver a iniciar sesión.
- **Contraseñas** con BCrypt (coste 12). **Bloqueo** de 15 minutos tras 5 fallos seguidos. **Mismo mensaje de error** si el email no existe o la contraseña es incorrecta, para no revelar qué cuentas existen.
- **CORS** limitado al origen de la app; **comprobación de Origin** en los endpoints que usan la cookie, como defensa extra frente a CSRF.

*config/SecurityConfig.java*
```java
package com.outfitario.config;

import com.outfitario.user.Role;
import com.outfitario.user.UserRepository;
import com.outfitario.user.UserStatus;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.time.Instant;
import java.util.Base64;
import java.util.List;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http) throws Exception {
        http
            // API sin estado con Bearer token: no hay cookie de sesión que proteger con CSRF.
            // (El endpoint de refresh, que sí usa cookie, se protege con SameSite=Strict y comprobación de Origin.)
            .csrf(csrf -> csrf.disable())
            .cors(Customizer.withDefaults())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.POST, "/api/v1/auth/register", "/api/v1/auth/login",
                        "/api/v1/auth/refresh", "/api/v1/auth/logout", "/api/v1/auth/verify-email",
                        "/api/v1/auth/forgot-password", "/api/v1/auth/reset-password").permitAll()
                // /media no lleva JWT (una etiqueta <img> no puede enviarlo): la protege la firma HMAC de la URL
                .requestMatchers(HttpMethod.GET, "/api/v1/catalog/**", "/api/v1/legal/**", "/api/v1/media",
                        "/actuator/health", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated())
            .oauth2ResourceServer(oauth -> oauth
                .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())));
        return http.build();
    }

    /** Clave HMAC-SHA256 a partir del secreto en Base64 (mínimo 256 bits). */
    @Bean
    SecretKey jwtSigningKey(@Value("${outfitario.security.jwt-secret}") String base64Secret) {
        byte[] bytes = Base64.getDecoder().decode(base64Secret);
        if (bytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET debe tener al menos 32 bytes (256 bits)");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey jwtSigningKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(jwtSigningKey));
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey jwtSigningKey) {
        return NimbusJwtDecoder.withSecretKey(jwtSigningKey).macAlgorithm(MacAlgorithm.HS256).build();
    }

    /** Lee el claim "roles" del token (ya vienen con el prefijo ROLE_). */
    private JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName("roles");
        roles.setAuthorityPrefix("");
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(roles);
        return converter;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    UserDetailsService userDetailsService(UserRepository users) {
        return email -> users.findByEmailIgnoreCase(email)
                .map(u -> org.springframework.security.core.userdetails.User.withUsername(u.getEmail())
                        .password(u.getPasswordHash() == null ? "" : u.getPasswordHash())
                        .authorities(u.getRoles().stream().map(Role::getName).toArray(String[]::new))
                        .disabled(u.getStatus() != UserStatus.ACTIVE)
                        .accountLocked(u.isLocked(Instant.now()))
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("not found"));
    }

    @Bean
    AuthenticationManager authenticationManager(UserDetailsService uds, PasswordEncoder encoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(uds);
        provider.setPasswordEncoder(encoder);
        return new ProviderManager(provider);
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(@Value("${outfitario.cors.allowed-origins}") List<String> origins) {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(origins);                  // nunca "*" con credenciales
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept-Language"));
        cors.setAllowCredentials(true);                   // necesario para la cookie del refresh token
        cors.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", cors);
        return source;
    }
}
```

*auth/TokenService.java*
```java
package com.outfitario.auth;

import com.outfitario.user.Role;
import com.outfitario.user.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
public class TokenService {

    public record AccessToken(String value, Instant expiresAt) {}

    private final JwtEncoder encoder;
    private final Clock clock;
    private final long accessTokenMinutes;

    public TokenService(JwtEncoder encoder, Clock clock,
                        @Value("${outfitario.security.access-token-minutes}") long accessTokenMinutes) {
        this.encoder = encoder;
        this.clock = clock;
        this.accessTokenMinutes = accessTokenMinutes;
    }

    /** Access token de vida corta. El "sub" es el UUID público, nunca el id interno ni el email. */
    public AccessToken issue(User user) {
        Instant now = Instant.now(clock);
        Instant expiresAt = now.plus(accessTokenMinutes, ChronoUnit.MINUTES);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("outfitario")
                .issuedAt(now)
                .expiresAt(expiresAt)
                .subject(user.getPublicId())
                .claim("roles", user.getRoles().stream().map(Role::getName).toList())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String value = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new AccessToken(value, expiresAt);
    }
}
```

*auth/RefreshTokenService.java (extracto: rotación)*
```java
    /** noRollbackFor: la revocación de la familia debe guardarse aunque se rechace la petición. */
    @Transactional(noRollbackFor = BadCredentialsException.class)
    public Rotation rotate(String rawToken, String userAgent) {
        Instant now = Instant.now(clock);
        RefreshToken current = repository.findByTokenHash(sha256(rawToken))
                .orElseThrow(() -> new BadCredentialsException("refresh.invalid"));
        if (current.getRevokedAt() != null) {
            repository.revokeFamily(current.getFamilyId(), now);   // reutilización detectada
            throw new BadCredentialsException("refresh.reused");
        }
        if (!current.isActive(now)) {
            throw new BadCredentialsException("refresh.expired");
        }
        Saved next = save(current.getUser(), current.getFamilyId(), userAgent);
        current.setRevokedAt(now);
        current.setReplacedById(next.entity().getId());
        return new Rotation(current.getUser(), next.raw());
```

*auth/AuthController.java (extracto: cookie y Origin)*
```java
    /** HttpOnly: JavaScript no puede leerla · Secure: solo HTTPS (y localhost) · SameSite=Strict: no viaja desde otras webs. */
    private static ResponseCookie cookie(String value, Duration maxAge) {
        return ResponseCookie.from(REFRESH_COOKIE, value)
                .httpOnly(true)
                .secure(true)
                .sameSite("Strict")
                .path(COOKIE_PATH)
                .maxAge(maxAge)
                .build();
    }

    /** Defensa adicional contra CSRF en los endpoints que usan la cookie. */
    private void checkOrigin(String origin) {
        if (origin != null && !allowedOrigins.contains(origin)) {
            throw new AccessDeniedException("origin.notAllowed");
        }
    }
}
```


### Pruebas realizadas sobre el esqueleto

| Prueba | Resultado obtenido |
|---|---|
| Catálogo sin sesión | 200 · 70 categorías |
| Listar prendas sin token | 401 |
| Login correcto | 200 · token Bearer de 900 s · cookie `HttpOnly; Secure; SameSite=Strict` |
| Listar prendas con token | 200 · 19 prendas paginadas |
| Administrador pide una prenda del usuario demo | 404 (no se revela que existe) |
| PATCH con formalidad 7 y nombre de 90 caracteres | 400 · `errors`: formality (Max), name (Size) |
| Ruta /admin con token de usuario | 403 |
| Token con la firma alterada | 401 |
| 5 contraseñas erróneas seguidas + 1 intento más | 401 ×5 y luego 429 (cuenta bloqueada 15 min) |
| Email inexistente | 401 con el mismo mensaje que una contraseña errónea |
| Refresh con la cookie | 200 · nueva cookie, la anterior revocada |
| Reutilizar la cookie ya usada (robo simulado) | 401 · se revoca toda la familia; la cookie nueva tampoco sirve |
| Refresh desde un origen no permitido | 403 |
| Recargar la app en el navegador | La sesión se recupera con la cookie; `localStorage` vacío; `document.cookie` no la ve |


## 6.8 Imágenes: validación, privacidad y almacenamiento

Las fotos son el dato más delicado de Outfitario, así que siguen siempre este proceso:

1. El frontend redimensiona la foto a 2048 px como máximo y la comprime (menos datos y menos coste).
2. El backend comprueba el tamaño (≤ 10 MB) y que el contenido **es de verdad una imagen**, decodificándola; la extensión o el `Content-Type` no bastan. También limita los megapíxeles para evitar «bombas de descompresión».
3. Corrige la orientación y **vuelve a codificar** la imagen en JPEG. La imagen resultante no conserva los metadatos EXIF: modelo del móvil, fecha y **ubicación GPS**.
4. Genera la miniatura de 400 px.
5. Guarda los ficheros con una **clave generada por el servidor** (`users/{uuid}/garments/{uuid}/original.jpg`), nunca con el nombre que envía el usuario. Además, comprueba que la ruta no se sale de la carpeta (*path traversal*).
6. Para mostrarlas, la API devuelve una **URL firmada con HMAC que caduca a los 10 minutos**. Así una etiqueta `<img>` puede cargarla sin enviar el JWT, y la URL no sirve si se copia más tarde o se modifica. En producción se usa la URL prefirmada de S3.
7. Al borrar una prenda, una foto o la cuenta, también se borran los ficheros.

*integration/imaging/ImageProcessor.java (extracto)*
```java
    private ProcessedImage resize(byte[] upload, int maxSide, double quality) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            BufferedImage result = Thumbnails.of(new ByteArrayInputStream(upload))
                    .size(maxSide, maxSide)          // mantiene la proporción y no amplía imágenes pequeñas
                    .useExifOrientation(true)        // fotos del móvil con la orientación correcta
                    .outputFormat("jpg")
                    .asBufferedImage();
            Thumbnails.of(result).scale(1.0).outputFormat("jpg").outputQuality(quality).toOutputStream(out);
            return new ProcessedImage(out.toByteArray(), result.getWidth(), result.getHeight());
```

*integration/storage/LocalStorageService.java (extracto)*
```java
    /** Defensa frente a path traversal: la ruta final debe quedar siempre dentro de la carpeta raíz. */
    Path resolve(String key) {
        if (key == null || !SAFE_KEY.matcher(key).matches() || key.contains("..")) {
            throw new IllegalArgumentException("Clave de almacenamiento no válida");
        }
        Path p = root.resolve(key).normalize();
        if (!p.startsWith(root)) {
            throw new IllegalArgumentException("Clave de almacenamiento no válida");
        }
        return p;
```

*integration/storage/SignedUrlService.java (extracto)*
```java
    public String sign(String key, Duration ttl) {
        long exp = Instant.now(clock).plus(ttl).getEpochSecond();
        return "/api/v1/media?key=" + URLEncoder.encode(key, StandardCharsets.UTF_8)
                + "&exp=" + exp + "&sig=" + signature(key, exp);
    }

    public boolean isValid(String key, long exp, String sig) {
        if (sig == null || Instant.now(clock).getEpochSecond() > exp) {
            return false;
        }
        // Comparación en tiempo constante para no filtrar información por el tiempo de respuesta
        return MessageDigest.isEqual(signature(key, exp).getBytes(StandardCharsets.US_ASCII),
                sig.getBytes(StandardCharsets.US_ASCII));
    }

    private String signature(String key, long exp) {
```

> **Comprobado con tests automáticos**
> - Se rechazan las claves `../secreto.txt`, `a/../../b`, `/etc/passwd`, `C:/Windows/win.ini` y la clave vacía.
> - Una URL firmada deja de valer si se cambia la imagen, si se alarga la caducidad o si han pasado más de 10 minutos.
> - Una foto de 3000×2000 con metadatos EXIF sale a 2048×1365 y **sin** el segmento EXIF; la miniatura mide 400 px.
> - Un fichero PHP disfrazado de imagen se rechaza.


## 6.9 Integración con inteligencia artificial


### Puerto y adaptadores

El análisis de prendas se define con una interfaz. La implementación se elige con la propiedad `outfitario.ai.provider` (variable `AI_PROVIDER`): con `manual` (por defecto y **gratis**) el usuario completa el formulario con los colores ya detectados; con `claude` se usa la API de Claude. Cambiar de una a otra no exige tocar ningún servicio.

*integration/ai/GarmentAnalyzer.java*
```java
package com.outfitario.integration.ai;

/**
 * Puerto de análisis de prendas. El resto de la aplicación solo conoce esta interfaz:
 * cambiar de proveedor (o trabajar gratis en modo manual) no obliga a tocar los servicios.
 */
public interface GarmentAnalyzer {

    GarmentAnalysis analyze(byte[] jpegBytes);

    /** Nombre del proveedor, para el registro de costes en ai_requests. */
    String provider();
}
```

*integration/ai/ManualGarmentAnalyzer.java*
```java
package com.outfitario.integration.ai;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Modo gratuito (por defecto): no llama a ninguna IA; los colores se detectan localmente. */
@Component
@ConditionalOnProperty(name = "outfitario.ai.provider", havingValue = "manual", matchIfMissing = true)
public class ManualGarmentAnalyzer implements GarmentAnalyzer {

    @Override
    public GarmentAnalysis analyze(byte[] jpegBytes) {
        return GarmentAnalysis.empty();
    }

    @Override
    public String provider() {
        return "manual";
    }
}
```


### Implementación con la API de Claude

Se usa el SDK oficial para Java con **salida estructurada**: el SDK genera un JSON Schema a partir del record `GarmentAnalysis` y la respuesta llega ya convertida en ese record, sin parsear texto a mano. El prompt obliga a usar solo los códigos del catálogo (que se leen de la BD) y prohíbe describir a las personas que aparezcan en la foto.

*integration/ai/ClaudeGarmentAnalyzer.java (extracto)*
```java
    private static final String SYSTEM_PROMPT = """
            Eres el clasificador de prendas de Outfitario. Analiza SOLO la prenda principal de la foto.
            Usa exclusivamente los códigos del catálogo que se te facilitan. No describas personas
            ni deduzcas datos sobre quien aparezca en la imagen. Si no hay una prenda, marca notAGarment.
            """;

    private final AnthropicClient client;
    private final String model;
    private final String catalogText;

    public ClaudeGarmentAnalyzer(@Value("${ANTHROPIC_API_KEY}") String apiKey,
                                 @Value("${outfitario.ai.model}") String model,
                                 CatalogPromptProvider catalog) {
        this.client = AnthropicOkHttpClient.builder().apiKey(apiKey).build();
        this.model = model;
        this.catalogText = catalog.validCodes();
    }

    @Override
    public GarmentAnalysis analyze(byte[] jpegBytes) {
        StructuredMessageCreateParams<GarmentAnalysis> params = MessageCreateParams.builder()
                .model(model)
                .maxTokens(4000L)
                .system(SYSTEM_PROMPT)
                .outputConfig(OutputConfig.builder().effort(OutputConfig.Effort.LOW).build())
                .outputConfig(GarmentAnalysis.class)
                .addUserMessageOfBlockParams(List.of(
                        ContentBlockParam.ofImage(ImageBlockParam.builder()
                                .source(Base64ImageSource.builder()
                                        .mediaType(Base64ImageSource.MediaType.IMAGE_JPEG)
                                        .data(Base64.getEncoder().encodeToString(jpegBytes))
                                        .build())
                                .build()),
                        ContentBlockParam.ofText("Catálogo de códigos válidos:\n" + catalogText)))
                .build();

        StructuredMessage<GarmentAnalysis> response = client.messages().create(params);

        if (response.stopReason().filter(StopReason.REFUSAL::equals).isPresent()) {
            throw new IllegalStateException("El modelo rechazó analizar la imagen");
        }
        return response.content().stream()
                .flatMap(block -> block.text().stream())
                .map(typed -> typed.text())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Respuesta sin contenido"));
```

**Comprobado:** el código compila con el SDK 2.71.0. La aplicación arranca con `AI_PROVIDER=claude` (el SDK convive sin conflictos con Spring Boot 4 y Jackson 3) y el esquema JSON generado incluye todos los campos con sus descripciones.


### Coste estimado

Una foto redimensionada a 1024 px ocupa unos 1.400 tokens. Sumando el prompt y el catálogo, la entrada son unos 2.000 tokens y la salida (JSON + razonamiento breve con esfuerzo `low`) unos 450. Con los precios públicos de octubre de 2026:

| Modelo | Precio por millón de tokens (entrada / salida) | Coste por prenda | Armario de 60 prendas |
|---|---|---|---|
| `claude-opus-5-5` (configurado por defecto) | 4 $ / 20 $ | ≈ 0,017 $ | ≈ 1,02 $ |
| `claude-sonnet-5-5` | 2 $ / 10 $ | ≈ 0,0085 $ | ≈ 0,51 $ |
| `claude-haiku-5-5` | 0,10 $ / 0,50 $ | ≈ 0,0004 $ | ≈ 0,03 $ |

El modelo se cambia con la variable `AI_MODEL`, sin tocar el código. Para la demo de clase el coste es de céntimos con cualquiera de ellos. Para el producto, la elección se basará en la calidad medida con un conjunto de fotos de prueba frente al coste. Cada llamada queda registrada en `ai_requests` (tokens, coste, latencia, resultado) y los límites del plan (`usage_counters`) impiden sorpresas. Los precios cambian: hay que comprobarlos en la web de Anthropic antes de lanzar.


### Buenas prácticas aplicadas

- **Datos mínimos:** solo se envía la foto de la prenda, redimensionada. Nunca el nombre, el email ni otros datos del usuario.
- **Consentimiento** específico (`AI_GARMENT_ANALYSIS`) y alternativa manual si no se da.
- **La IA sugiere y la persona decide:** el usuario revisa los datos antes de guardar (borrador → activa).
- **Robustez:** tiempo de espera, reintentos del SDK, tratamiento del rechazo del modelo y vuelta al modo manual si falla.
- **Control de costes:** interruptor `AI_GARMENT_ANALYSIS` para apagarlo al instante, cuotas por plan y panel de costes.
- **Proveedor:** hay que revisar y aceptar el acuerdo de tratamiento de datos (DPA) del proveedor y comprobar en sus condiciones comerciales vigentes que no usa los datos de la API para entrenar modelos (capítulo 10).


### Recorte del fondo (fase 2)

Para que las prendas se vean limpias sobre el avatar se puede quitar el fondo con **rembg**, una herramienta libre (licencia MIT) que se ejecuta en un contenedor propio con su modo servidor HTTP, sin coste por imagen y sin enviar las fotos a terceros. Se implementa como otro adaptador (`BackgroundRemover`). **Cuidado con las licencias de los modelos:** `u2net` usa licencia Apache 2.0 y se puede usar comercialmente; otros modelos populares, como los de BRIA, solo permiten uso no comercial.


## 6.10 Probador virtual (fase 2, Premium)

- Funciona de forma **asíncrona**: la petición devuelve `202 Accepted`, una tarea `@Async` llama al proveedor y la app consulta el estado (diagrama de la figura de secuencia del probador).
- Proveedor inicial: **FASHN** (API de virtual try-on). Según fuentes públicas, cuesta unos **0,075 $ por imagen** en su modelo estándar; hay que confirmarlo en su web. Se implementa tras la interfaz `TryOnProvider`, así que se puede cambiar.
- Requisitos previos: plan Premium, cuota disponible y consentimiento `VIRTUAL_TRY_ON`. Cada vez, el usuario confirma que la foto es **suya**.
- Cada imagen generada lleva una **marca visible «Imagen generada con IA»** y los metadatos de origen sintético (Reglamento de IA, art. 50). Caduca a los 30 días.
- Si el proveedor falla, el estado pasa a FAILED y se devuelve el crédito.


## 6.11 Tareas programadas y procesos en segundo plano

| Tarea | Cuándo (cron, hora de Madrid) | Qué hace |
|---|---|---|
| Limpiar borradores | Cada día a las 03:00 | Borra las prendas DRAFT con más de 7 días y sus ficheros. |
| Limpiar escaneos | Cada día a las 03:10 | Borra los escaneos caducados, sus candidatas y sus imágenes. |
| Caducar imágenes del probador | Cada día a las 03:20 | Marca como EXPIRED y borra los ficheros de más de 30 días. |
| Ejecutar bajas | Cada día a las 04:00 | Borra físicamente las cuentas en PENDING_DELETION con más de 14 días. |
| Plazos RGPD | Cada día a las 09:00 | Avisa al administrador de las solicitudes que vencen en menos de 7 días. |
| Limpiar tokens | Cada domingo a las 05:00 | Borra los refresh tokens y los tokens de verificación caducados. |
| Recalcular huecos | Al confirmar o archivar una prenda (evento asíncrono) y cada noche | Actualiza `wardrobe_gaps`. |

Se programan con `@Scheduled(cron = "...", zone = "Europe/Madrid")` y `@EnableScheduling`. Si en el futuro hay varias instancias del backend, se usará **ShedLock** para que cada tarea se ejecute una sola vez. Los procesos que no deben retrasar la respuesta (recalcular huecos, generar el ZIP de exportación, el probador) usan `@Async` y `@TransactionalEventListener(phase = AFTER_COMMIT)`: solo se ejecutan si la transacción principal se confirmó.


## 6.12 Registro de eventos y monitorización

- **Logs** con SLF4J y Logback: nivel DEBUG en `dev` e INFO en `prod`. **Nunca** se registran contraseñas, tokens, emails completos ni contenido de las fotos.
- Cada petición lleva un **id de correlación** (MDC) para seguirla en los logs.
- **Spring Boot Actuator:** `/actuator/health` (comprobado: `UP`) para el balanceador y la monitorización; el resto de endpoints no se exponen.
- **Auditoría** de negocio en `audit_logs`: login correcto y fallido, cambio de contraseña, exportación, baja, cambios de consentimiento, acciones del administrador.
- En producción: alertas por email si el servicio cae, si hay muchos errores 5xx o si el coste de IA del día supera un umbral.


# 7. Motor de recomendación

El motor es el «cerebro» de Outfitario: decide qué prendas combinan, aprende de cada usuario, detecta qué le falta al armario y valora las compras. Es un **sistema híbrido**: reglas de estilismo expertas (funcionan desde el primer día, sin datos) más un **modelo de preferencias** que se ajusta con cada interacción. Todo es explicable: cada recomendación lleva sus motivos.


## 7.1 Visión general del algoritmo

![Figura 25. Diagrama de actividad del motor de outfits](diagramas/16-actividad-motor.png)

*Figura 25. Diagrama de actividad del motor de outfits*


## 7.2 Representación de una prenda

Para el motor, cada prenda es un vector de atributos que procede de la base de datos:

| Atributo | Origen | Uso |
|---|---|---|
| Hueco (slot) | `categories.slot` | Plantilla del outfit y posición en el avatar. |
| Formalidad 1-5 | `garments.formality` | Encaje con la ocasión y coherencia entre prendas. |
| Abrigo 1-5 | `garments.warmth` | Adecuación a la temperatura. |
| Color principal y secundarios | `garment_colors` (+ hex medido) | Armonía de color y prendas parecidas. |
| Intensidad del estampado 0-3 | `patterns.boldness` | Mezcla de estampados. |
| Estilos | `garment_styles` | Coherencia de estilo y gustos. |
| Temporadas | `garment_seasons` | Filtro por temporada cuando no hay previsión. |
| Uso | `times_worn`, `last_worn_on` | Rotación y prendas olvidadas. |


## 7.3 Generación de candidatos

1. **Filtrado:** solo prendas ACTIVE, de la temporada (o adecuadas a la temperatura) y dentro del rango de formalidad de la ocasión (±1 en complementos).
2. **Plantillas:** A = parte de arriba + parte de abajo + calzado; B = pieza única + calzado. Opcionales: capa intermedia, prenda de abrigo, bolso, cabeza y hasta 2 complementos.
3. **Búsqueda en haz (beam search):** en lugar de probar todas las combinaciones (con 30 partes de arriba, 20 de abajo y 10 calzados ya son 6.000), se construye el outfit hueco a hueco. Tras añadir cada hueco solo se conservan las **K = 50 mejores combinaciones parciales**. El coste es lineal y con 100 prendas tarda milisegundos.
4. **Capas:** si hace menos de 16 °C o llueve, se añade obligatoriamente una capa de abrigo. Si la ocasión es formal, se prueba con americana.
5. **Complementos:** se añaden de forma voraz solo si suben la puntuación.
6. **Prenda fijada:** si el usuario quiere un outfit «con esta prenda» (o en el modo tienda), la búsqueda empieza desde ella.

*Pseudocódigo del motor*
```text
función generar(usuario, ocasión, fecha, n = 5):
    prendas  ← activas(usuario) filtradas por temporada/temperatura, formalidad y lavandería
    si no hay (TOP y BOTTOM) ni ONE_PIECE, o no hay FOOTWEAR → devolver «faltan prendas» + huecos
    haz ← [ {top} para cada TOP ] ∪ [ {pieza} para cada ONE_PIECE ]
    para cada hueco obligatorio restante (BOTTOM si procede, FOOTWEAR):
        haz ← mejores K de { o ∪ {p} | o ∈ haz, p ∈ prendas[hueco], o ∪ {p} cumple reglas }
    si frío o lluvia: haz ← mejores K de { o ∪ {capa} } (capa obligatoria)
    si no:            haz ← mejores K de { o, o ∪ {capa} }
    añadir complementos de forma voraz mientras mejoren la puntuación
    descartar combinaciones rechazadas en los últimos 30 días (combination_hash)
    candidatos ← ordenar(haz, puntuación)
    devolver diversificar_MMR(candidatos, n, λ = 0,7) con sus motivos
```


## 7.4 Reglas eliminatorias

Antes de puntuar, se descartan las combinaciones que un estilista nunca propondría (reglas de negocio RN-02 a RN-09):

- Estructura válida: arriba + abajo o pieza única, y un único calzado.
- Como máximo un estampado llamativo, y la suma de intensidades de los estampados no supera 3.
- Diferencia de formalidad entre prendas ≤ 2, y todas dentro del rango de la ocasión. Los complementos admiten ±1 y la prenda de abrigo un punto por encima (nunca por debajo): un blazer sobre vaqueros es la fórmula del *smart casual*.
- Si hace frío la prenda de abrigo es obligatoria, pero si ninguna encaja con un outfit (y no hay una fijada), el outfit se conserva sin ella.
- Como máximo 3 colores con tono (no neutros).
- Ninguna pareja de prendas que no tenga sentido junta, según su tipo (`FashionRules`): corbata sin camisa, prendas de pleno verano (sandalias, pantalón corto) con prendas de invierno (plumas, parka, abrigo de lana, gorro, bufanda, botas altas), ropa de deporte con prendas de vestir o de noche, traje con chándal o ropa técnica, gorra con blazer o abrigo, cinturón con chándal o mallas, etc. Al ir por categoría, la regla se mantiene aunque el usuario cambie la formalidad de la prenda.
- Adecuación térmica: nada de prendas de abrigo 4-5 por encima de 26 °C.
- Ni combinaciones rechazadas en los últimos 30 días, ni prendas usadas en los últimos 2 días (salvo que estén fijadas).


## 7.5 Puntuación: ocho criterios

Cada criterio da un valor entre 0 y 1. La puntuación final es la media ponderada × 100:

*Fórmula de la puntuación*
```text
Puntuación = 100 × (0,22·S_color + 0,18·S_gustos + 0,14·S_formalidad + 0,12·S_estilo + 0,12·S_combinación + 0,08·S_estampado + 0,10·S_clima + 0,04·S_rotación)
```

Los pesos están en la configuración. La columna `algorithm_version` de `outfits` guarda con qué versión se calculó cada outfit, para poder comparar versiones del algoritmo con datos reales.

| Criterio | Peso | Cómo se calcula |
|---|---|---|
| Color | 22 % | Ver 7.6. Neutros + un color de acento = 1,0; solo neutros = 0,9; entre colores con tono, según su relación en la rueda, la superficie de las prendas y su intensidad; con ajustes por claridad y por colores casi iguales. |
| Gustos personales | 18 % | Ver 7.8. 0,5 + 0,5·tanh(r / 1,5), donde r es la media ponderada de los pesos aprendidos de los rasgos del outfit. Sin datos vale 0,5 (neutral). |
| Formalidad | 14 % | 1 − 0,5·\|f̄ − f_objetivo\| / 4 − 0,5·(f_máx − f_mín) / 4, donde f̄ es la media de las prendas principales y f_objetivo el centro del rango de la ocasión. |
| Estilo | 12 % | Proporción de prendas principales que comparten el estilo dominante (1) o uno compatible (0,7). Familias compatibles: casual-streetwear-athleisure; smart casual-clásico-business-preppy-minimalista; formal-business; bohemio-romántico-vintage; rock-streetwear. |
| Combinación | 12 % | Conocimiento de estilismo por tipo de prenda (`FashionRules`). Parte de 0,6; +0,15 por cada pareja clásica (camisa + chinos, camiseta + vaqueros, vaqueros + botines, vestido de cóctel + tacones...; como mucho 3) y −0,3 por cada pareja desaconsejada (chaqueta de traje suelta con chinos, botas altas con pantalón de vestir, zapatillas de running con vaqueros, todo vaquero del mismo lavado...). Traje completo (chaqueta y pantalón de traje del mismo color) = 1,0. |
| Estampado | 8 % | Todo liso 0,85; un estampado 1,0; dos, uno de ellos sutil, 0,75; dos medios 0,4. |
| Clima | 10 % | Abrigo objetivo por temperatura (≥ 26 °C → 1; 20-26 → 2; 14-20 → 3; 8-14 → 4; < 8 → 5) frente al abrigo del outfit (prenda más abrigada + 0,5 por cada capa extra): 1 − \|diferencia\| / 4. Sin previsión, se usa la temporada. |
| Rotación | 4 % | Media de min(1, días desde el último uso / 14); las prendas nunca usadas valen 1. Favorece dar uso a todo el armario. |


## 7.6 Armonía de color

La teoría del color clásica se traduce a reglas medibles con el **tono** (hue) del espacio HSL. Los colores neutros del catálogo (negro, blanco, grises, beige, camel, marrón, marino, vaquero...) y los poco saturados (saturación < 15 %) combinan con todo, así que no entran en el cálculo de pares.

![Figura 26. Armonías de color que evalúa el motor](diagramas/29-armonias-color.png)

*Figura 26. Armonías de color que evalúa el motor*

| Relación | Distancia de tono | Puntuación del par | Ejemplo |
|---|---|---|---|
| Monocromática | < 15° | 0,95 | Marino + azul + celeste |
| Análoga | 15°-40° | 0,90 | Verde + turquesa + azul |
| Complementaria | ≥ 130° | 0,80 | Azul + naranja, celeste + rosa |
| Triádica | 100°-130° | 0,65 | Rojo + amarillo + azul |
| Choque | resto | 0,30 | Fucsia + naranja + verde |

Sobre esa base se aplican cuatro ajustes:

- **Proporción.** Cada par pesa según la superficie de las dos prendas (vestido 0,55; abrigo 0,40; arriba y abajo 0,30; capa intermedia 0,25; calzado 0,10; bolso 0,08; cabeza 0,06; complementos 0,04): un choque entre zapatos y bolso se nota menos que entre jersey y pantalón. El motivo que se enseña es el del par más visible.
- **Intensidad.** Con el croma HSL (0-1) de los dos colores: si los dos son apagados o pastel, la nota se acerca a 1; si los dos son muy vivos y no son de la misma familia, baja hasta 0,10.
- **Claridad.** Con la L* de CIELAB de las prendas principales: contraste claro (≥ 25) o tono sobre tono (≤ 4) no penalizan; la zona intermedia resta hasta 0,06.
- **Casi iguales.** Dos prendas principales de colores distintos con CIEDE2000 entre 2 y 13 (blanco y blanco roto, negro y gris marengo) restan hasta 0,10: parece un error de combinación.

Un mismo color en varias prendas cuenta una sola vez; si es el único color con tono, el motivo es «el color se repite y une el look».

Para detectar **prendas parecidas** (modo tienda y prendas que ya cubren un básico) se usa la distancia **CIEDE2000** en el espacio CIELAB, que mide la diferencia de color tal como la percibe el ojo humano: por debajo de 10 se consideran «el mismo color» a efectos de armario. Esta parte ya está implementada y probada en el esqueleto:

*recommendation/ColorHarmony.java (extracto)*
```java
    public static Relation relation(double hueDistance) {
        if (hueDistance < 15) return Relation.MONOCHROME;
        if (hueDistance <= 40) return Relation.ANALOGOUS;
        if (hueDistance >= 105 && hueDistance <= 135) return Relation.TRIADIC;
        if (hueDistance >= 150) return Relation.COMPLEMENTARY;
        return Relation.CLASH;
    }

    static double pairScore(Relation r) {
        return switch (r) {
            case MONOCHROME -> 0.95;
            case ANALOGOUS -> 0.90;
            case COMPLEMENTARY -> 0.80;
            case TRIADIC -> 0.65;
            case CLASH -> 0.30;
        };
    }

    /** Puntuación entre 0 y 1 con los motivos (claves i18n) que se enseñan al usuario. */
    public static Result score(List<GarmentColor> colors) {
        List<GarmentColor> chromatic = colors.stream()
                .filter(c -> !c.neutral() && ColorMath.hsl(c.hex()).saturation() >= 0.15)
                .toList();
        List<String> reasons = new ArrayList<>();
        if (chromatic.isEmpty()) {
            reasons.add("color.allNeutrals");
            return new Result(0.90, reasons);
        }
        if (chromatic.size() == 1) {
            reasons.add("color.neutralsWithAccent:" + chromatic.get(0).code());
            return new Result(1.0, reasons);
        }
        double sum = 0;
        int pairs = 0;
        for (int i = 0; i < chromatic.size(); i++) {
            for (int j = i + 1; j < chromatic.size(); j++) {
                double d = ColorMath.hueDistance(ColorMath.hsl(chromatic.get(i).hex()).hue(),
                        ColorMath.hsl(chromatic.get(j).hex()).hue());
                Relation r = relation(d);
                sum += pairScore(r);
                pairs++;
                reasons.add("color." + r.name().toLowerCase() + ":" + chromatic.get(i).code() + "+" + chromatic.get(j).code());
            }
        }
        double score = sum / pairs - 0.15 * Math.max(0, chromatic.size() - 3);   // regla: máx. 3 colores con tono
        return new Result(Math.max(0, Math.min(1, score)), reasons);
```

> **Comprobado con tests**
> - CIEDE2000 da exactamente 2,0425 y 2,3669 para los pares de referencia 1 y 7 de la tabla de Sharma, Wu y Dalal (2005), con un error menor de 0,0001.
> - El blanco convertido a CIELAB da L = 100, a = 0; el negro, L = 0.
> - Marino + beige + blanco + celeste → 1,0 («neutros con un color de acento»).
> - Azul + turquesa → análogos (≥ 0,9); azul + naranja → complementarios (0,8); fucsia + naranja + verde → choque (< 0,6).


## 7.7 Diversidad y explicaciones

Si el motor devolviera los 5 outfits con más puntuación, probablemente todos llevarían los mismos vaqueros. Por eso se seleccionan con **MMR (Maximal Marginal Relevance)**: en cada paso se elige el candidato que maximiza `λ·puntuación − (1−λ)·similitud_máxima_con_los_ya_elegidos`, con λ = 0,7. La similitud es el índice de Jaccard entre los conjuntos de prendas.

Cada regla devuelve, además de su valor, **motivos** en forma de claves i18n con parámetros, por ejemplo `color.analogous:NAVY+LIGHT_BLUE` o `weather.layerForCold:12`. El frontend los traduce: «Azul marino + celeste: armonía análoga», «Abrigo ligero: 12 °C». Explicar el porqué genera confianza y enseña al usuario a combinar.


## 7.8 Aprendizaje de los gustos

![Figura 27. Ciclo de aprendizaje de preferencias](diagramas/17-ciclo-aprendizaje.png)

*Figura 27. Ciclo de aprendizaje de preferencias*


### Rasgos y pesos

De cada outfit valorado se extraen sus **rasgos**: colores, pares de colores, estilos, categorías, estampados, materiales y pares de prendas concretas. Cada rasgo tiene un peso en `user_preferences` (entre −3 y +3) que se actualiza con la señal de la reacción del usuario:

| Reacción | Señal | Comentario |
|---|---|---|
| Me lo pongo (WEAR) | +2,0 | La señal más fiable: se lo ha puesto de verdad. |
| Guardar (SAVE) | +1,5 |  |
| Me gusta (LIKE) | +1,0 |  |
| Ignorar (SKIP) | −0,2 | Débil: puede que solo no le apeteciera ese día. |
| No me gusta (DISLIKE) | −1,5 | Si indica el motivo (p. ej. «colores»), la señal se aplica entera a los rasgos de ese tipo y a un tercio a los demás. |

*Actualización de pesos*
```text
para cada rasgo f del outfit:
    w_f ← limitar( w_f · 0,98  +  0,1 · señal · c_tipo(f) ,  −3, +3 )
    interacciones_f ← interacciones_f + 1

c_tipo: par de prendas 1,5 · par de colores 1,2 · estilo 1,0 · color 0,8 · categoría 0,5 · estampado 0,5

S_gustos(outfit) = 0,5 + 0,5 · tanh( Σ w_f·c_tipo(f) / Σ c_tipo(f)  ÷ 1,5 )
```

- El factor **0,98** hace que los gustos antiguos pierdan fuerza poco a poco: la moda y las personas cambian.
- El **límite ±3** evita que una racha de valoraciones domine para siempre.
- **Arranque en frío:** en el onboarding el usuario elige estilos y colores favoritos y odiados. Se guardan como pesos `EXPLICIT` (±1 a ±1,5), así que las primeras recomendaciones ya son personales.
- Cada valoración guarda una **copia de los rasgos** (`outfit_feedback.features`). Así se puede recalcular todo el modelo si cambia el algoritmo y servirá para entrenar modelos de aprendizaje automático en la fase 3.
- **Prueba automática del aprendizaje (OE3):** tras 10 «no me gusta» sobre un color, los outfits con ese color deben bajar en el ranking.


## 7.9 Qué me falta (detección de huecos)

En lugar de decir «te falta una camisa blanca» a secas, Outfitario **simula** cada prenda básica en el armario del usuario y **cuenta los outfits nuevos que permitiría**:

*Algoritmo de huecos*
```text
para cada básico b en essential_items (filtrado por el tipo de moda del usuario):
    si el armario ya tiene una prenda ACTIVE de la misma categoría con ese color entre los importantes
        (principal o ≥ 30 % de la prenda, ΔE2000 < 10): continuar
    v ← prenda virtual con los atributos de b
    desbloquea(b) ← nº de outfits distintos con v fijada y puntuación ≥ 60   (máx. 50)
    prioridad(b)  ← desbloquea(b) × (6 − b.prioridad)/5 × (1 + 0,3·ocasión_sin_cubrir(b)) × afinidad(b)
devolver los 5 de mayor prioridad, con «+N outfits»

para cada ocasión habitual del usuario sin ningún outfit posible:
    detectar el hueco que falla (p. ej. no hay calzado de formalidad ≥ 4)
    añadir hueco OCCASION_UNCOVERED con el básico que lo resuelve
```

`afinidad(b)` es el criterio de gustos aplicado a la prenda virtual (de 0,5 a 1,5): no tiene sentido recomendar un color que el usuario ha rechazado. El resultado se guarda en `wardrobe_gaps` y se recalcula cuando cambia el armario. Con los datos de demostración, la consulta SQL previa (apartado 5.12) ya encuentra la camisa blanca, la gabardina beige y el cinturón negro como candidatos.

**Prendas olvidadas:** prendas ACTIVE sin uso en 90 días o que no aparecen en ningún outfit con puntuación ≥ 60. La app propone outfits que las incluyan y, si siguen sin usarse, sugiere donarlas o venderlas (sostenibilidad).


## 7.10 Modo tienda: veredicto de compra

| Indicador | Cálculo |
|---|---|
| Compatibilidad (0-100) | Media de la puntuación de los 5 mejores outfits con la candidata fijada. |
| Outfits nuevos | Número de outfits distintos con la candidata y puntuación ≥ 60 (como en los huecos). Si ya tiene una casi igual, 0: esos outfits ya los puede hacer con la suya. |
| Distancia entre mezclas de color | Para cada color de una prenda, el ΔE2000 al color más cercano de la otra, ponderado por su porcentaje; se toma el peor de los dos sentidos. «Negro 53 % + marino 47 %» y «marino 54 % + negro 46 %» dan 0 aunque el color principal cambie. |
| Prendas casi iguales | Prendas ACTIVE de la misma categoría, distancia entre mezclas < 10 y estampado de la misma intensidad. |
| Prendas parecidas | Misma categoría y distancia entre mezclas < 20 (p. ej. polo negro y polo gris marengo). |
| Cubre un hueco | Coincide con un básico pendiente (categoría + uno de sus colores importantes). |
| Ideal para | Hasta 3 ocasiones con la mejor nota con la candidata (≥ 60), contando solo las que van con su formalidad sin margen: una americana (4) puede salir en outfits de clase como capa, pero no es «ideal para clase». |
| Ocasiones nuevas | De esas ocasiones, las que hoy no tienen ningún outfit ≥ 60 con el armario actual: «Ahora no tienes con qué ir a: Entrevista de trabajo. Con esta prenda, sí». |
| Coste por uso estimado (interno) | precio ÷ usos al año estimados, con usos = min(60, 4 + 2 × outfits nuevos). No se enseña la cifra: ≤ 2 € da el motivo «por lo que cuesta, le sacarías mucho partido» y ≥ 6 € «para lo que cuesta, te la pondrías poco», que además impide el veredicto «compra recomendada». |

| Veredicto | Condición |
|---|---|
| Compra recomendada | Outfits nuevos ≥ 8 y compatibilidad ≥ 70, sin prendas casi iguales ni parecidas, y sin salir cara por puesta. |
| No recomendada | Outfits nuevos < 3, compatibilidad < 55, o ya tienes algo casi igual. |
| Piénsatelo | Resto de casos, con los motivos a favor y en contra. |


## 7.11 Avatar 2D y composición del outfit

- El avatar es un **SVG** con varias plantillas de silueta (`body_template`). El usuario elige el tono de la ilustración y el pelo, sin que se deduzca nada de sus fotos.
- Cada plantilla define **zonas de anclaje** por hueco: torso (TOP, MIDLAYER), torso y brazos (OUTERWEAR), piernas (BOTTOM), pies (FOOTWEAR), costado (BAG), cabeza (HEADWEAR), cuello y cintura (ACCESSORY).
- Si la prenda tiene imagen **recortada sin fondo**, se coloca escalada en su zona. Si no, se dibuja una **forma vectorial** de su categoría con su color principal y su estampado, como en los bocetos del capítulo 8.
- El orden de dibujo lo da `categories.layer_level` (calzado debajo, abrigo encima).
- El probador con foto real (fase 2) sustituye el avatar por la imagen generada, siempre etiquetada como IA.


## 7.12 Evaluación y evolución

| Métrica | Definición | Objetivo inicial |
|---|---|---|
| Tasa de aceptación | (me gusta + guardar + me lo pongo) ÷ outfits mostrados | ≥ 35 % |
| Cobertura del armario | % de prendas que han aparecido en alguna propuesta en 30 días | ≥ 70 % |
| Diversidad | Similitud media entre los outfits de una misma respuesta | ≤ 0,35 |
| Precisión de los huecos | % de básicos sugeridos que el usuario acaba añadiendo | Seguimiento |

**Evolución prevista (fase 3):** representaciones visuales de las prendas con *embeddings* de imagen para medir el parecido de forma más fina; filtrado colaborativo cuando haya miles de usuarios («a quien le gusta lo que a ti, también le gustó...»); un reordenador con un modelo de lenguaje para peticiones en lenguaje natural («algo cómodo para un concierto al aire libre»); y exploración controlada (*bandits*) para descubrir gustos nuevos. Las tablas `outfit_feedback` y `user_preferences` ya guardan los datos necesarios, y los interruptores de funciones permiten probar versiones con un porcentaje de usuarios (A/B).


# 8. Frontend: aplicación Angular (PWA)

> **Esqueleto verificado**
> El repositorio incluye un proyecto Angular 22.2 con la sesión (signals), el interceptor JWT, los guards, el cliente de la API de prendas, la pantalla de login, la pantalla de armario, la compresión de fotos, la internacionalización y la PWA. Compila en modo producción y desarrollo con TypeScript estricto y pasa sus tests con Vitest. Además, se probó de extremo a extremo en Chrome contra el backend: login, listado de las 19 prendas, filtro por calzado y recuperación de la sesión al recargar.


## 8.1 Creación del proyecto

*Comandos utilizados*
```bash
npx @angular/cli@22 new outfitario-frontend --routing --style=scss --ssr=false
cd outfitario-frontend
npx ng add @angular/pwa              # manifiesto, iconos y service worker
npm install @jsverse/transloco        # internacionalización
npx ng add @angular/material         # componentes de interfaz (al empezar las pantallas)
npm start                            # http://localhost:4200
```

Angular 22 genera por defecto componentes *standalone* (sin NgModules), detección de cambios **sin zone.js** y **Vitest** como ejecutor de tests. Los ficheros ya no llevan el sufijo `.component`: `app.ts`, `wardrobe-page.ts`...


## 8.2 Estructura de carpetas

```text
frontend/
├── angular.json · package.json · proxy.conf.json · ngsw-config.json
├── public/
│   ├── manifest.webmanifest        nombre, colores e iconos de la app instalada
│   ├── icons/                      iconos 72-512 px
│   └── i18n/es.json · en.json      traducciones
└── src/
    ├── environments/               environment.ts · environment.development.ts
    └── app/
        ├── app.ts · app.html · app.config.ts · app.routes.ts
        ├── core/                   servicios únicos de toda la app
        │   ├── auth/               auth.store.ts (signals) · auth.guards.ts
        │   ├── http/               auth.interceptor.ts
        │   ├── api/                garment.api.ts (+ outfit, shop, insights...)
        │   └── i18n/               transloco-loader.ts
        ├── shared/                 reutilizables: camera/compress-image.ts, garment-card, outfit-canvas...
        └── features/               una carpeta por pantalla o zona, carga diferida
            ├── auth/               login-page.ts (+ registro, verificar)
            ├── wardrobe/           wardrobe-page.ts (+ detalle, alta)
            ├── outfits/ · shop/ · insights/ · profile/ · admin/
```


## 8.3 Navegación

![Figura 28. Mapa de navegación (en coral, funciones Premium)](diagramas/21-navegacion.png)

*Figura 28. Mapa de navegación (en coral, funciones Premium)*

| Ruta | Pantalla | Acceso |
|---|---|---|
| `/` | Presentación de la app | Público |
| `/auth/login` · `/auth/registro` · `/auth/verificar` | Acceso y alta | Público |
| `/legal/...` | Aviso legal, privacidad, cookies, aviso de IA, uso aceptable | Público |
| `/onboarding` | Cuestionario inicial: tipo de moda, estilos, colores, ocasiones, avatar | Usuario |
| `/inicio` | Outfit del día, accesos rápidos, aviso de huecos | Usuario |
| `/armario` · `/armario/nueva` · `/armario/:id` | Rejilla con filtros · alta con cámara · detalle y edición | Usuario |
| `/outfits` · `/outfits/generar` · `/outfits/:id` | Guardados · generador · detalle sobre el avatar | Usuario |
| `/outfits/:id/probador` | Probador virtual | Premium |
| `/tienda` · `/tienda/:id` | Cámara del modo tienda · veredicto | Usuario |
| `/insights` | Qué me falta, ocasiones, prendas olvidadas, estadísticas | Usuario |
| `/calendario` | Agenda de looks (F2) | Usuario |
| `/perfil` y subrutas | Ajustes, avatar, privacidad (consentimientos, exportar, borrar), plan | Usuario |
| `/admin` | Panel de administración | ROLE_ADMIN |


## 8.4 Arquitectura del frontend

![Figura 29. Organización del frontend en core, features y shared](diagramas/22-componentes-angular.png)

*Figura 29. Organización del frontend en core, features y shared*

- **core/**: servicios con una sola instancia en toda la app (`providedIn: 'root'`): estado de la sesión, clientes de la API, interceptores, guards e i18n.
- **features/**: cada zona de la app se carga **bajo demanda** con `loadComponent`. Comprobado en la compilación: la pantalla de login y la de armario salen en ficheros separados, y la carga inicial es de unos 79 KB comprimidos.
- **shared/**: componentes y utilidades sin estado global (tarjeta de prenda, lienzo del avatar, cámara...).
- **Estado con signals:** `signal()` para el estado, `computed()` para los valores derivados y `toSignal()` para convertir las respuestas HTTP. Todos los componentes usan `ChangeDetectionStrategy.OnPush`.
- **Tipos compartidos:** las interfaces TypeScript reflejan los DTO del backend. En el futuro se pueden generar automáticamente a partir del OpenAPI.


## 8.5 Código principal


### Configuración de la aplicación

*src/app/app.config.ts*
```typescript
import { ApplicationConfig, isDevMode, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import { provideServiceWorker } from '@angular/service-worker';
import { provideTransloco } from '@jsverse/transloco';
import { routes } from './app.routes';
import { authInterceptor } from './core/http/auth.interceptor';
import { TranslocoHttpLoader } from './core/i18n/transloco-loader';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes, withComponentInputBinding()),
    provideHttpClient(withInterceptors([authInterceptor])),
    provideTransloco({
      config: {
        availableLangs: ['es', 'en'],
        defaultLang: 'es',
        fallbackLang: 'es',
        reRenderOnLangChange: true,
        prodMode: !isDevMode(),
      },
      loader: TranslocoHttpLoader,
    }),
    provideServiceWorker('ngsw-worker.js', {
      enabled: !isDevMode(),
      registrationStrategy: 'registerWhenStable:30000',
    }),
  ],
};
```

*src/app/app.routes.ts*
```typescript
import { Routes } from '@angular/router';
import { adminGuard, authGuard } from './core/auth/auth.guards';

/** Cada pantalla se carga bajo demanda (loadComponent): la primera carga de la PWA es más ligera. */
export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'inicio' },
  {
    path: 'auth/login',
    loadComponent: () => import('./features/auth/login-page').then(m => m.LoginPage),
  },
  {
    path: '',
    canActivate: [authGuard],
    children: [
      { path: 'inicio', loadComponent: () => import('./features/wardrobe/wardrobe-page').then(m => m.WardrobePage) },
      { path: 'armario', loadComponent: () => import('./features/wardrobe/wardrobe-page').then(m => m.WardrobePage) },
      {
        path: 'admin',
        canActivate: [adminGuard],
        loadComponent: () => import('./features/wardrobe/wardrobe-page').then(m => m.WardrobePage),
      },
    ],
  },
  { path: '**', redirectTo: 'inicio' },
];
```


### Sesión con signals

El access token **solo vive en memoria**. Si la página se recarga, el guard pide uno nuevo a `/auth/refresh` usando la cookie HttpOnly, que JavaScript no puede leer. Así, un posible ataque XSS no puede robar una sesión de larga duración.

*src/app/core/auth/auth.store.ts*
```typescript
import { computed, inject, Injectable, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { environment } from '../../../environments/environment';

interface TokenResponse {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
}

/**
 * Estado de la sesión con signals.
 * El access token vive SOLO en memoria (nunca en localStorage, para que un XSS no pueda robarlo);
 * al recargar la página se renueva con la cookie HttpOnly del refresh token.
 */
@Injectable({ providedIn: 'root' })
export class AuthStore {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);

  private readonly token = signal<string | null>(null);
  private readonly roles = signal<string[]>([]);

  readonly accessToken = this.token.asReadonly();
  readonly isLoggedIn = computed(() => this.token() !== null);
  readonly isAdmin = computed(() => this.roles().includes('ROLE_ADMIN'));

  async login(email: string, password: string): Promise<void> {
    const res = await firstValueFrom(
      this.http.post<TokenResponse>(`${environment.apiUrl}/auth/login`, { email, password }, { withCredentials: true }),
    );
    this.setToken(res.accessToken);
  }

  /** Pide un nuevo access token usando la cookie del refresh token. Devuelve false si la sesión caducó. */
  async refresh(): Promise<boolean> {
    try {
      const res = await firstValueFrom(
        this.http.post<TokenResponse>(`${environment.apiUrl}/auth/refresh`, {}, { withCredentials: true }),
      );
      this.setToken(res.accessToken);
      return true;
    } catch {
      this.clear();
      return false;
    }
  }

  async logout(): Promise<void> {
    try {
      await firstValueFrom(this.http.post(`${environment.apiUrl}/auth/logout`, {}, { withCredentials: true }));
    } finally {
      this.clear();
      await this.router.navigateByUrl('/auth/login');
    }
  }

  private setToken(jwt: string): void {
    this.token.set(jwt);
    // Solo se leen los roles para pintar la interfaz; la autorización real la hace siempre el backend.
    const payload = JSON.parse(atob(jwt.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')));
    this.roles.set(Array.isArray(payload.roles) ? payload.roles : []);
  }

  private clear(): void {
    this.token.set(null);
    this.roles.set([]);
  }
}
```

*src/app/core/http/auth.interceptor.ts*
```typescript
import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, from, switchMap, throwError } from 'rxjs';
import { AuthStore } from '../auth/auth.store';

/**
 * 1) Añade "Authorization: Bearer ..." a las peticiones a la API.
 * 2) Si la API responde 401, intenta renovar el token una vez y repite la petición.
 */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthStore);
  const isApi = req.url.startsWith('/api/');
  const isAuthCall = req.url.includes('/auth/');
  const token = auth.accessToken();

  const authReq = isApi && token && !isAuthCall
    ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
    : req;

  return next(authReq).pipe(
    catchError((error: unknown) => {
      if (error instanceof HttpErrorResponse && error.status === 401 && isApi && !isAuthCall) {
        return from(auth.refresh()).pipe(
          switchMap(ok => {
            const newToken = auth.accessToken();
            return ok && newToken
              ? next(req.clone({ setHeaders: { Authorization: `Bearer ${newToken}` } }))
              : throwError(() => error);
          }),
        );
      }
      return throwError(() => error);
    }),
  );
};
```

*src/app/core/auth/auth.guards.ts*
```typescript
import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthStore } from './auth.store';

/** Protege las rutas privadas. Si no hay token en memoria, intenta recuperarlo con el refresh token. */
export const authGuard: CanActivateFn = async () => {
  const auth = inject(AuthStore);
  const router = inject(Router);
  if (auth.isLoggedIn() || (await auth.refresh())) {
    return true;
  }
  return router.parseUrl('/auth/login');
};

/** Solo oculta la zona de administración en la interfaz: el backend vuelve a comprobar ROLE_ADMIN. */
export const adminGuard: CanActivateFn = () => {
  const auth = inject(AuthStore);
  return auth.isAdmin() || inject(Router).parseUrl('/inicio');
};
```


### Cliente de la API y pantalla de armario

*src/app/core/api/garment.api.ts (extracto)*
```typescript
@Injectable({ providedIn: 'root' })
export class GarmentApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/garments`;

  list(filter: { status?: GarmentStatus; category?: string; page?: number; size?: number } = {}): Observable<Page<Garment>> {
    let params = new HttpParams();
    for (const [key, value] of Object.entries(filter)) {
      if (value !== undefined && value !== null && value !== '') params = params.set(key, String(value));
    }
    return this.http.get<Page<Garment>>(this.url, { params });
  }

  get(id: string): Observable<Garment> {
    return this.http.get<Garment>(`${this.url}/${id}`);
  }

  update(id: string, changes: GarmentUpdate): Observable<Garment> {
    return this.http.patch<Garment>(`${this.url}/${id}`, changes);
  }

  /** Alta con foto: multipart/form-data (el navegador pone la cabecera Content-Type con el boundary). */
  create(photo: Blob): Observable<Garment> {
    const form = new FormData();
    form.append('photo', photo, 'prenda.jpg');
    return this.http.post<Garment>(this.url, form);
  }
}
```

*src/app/features/wardrobe/wardrobe-page.ts*
```typescript
import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { Router } from '@angular/router';
import { catchError, map, of, startWith } from 'rxjs';
import { Garment, GarmentApi, Slot } from '../../core/api/garment.api';
import { compressImage } from '../../shared/camera/compress-image';

/** Pantalla "Mi armario": rejilla de prendas con filtro por hueco y alta con la cámara. */
@Component({
  selector: 'app-wardrobe-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <header class="bar">
      <h1>Mi armario</h1>
      <span>{{ garments().length }} prendas</span>
    </header>

    <nav class="filters" aria-label="Filtrar por tipo de prenda">
      @for (f of filters; track f.slot) {
        <button type="button" [class.on]="slot() === f.slot" [attr.aria-pressed]="slot() === f.slot"
                (click)="slot.set(f.slot)">{{ f.label }}</button>
      }
    </nav>

    @if (loading()) {
      <p role="status">Cargando…</p>
    } @else if (visible().length === 0) {
      <p>Todavía no hay prendas aquí. ¡Hazle una foto a la primera!</p>
    } @else {
      <ul class="grid">
        @for (g of visible(); track g.id) {
          <li>
            <button type="button" class="tile" (click)="open(g)">
              <span class="swatch" [style.background]="g.colors[0]?.hex ?? '#ddd'" aria-hidden="true"></span>
              <span>{{ g.name ?? g.categoryCode }}</span>
            </button>
          </li>
        }
      </ul>
    }

    <label class="fab">
      <span class="visually-hidden">Añadir prenda con la cámara</span>
      <input type="file" accept="image/*" capture="environment" (change)="onPhoto($event)" hidden />
      +
    </label>
  `,
})
export class WardrobePage {
  private readonly api = inject(GarmentApi);
  private readonly router = inject(Router);

  readonly filters: { slot: Slot | null; label: string }[] = [
    { slot: null, label: 'Todo' },
    { slot: 'TOP', label: 'Arriba' },
    { slot: 'BOTTOM', label: 'Abajo' },
    { slot: 'FOOTWEAR', label: 'Calzado' },
    { slot: 'OUTERWEAR', label: 'Abrigo' },
  ];
  readonly slot = signal<Slot | null>(null);

  private readonly page = toSignal(
    this.api.list({ status: 'ACTIVE', size: 200 }).pipe(
      map(p => ({ loading: false, items: p.content })),
      startWith({ loading: true, items: [] as Garment[] }),
      catchError(() => of({ loading: false, items: [] as Garment[] })),
    ),
    { initialValue: { loading: true, items: [] as Garment[] } },
  );

  readonly loading = computed(() => this.page().loading);
  readonly garments = computed(() => this.page().items);
  readonly visible = computed(() => {
    const s = this.slot();
    return s ? this.garments().filter(g => g.slot === s) : this.garments();
  });

  open(g: Garment): void {
    void this.router.navigate(['/armario', g.id]);
  }

  async onPhoto(event: Event): Promise<void> {
    const file = (event.target as HTMLInputElement).files?.[0];
    if (!file) return;
    const jpeg = await compressImage(file);
    this.api.create(jpeg).subscribe(created => this.router.navigate(['/armario', created.id]));
  }
}
```


### Fotos desde la cámara

`<input type="file" accept="image/*" capture="environment">` abre directamente la cámara trasera en el móvil, sin permisos especiales ni librerías. Antes de subir, la foto se reduce y se comprime en el propio navegador:

*src/app/shared/camera/compress-image.ts*
```typescript
/**
 * Redimensiona y comprime una foto en el navegador antes de subirla:
 * menos datos móviles, subidas más rápidas y menos coste de IA (la imagen llega ya pequeña).
 * Al dibujar en un canvas se pierden los metadatos EXIF (incluida la ubicación GPS);
 * aun así, el servidor vuelve a limpiar la imagen porque nunca hay que fiarse del cliente.
 */
export async function compressImage(file: File, maxSide = 2048, quality = 0.85): Promise<Blob> {
  if (!file.type.startsWith('image/')) {
    throw new Error('photo.notAnImage');
  }
  // imageOrientation 'from-image' respeta la orientación de las fotos hechas con el móvil
  const bitmap = await createImageBitmap(file, { imageOrientation: 'from-image' });
  const scale = Math.min(1, maxSide / Math.max(bitmap.width, bitmap.height));
  const width = Math.round(bitmap.width * scale);
  const height = Math.round(bitmap.height * scale);

  const canvas = document.createElement('canvas');
  canvas.width = width;
  canvas.height = height;
  const ctx = canvas.getContext('2d');
  if (!ctx) throw new Error('photo.canvasUnavailable');
  ctx.drawImage(bitmap, 0, 0, width, height);
  bitmap.close();

  return new Promise<Blob>((resolve, reject) =>
    canvas.toBlob(blob => (blob ? resolve(blob) : reject(new Error('photo.compressFailed'))), 'image/jpeg', quality),
  );
}
```


### Proxy de desarrollo y entornos

En desarrollo, `ng serve` redirige `/api` al backend (puerto 8080). Así la app y la API comparten origen, igual que en producción detrás de Nginx, y no hacen falta excepciones de CORS. Comprobado: `GET http://localhost:4200/api/v1/catalog/categories` devuelve 200 a través del proxy.

*proxy.conf.json*
```json
{
  "/api": {
    "target": "http://localhost:8080",
    "secure": false,
    "changeOrigin": false
  }
}
```


## 8.6 Guía de estilo

| Token | Color | Uso | Contraste (WCAG) |
|---|---|---|---|
| Primario | #5B3E7A (ciruela) | Botones principales, enlaces, elementos activos | 8,70:1 sobre blanco ✔ AA/AAA |
| Primario oscuro | #2D1E3E | Títulos, logotipo | 14,77:1 ✔ |
| Acento | #C2553D (terracota) | Botón flotante «+», avisos destacados, Premium | 4,51:1 ✔ AA (texto ≥ 14 px) |
| Texto | #1F1A24 | Texto principal | 16,39:1 ✔ |
| Texto secundario | #6B6375 | Descripciones, metadatos | 5,73:1 ✔ |
| Fondo | #FBFAFC | Fondo de la app | — |
| Éxito / Error | #2E7D32 / #C62828 | Puntuación alta, veredicto positivo / errores | 5,13:1 / 5,62:1 ✔ |
| Aviso | #7A5C00 sobre #FFF6E0 | Etiqueta «Generada con IA», avisos | 5,81:1 ✔ |

- **Tipografía:** fuentes del sistema (Segoe UI en Windows, Roboto en Android y San Francisco en iOS). Si se usa una fuente web, se **aloja en el propio servidor** (paquete @fontsource): cargarla desde los servidores de Google transmite la IP del usuario a un tercero, y un tribunal alemán ya lo ha considerado contrario al RGPD.
- **Iconos:** Material Symbols (licencia Apache 2.0), también alojados en el proyecto.
- **Espaciado** en múltiplos de 4 px; esquinas redondeadas de 12-16 px; áreas táctiles de al menos 44×44 px.
- **Componentes:** tarjetas, chips de filtro, barra de navegación inferior con 5 secciones, botón flotante para añadir y diálogos de confirmación para las acciones destructivas.
- **Modo oscuro** según la preferencia del sistema (ajuste `theme`).


## 8.7 Bocetos de las pantallas

Bocetos de alta fidelidad de las pantallas principales. Definen el contenido y la jerarquía; los colores y componentes finales siguen la guía de estilo.

![Figura 30. Pantallas de inicio (outfit del día) y armario digital](diagramas/25-bocetos-inicio-armario.png)

*Figura 30. Pantallas de inicio (outfit del día) y armario digital*

![Figura 31. Alta de una prenda con los datos sugeridos por la IA y generación de outfits](diagramas/26-bocetos-alta-generar.png)

*Figura 31. Alta de una prenda con los datos sugeridos por la IA y generación de outfits*

![Figura 32. Modo tienda (veredicto de compra) y «qué me falta»](diagramas/27-bocetos-tienda-huecos.png)

*Figura 32. Modo tienda (veredicto de compra) y «qué me falta»*

![Figura 33. Privacidad y derechos del usuario y probador virtual Premium](diagramas/28-bocetos-privacidad-probador.png)

*Figura 33. Privacidad y derechos del usuario y probador virtual Premium*


## 8.8 Internacionalización

- Todos los textos están en `public/i18n/<idioma>.json` y se muestran con Transloco (`{{ 'wardrobe.title' | transloco }}`). **Añadir un idioma es añadir un fichero.**
- Los catálogos llegan de la API como códigos y se traducen con la clave `catalog.<tipo>.<CÓDIGO>` (p. ej. `catalog.category.JEANS` → «Vaqueros»).
- Los errores de la API traen `messageKey` (`auth.invalidCredentials`), que se traduce igual.
- Fechas, números y precios con las *pipes* de Angular y el locale `es-ES` (`20 nov 2026`, `29,95 €`).
- Convención de claves: `zona.sección.elemento` en inglés (`outfits.generate.button`).


## 8.9 Accesibilidad (WCAG 2.2 nivel AA)

| Criterio | Cómo se cumple |
|---|---|
| Contraste (1.4.3) | Paleta verificada (apartado 8.6): texto ≥ 4,5:1. |
| Uso del color (1.4.1) | El color nunca es la única pista: los colores llevan nombre y existe un **modo daltónico** que muestra el nombre de cada color en las prendas. |
| Textos alternativos (1.1.1) | Cada imagen de prenda se describe automáticamente: «Camisa azul claro, lisa». |
| Teclado y foco (2.1.1, 2.4.7) | Todo es accesible con el teclado y el foco es visible. |
| Tamaño de los objetivos (2.5.8) | Áreas táctiles de 44 px (el mínimo exigido es 24 px). |
| Etiquetas y errores (3.3.1, 3.3.2) | Cada campo tiene `<label>`; los errores se anuncian con `role="alert"`. |
| Estados dinámicos (4.1.3) | Mensajes de carga con `role="status"`; botones de filtro con `aria-pressed`. |
| Movimiento | Se respeta `prefers-reduced-motion`. |
| Verificación | Lighthouse (objetivo ≥ 90) y extensión axe en cada pantalla; prueba con el lector de pantalla NVDA o TalkBack. |


## 8.10 PWA y paso a app nativa con Capacitor


### Qué es una PWA

Una **Progressive Web App** es una web que, gracias a un **manifiesto** (nombre, iconos, colores) y a un **service worker** (un script que intercepta las peticiones y gestiona una caché), se comporta como una app: se instala desde el navegador con su icono, se abre a pantalla completa y funciona parcialmente sin conexión. No pasa por ninguna tienda de apps y se actualiza al instante.

- **En Outfitario:** `ng add @angular/pwa` crea el manifiesto, los iconos y `ngsw-config.json`. El service worker solo se activa en producción.
- **Caché:** la estructura de la app se descarga por adelantado (abre sin conexión) y los catálogos se guardan en caché un día (`dataGroups` de `ngsw-config.json`). Las prendas, fotos y outfits **no se guardan en la caché del service worker**: son datos personales y no deben quedarse en un móvil compartido tras cerrar la sesión.
- **Cámara:** funciona con el `<input capture>` estándar, sin permisos extra.
- **iPhone:** se instala desde Safari con «Compartir → Añadir a pantalla de inicio». Las notificaciones push solo funcionan con la app instalada (iOS 16.4 o posterior).


### Qué es Capacitor (y qué es Ionic)

**Capacitor** es una herramienta de código abierto (licencia MIT) que **empaqueta la misma app Angular** dentro de un proyecto nativo de Android (Android Studio) y de iOS (Xcode). El resultado es una app que se publica en Google Play y en la App Store, con acceso a funciones nativas mediante *plugins* (cámara nativa, notificaciones push, almacenamiento seguro, compartir). **No hay que reescribir nada**: se compila la app Angular y Capacitor copia el resultado dentro del proyecto nativo.

**Ionic** es otra cosa: una librería **opcional** de componentes visuales con aspecto de app móvil (listas, pestañas, menús). Se puede usar Capacitor sin Ionic. Outfitario usa Angular Material y no necesita Ionic.

|  | PWA (fase 1) | App con Capacitor (fase 2) |
|---|---|---|
| Código | El de Angular | El mismo de Angular + un proyecto nativo generado |
| Instalación | Desde el navegador | Desde Google Play o la App Store |
| Visibilidad | Buscadores y enlaces | Tiendas de apps (más descubrimiento y confianza) |
| Actualizaciones | Inmediatas | Pasan por la revisión de la tienda |
| Funciones nativas | Las del navegador | Plugins nativos (push en iOS sin instalar, cámara avanzada...) |
| Coste | 0 € | Google Play: 25 $ (pago único) · Apple: 99 $/año + un Mac con Xcode para compilar iOS |
| Cobro de suscripciones | Pasarela propia (p. ej. Stripe), comisión ~1,5-3 % | Las tiendas pueden exigir su sistema de pago para contenido digital (comisión del 15-30 %; las normas cambian en la UE con la Ley de Mercados Digitales) |

*Paso a Android en la fase 2*
```bash
npm install @capacitor/core
npm install -D @capacitor/cli
npx cap init Outfitario app.outfitario.mobile --web-dir dist/outfitario-frontend/browser
npm install @capacitor/android @capacitor/camera
npx cap add android
npx ng build && npx cap sync      # copia la app compilada al proyecto Android
npx cap open android              # abre Android Studio para probar en el móvil y generar el APK/AAB
```

> **Por qué la PWA primero**
> Para la entrega de Navidad, la PWA da la experiencia de app en el móvil sin coste, sin revisiones de tiendas y sin aprender herramientas nativas. Como Capacitor reutiliza exactamente el mismo proyecto, publicar en las tiendas en la fase 2 es un paso añadido, no una reescritura. La salida de compilación de Angular 22 está en `dist/outfitario-frontend/browser`, que es la carpeta que usa Capacitor.


# 9. Seguridad

Outfitario guarda fotos de personas y de su ropa, datos de su cuerpo (si los declaran) y, en el futuro, datos de pago. La seguridad no es un añadido final: está en el diseño de la base de datos, de la API, del frontend y del despliegue. Este capítulo reúne todas las medidas y cómo se comprueban.


## 9.1 Principios

- **Seguridad desde el diseño y por defecto:** lo más seguro es lo predeterminado (fotos privadas, consentimientos desactivados, Swagger apagado en producción).
- **Mínimo privilegio:** la app se conecta a MySQL con un usuario propio, nunca como root; el administrador no ve fotos; cada token tiene lo justo.
- **Defensa en profundidad:** varias capas independientes (validación en el cliente y en el servidor, restricciones en la BD, cabeceras HTTP, límites de peticiones).
- **Nunca confiar en el cliente:** el servidor revalida todo, incluidas las imágenes ya comprimidas por el navegador.
- **Fallar de forma segura:** ante la duda se deniega, y los errores no revelan detalles internos.
- **Minimización:** no se piden ni se guardan datos que no hagan falta.


## 9.2 Modelo de amenazas (STRIDE)

| Amenaza | Ejemplo en Outfitario | Mitigación |
|---|---|---|
| **S**uplantación | Robo de la contraseña o de una sesión | BCrypt (coste 12); bloqueo tras 5 fallos; JWT de 15 min; refresh rotatorio con detección de reutilización; cookie HttpOnly. |
| **T**ampering (manipulación) | Alterar el JWT, una URL de imagen o el precio de un plan | Firmas HMAC verificadas en el servidor; precios y límites leídos de la BD, nunca del cliente. |
| **R**epudio | «Yo no borré esa cuenta» | Auditoría (`audit_logs`) de las acciones sensibles, con fecha y actor. |
| **I**nformation disclosure (fuga) | Ver fotos o prendas de otro usuario; trazas de error | Filtro por propietario en todas las consultas (404 si no es tuyo); URLs firmadas que caducan; errores sin detalles; sin EXIF. |
| **D**enegación de servicio | Subidas enormes, fuerza bruta, abuso de la IA | Límite de 10 MB y de megapíxeles; límites de peticiones; cuotas por plan; interruptor para apagar la IA. |
| **E**levación de privilegios | Un usuario llama a /admin | Roles comprobados en el servidor (`hasRole("ADMIN")`); el frontend solo oculta botones. |


## 9.3 OWASP Top 10:2025

Correspondencia entre los diez riesgos más importantes de las aplicaciones web según OWASP (edición 2025) y las medidas de Outfitario:

| Riesgo | Medidas en Outfitario |
|---|---|
| A01 Control de acceso roto | Filtro por propietario en repositorios y servicios (probado: 404 a otro usuario); roles en el servidor; UUID públicos; URLs firmadas. Sin peticiones del servidor a URLs que envíe el usuario (evita SSRF). |
| A02 Configuración de seguridad incorrecta | Perfiles dev/prod; Swagger y trazas de error desactivados en producción; Actuator limitado a `health`; cabeceras de seguridad; CORS restringido. |
| A03 Fallos en la cadena de suministro | Dependabot, lockfiles, versiones gestionadas por Spring Boot, revisión de licencias, solo repositorios oficiales (apartado 9.10). |
| A04 Fallos criptográficos | HTTPS con HSTS; BCrypt para contraseñas; tokens aleatorios de 256 bits guardados como SHA-256; claves de al menos 256 bits; copias de seguridad cifradas. |
| A05 Inyección | JPA con parámetros (nunca concatenar SQL); validación de entrada; Angular escapa el HTML por defecto; claves de fichero con lista blanca de caracteres. |
| A06 Diseño inseguro | Modelo de amenazas, reglas de negocio en el dominio, límites y cuotas, revisión de los casos de abuso (fotos de terceros, costes de IA). |
| A07 Fallos de autenticación | Bloqueo por intentos, mensajes genéricos, refresh rotatorio, tokens de verificación de un solo uso y caducidad corta, contraseñas largas (apartado 9.4). |
| A08 Fallos de integridad de software y datos | Firmas de JWT y de URLs; verificación de la firma de los webhooks de pago; migraciones versionadas; CI que compila y prueba cada cambio. |
| A09 Fallos de registro y alertas | Auditoría de eventos de seguridad, logs sin datos personales, alertas por errores y costes anómalos (apartado 9.11). |
| A10 Mala gestión de condiciones excepcionales | Manejador global de errores (RFC 9457); transacciones con rollback; la IA vuelve al modo manual si falla; tiempos de espera; nunca «fallar abierto». |


## 9.4 Autenticación y contraseñas

- **Contraseñas:** al menos 12 caracteres y como máximo 128, se admiten frases y cualquier carácter, sin reglas de composición forzadas (siguiendo las recomendaciones del NIST). Se rechazan las contraseñas más comunes y filtradas (lista local, sin enviarlas a terceros).
- **Almacenamiento:** BCrypt con coste 12 (cada hash tarda decenas de milisegundos: inviable probar millones).
- **Verificación del email** antes de poder iniciar sesión; tokens de un solo uso guardados como hash, válidos 24 h (verificación) o 30 min (restablecer contraseña).
- **Cambio de contraseña** o restablecimiento: revoca todos los refresh tokens del usuario (cierra las demás sesiones).
- **Recuperación de contraseña:** la respuesta es siempre la misma, exista o no la cuenta.
- **Fase 2:** doble factor opcional con app de autenticación (TOTP) e inicio de sesión con Google (OpenID Connect).


## 9.5 Autorización

- Roles `ROLE_USER` y `ROLE_ADMIN` en el JWT, comprobados en `SecurityConfig` por ruta y, en los servicios de administración, también con `@PreAuthorize`.
- Las funciones Premium no son un rol: se comprueban con los límites del plan en el servicio (`plan_entitlements`), así cambiar un plan no exige cambiar el código.
- **Protección IDOR:** el usuario sale siempre del token y cada consulta lleva su UUID (`findByPublicIdAndUser_PublicId`). Comprobado: el administrador recibe 404 al pedir una prenda del usuario de demo.
- El panel de administración **no muestra fotos** ni el contenido del armario: solo datos de la cuenta y métricas agregadas.


## 9.6 Protección de datos e imágenes

- **En tránsito:** HTTPS con TLS 1.2 o superior y HSTS; la conexión con MySQL en producción también va cifrada (`sslMode=REQUIRED`).
- **En reposo:** disco del servidor cifrado, cifrado del lado del servidor en el almacenamiento S3 y copias de seguridad cifradas.
- **Imágenes:** privadas, sin EXIF ni GPS, con URL firmada de 10 minutos y claves generadas por el servidor (apartado 6.8).
- **Seudonimización:** la IP solo se guarda como hash con sal en la auditoría; los emails no aparecen en los logs.
- **Conservación limitada:** los plazos de borrado automático están en el capítulo 10.


## 9.7 Gestión de secretos

- Ninguna contraseña ni clave está en el código ni en Git. En local van en `.env` (en `.gitignore`); en producción, en variables de entorno del contenedor.
- Activar en GitHub el **secret scanning** con *push protection*, que bloquea un push si detecta una clave.
- **Claves de API de IA** con límite de gasto mensual configurado en la consola del proveedor: aunque se filtraran, el daño económico estaría acotado.
- Si un secreto se expone: se **revoca y se rota** de inmediato (cambiar `JWT_SECRET` invalida todas las sesiones, lo cual es aceptable en un incidente).
- Claves distintas por entorno: las de desarrollo nunca sirven en producción.


## 9.8 Cabeceras HTTP y CORS

La PWA se sirve desde Nginx con estas cabeceras. La API añade las suyas desde Spring Security (`X-Content-Type-Options`, `X-Frame-Options`, `Cache-Control: no-store` en las respuestas autenticadas).

*Cabeceras de seguridad en Nginx (producción)*
```nginx
add_header Strict-Transport-Security "max-age=31536000; includeSubDomains" always;
add_header Content-Security-Policy "default-src 'self'; img-src 'self' data: blob: https://<bucket-s3-en-la-ue>; connect-src 'self'; style-src 'self' 'unsafe-inline'; font-src 'self'; frame-ancestors 'none'; base-uri 'self'; form-action 'self'" always;
add_header X-Content-Type-Options "nosniff" always;
add_header Referrer-Policy "strict-origin-when-cross-origin" always;
add_header Permissions-Policy "camera=(self), microphone=(), geolocation=()" always;
```

**CORS:** solo se admite el origen de la propia app (`CORS_ORIGINS`), nunca `*` con credenciales. En producción, la app y la API comparten dominio, así que CORS apenas interviene.


## 9.9 Límites de peticiones y control del abuso

| Recurso | Límite | Motivo |
|---|---|---|
| `POST /auth/login` | 10 por minuto y por IP + bloqueo de cuenta tras 5 fallos | Fuerza bruta y relleno de credenciales |
| `POST /auth/register`, `forgot-password` | 5 por hora y por IP | Spam y abuso del envío de emails |
| Subida de imágenes | 20 por minuto y por usuario; 10 MB; 40 megapíxeles | Consumo de CPU y de almacenamiento |
| Generar outfits | 30 por minuto y por usuario; límite diario del plan gratuito | Consumo de CPU |
| Análisis con IA, modo tienda, probador | Cuotas mensuales por plan (`usage_counters`) | Coste por llamada |

Se implementan con la librería **Bucket4j** (algoritmo de cubeta de fichas) en un filtro de Spring. Si aparecieran bots en el registro, se añadiría un desafío respetuoso con la privacidad (por ejemplo, Cloudflare Turnstile).


## 9.10 Dependencias y cadena de suministro

- **Dependabot** revisa semanalmente Maven, npm y GitHub Actions (`.github/dependabot.yml` ya incluido).
- **Lockfiles** (`package-lock.json`) y versiones gestionadas por Spring Boot: las compilaciones son reproducibles.
- `npm audit` y `mvn dependency:tree` antes de cada entrega; escaneo de vulnerabilidades en el CI.
- Antes de añadir una dependencia: mantenimiento activo, popularidad, **licencia compatible con un uso comercial** (capítulo 10) y la menor cantidad posible de dependencias.
- Solo repositorios oficiales (Maven Central, npm). Las imágenes Docker, oficiales y con versión fija.


## 9.11 Registro, alertas y respuesta a incidentes

**Se audita:** login correcto y fallido, bloqueo, cambio y restablecimiento de contraseña, cambios de consentimiento, exportación, solicitud y ejecución de bajas, acciones del administrador y detección de reutilización de refresh tokens. **No se registran nunca:** contraseñas, tokens, contenido de las fotos ni emails completos.

**Plan de respuesta ante una brecha de datos personales:**

1. **Detectar y contener:** revocar sesiones, rotar las claves afectadas y aislar el sistema comprometido.
2. **Evaluar:** qué datos, cuántas personas y qué riesgo para ellas.
3. **Notificar a la AEPD en un máximo de 72 horas** si hay riesgo para las personas (art. 33 RGPD), a través de su sede electrónica.
4. **Comunicar a los afectados** sin demora si el riesgo es alto (art. 34 RGPD), en lenguaje claro y con recomendaciones.
5. **Documentar** el incidente en el registro interno de brechas, aunque no se notifique.
6. **Aprender:** analizar la causa y añadir una prueba o control que lo evite.


## 9.12 Pruebas de seguridad

- **Automáticas (ya hechas sobre el esqueleto):** IDOR, JWT manipulado, rol insuficiente, validación, bloqueo por intentos, reutilización de refresh token, origen no permitido, *path traversal*, URL firmada manipulada o caducada, fichero que no es una imagen y eliminación de EXIF (capítulos 6 y 11).
- **Análisis dinámico:** OWASP ZAP en modo *baseline* contra el entorno de pruebas antes de cada versión. Objetivo: ninguna alerta alta.
- **Revisión manual** con la guía OWASP ASVS (nivel 1) antes de abrir la app a usuarios reales.


## 9.13 Lista de comprobación antes de publicar

| ✓ | Comprobación |
|---|---|
| ☐ | HTTPS con certificado válido, redirección de HTTP a HTTPS y HSTS activado. |
| ☐ | Perfil `prod` activo: sin Swagger, sin datos de demo, sin trazas de error, logs en INFO. |
| ☐ | Secretos de producción distintos de los de desarrollo; `.env` fuera de Git; secret scanning activo. |
| ☐ | Usuario de MySQL de ejecución sin permisos DDL y conexión con TLS. |
| ☐ | Copias de seguridad cifradas funcionando y restauración probada. |
| ☐ | Cabeceras de seguridad comprobadas (por ejemplo, con securityheaders.com). |
| ☐ | OWASP ZAP sin alertas altas; dependencias sin vulnerabilidades críticas. |
| ☐ | Límites de peticiones y cuotas activos; límite de gasto en la consola del proveedor de IA. |
| ☐ | Textos legales publicados y enlazados; registro de consentimientos funcionando. |
| ☐ | Exportar y borrar la cuenta probados de principio a fin, incluidos los ficheros. |
| ☐ | Alertas de caída, de errores 5xx y de coste de IA configuradas. |
| ☐ | Plan de respuesta a incidentes y contacto de privacidad publicados. |


# 10. Marco legal y cumplimiento normativo

> **Aviso importante**
> Este capítulo es una **guía técnica de cumplimiento** elaborada para el proyecto, con la normativa vigente en octubre de 2026. **No sustituye el asesoramiento de un abogado.** Antes de abrir Outfitario a usuarios reales o de cobrar, conviene que un profesional especializado en protección de datos y en propiedad industrial revise el producto y redacte los textos legales definitivos. Algunas normas citadas cambian con frecuencia (Reglamento de IA, consumo) y hay que comprobar su estado en ese momento.


## 10.1 Durante el desarrollo académico

- Mientras sea un proyecto de clase, se trabaja con **datos de prueba**: la cuenta de demostración, tu propio armario y tus propias fotos.
- No subas fotos de compañeros, familiares u otras personas sin su **consentimiento por escrito**, ni de menores en ningún caso.
- Si haces pruebas de usabilidad con otras personas, explícales qué datos se recogen, usa cuentas de prueba y borra los datos al terminar.
- Los textos legales de la app pueden ser borradores durante el curso, pero las funciones de privacidad (consentimientos, exportar, borrar) deben funcionar de verdad: también se evalúan.
- Comprueba con el centro la normativa sobre la autoría de los proyectos. Por regla general, el alumno conserva los derechos de autor sobre su software, y es lo que permite explotarlo después.


## 10.2 Protección de datos (RGPD y LOPDGDD)

Se aplican el **Reglamento (UE) 2016/679** (RGPD) y la **Ley Orgánica 3/2018** (LOPDGDD). Al lanzar el producto, el **responsable del tratamiento** será la persona física (autónomo) o la sociedad que lo explote, y sus datos deberán figurar en la política de privacidad.


### Datos tratados, finalidad, base jurídica y conservación

| Datos | Finalidad | Base jurídica (art. 6 RGPD) | Conservación |
|---|---|---|---|
| Cuenta: email, nombre visible, fecha de nacimiento, hash de la contraseña | Prestar el servicio; comprobar la mayoría de edad | Ejecución del contrato (6.1.b) | Mientras exista la cuenta + 14 días de cancelación |
| Fotos y datos de las prendas | Armario digital y recomendaciones | Ejecución del contrato (6.1.b) | Hasta que el usuario las borre o cierre la cuenta |
| Envío de fotos de prendas a la IA | Sugerir atributos automáticamente | Consentimiento (6.1.a), con alternativa manual | El proveedor, según su DPA; Outfitario solo guarda metadatos |
| Fotos de cuerpo entero | Probador virtual | Consentimiento explícito (6.1.a) | Hasta que se retire el consentimiento o se borren; imágenes generadas: 30 días |
| Perfil de estilo (altura, forma, subtono, tallas) | Personalizar las recomendaciones | Consentimiento (6.1.a): campos opcionales | Hasta que el usuario los borre |
| Valoraciones, uso y preferencias aprendidas | Personalización (función principal) | Ejecución del contrato (6.1.b); se pueden reiniciar | Mientras exista la cuenta |
| Escaneos del modo tienda | Valorar una compra | Ejecución del contrato (6.1.b) | 30 días |
| Ciudad o ubicación aproximada | Recomendaciones según el tiempo | Consentimiento (6.1.a) | Hasta que se desactive |
| Auditoría de seguridad (con la IP seudonimizada) | Seguridad del servicio (art. 32) | Interés legítimo (6.1.f) | 12 meses |
| Registro de consentimientos | Demostrar el cumplimiento (art. 7.1) | Obligación legal (6.1.c) | Mientras exista la cuenta |
| Datos de facturación (F2) | Cobrar y facturar | Contrato y obligación legal | 6 años (Código de Comercio) · los datos de tarjeta solo los tiene la pasarela |
| Email para novedades | Comunicaciones comerciales | Consentimiento (art. 21 LSSI) | Hasta que se dé de baja |


### Principios del artículo 5 aplicados

| Principio | Cómo se cumple |
|---|---|
| Licitud, lealtad y transparencia | Base jurídica para cada dato; información en lenguaje claro en el registro y en cada consentimiento. |
| Limitación de la finalidad | Las fotos solo se usan para el armario y el probador; nunca para publicidad, ni se venden, ni se usan para entrenar modelos. |
| Minimización | Sin género, sin nombre real obligatorio, ubicación redondeada, atributos corporales opcionales, EXIF eliminado. |
| Exactitud | El usuario revisa y corrige todo lo que sugiere la IA. |
| Limitación del plazo de conservación | Borrados automáticos (borradores 7 días, escaneos y probador 30 días, bajas 14 días). |
| Integridad y confidencialidad | Medidas del capítulo 9: cifrado, control de acceso, URLs firmadas, auditoría. |
| Responsabilidad proactiva | Registro de consentimientos, registro de actividades, EIPD, este documento. |


### Privacidad desde el diseño y por defecto (art. 25)

- Todos los consentimientos opcionales empiezan **desactivados**.
- Las fotos son **privadas** y solo se ven con una URL firmada que caduca.
- **No se deduce nada de las fotos de la persona** (tono de piel, cuerpo, edad, origen): lo que se usa lo declara ella misma y es opcional.
- El administrador **no puede ver** fotos ni armarios.
- Ningún dato personal en los logs ni en las peticiones a la IA.


### Derechos de las personas

| Derecho | Cómo se ejerce en Outfitario |
|---|---|
| Acceso y portabilidad (arts. 15 y 20) | Perfil → Privacidad → «Descargar mis datos»: ZIP con JSON e imágenes. |
| Rectificación (art. 16) | Editando los datos en la app. |
| Supresión (art. 17) | «Eliminar mi cuenta»: borrado físico de datos e imágenes tras 14 días. |
| Retirada del consentimiento (art. 7.3) | Interruptores de Privacidad; tiene efecto inmediato y borra los datos asociados (p. ej. las fotos corporales). |
| Oposición y limitación (arts. 18 y 21) | Email de privacidad; se registran en `gdpr_requests`. |
| Reclamación | Ante la Agencia Española de Protección de Datos (AEPD); se informa en la política de privacidad. |

Plazo de respuesta: **un mes** (art. 12.3). La tabla `gdpr_requests` y la tarea diaria de plazos garantizan que no se olvide ninguna.


### Datos de categorías especiales (art. 9)

Una foto de una persona **no es un dato biométrico** salvo que se trate con medios técnicos específicos para identificarla de forma unívoca (considerando 51 del RGPD). Outfitario **no hace reconocimiento facial** ni infiere el origen étnico, la salud u otros datos especiales. El subtono de piel para la colorimetría es opcional, lo declara el usuario y solo se usa para elegir colores. Estas decisiones de diseño evitan tratar categorías especiales de datos.


### Proveedores (encargados del tratamiento, art. 28)

| Proveedor | Servicio | Datos que recibe | Ubicación y garantías |
|---|---|---|---|
| Servidor (VPS en la UE) | Alojamiento de la API y la BD | Todos | UE · contrato de encargado (DPA) |
| Almacenamiento S3 (proveedor de la UE) | Imágenes | Fotos | UE · DPA |
| Email transaccional (proveedor de la UE) | Verificación, avisos | Email, nombre | UE · DPA |
| Anthropic (API de Claude) | Análisis de prendas | Fotos de prendas (sin datos de la persona) | EE. UU. · DPA + transferencia internacional (comprobar el mecanismo vigente) |
| FASHN (fase 2) | Probador virtual | Foto corporal + fotos de prendas | Comprobar la ubicación, el DPA, la retención y que no entrena con los datos |
| Stripe (fase 2) | Pagos | Datos de pago | DPA; la tarjeta nunca pasa por Outfitario (cumplimiento PCI delegado) |
| Servicio meteorológico | Previsión | Coordenadas redondeadas | Sin datos personales |

**Transferencias internacionales (capítulo V del RGPD):** para proveedores de EE. UU. hay que comprobar si están adheridos al **Marco de Privacidad de Datos UE-EE. UU.** (decisión de adecuación de 2023). Si no lo están, se usan las **cláusulas contractuales tipo** de la Comisión Europea. Siempre que exista una alternativa equivalente en la UE, se prefiere.


### Evaluación de impacto (EIPD, art. 35) y registro de actividades (art. 30)

- Outfitario combina **tecnologías innovadoras** (IA generativa), **imágenes de personas** y **elaboración de perfiles** para recomendar. Son criterios que la AEPD incluye en su lista de tratamientos que requieren EIPD, así que **hay que hacerla antes del lanzamiento** (la AEPD ofrece la herramienta gratuita *Gestiona EIPD*). Riesgos principales: acceso indebido a fotos, uso de fotos de terceros, deepfakes y sesgos. Sus medidas están en los capítulos 9 y 10.
- El **registro de actividades de tratamiento** es obligatorio porque el tratamiento no es ocasional. Se puede partir de la tabla anterior.
- No es obligatorio nombrar un **delegado de protección de datos** (DPO), pero sí publicar un **email de contacto de privacidad**.
- **Brechas de seguridad:** procedimiento del apartado 9.11 (notificación a la AEPD en 72 horas).


## 10.3 Edad mínima: mayores de 18 años

En España, el consentimiento para el tratamiento de datos es válido a partir de los **14 años** (art. 7 LOPDGDD). Outfitario exige **18 años** por decisión propia: así evita tratar fotos corporales de menores, la necesidad del consentimiento de los padres y el riesgo de generar imágenes de menores con IA. Medidas:

- Fecha de nacimiento obligatoria y comprobada en el servidor; declaración expresa en los términos.
- Si se detecta que un usuario es menor (aviso, denuncia), se cierra la cuenta y se borran sus datos.
- Prohibido subir fotos de menores; la publicidad no se dirige a menores.


## 10.4 Fotos, derecho a la propia imagen y uso indebido

- La **Ley Orgánica 1/1982** protege el derecho al honor, a la intimidad y a la propia imagen. Por eso los términos establecen que **solo se pueden subir fotos de uno mismo**. En el probador, el usuario lo confirma cada vez.
- El catálogo **no incluye ropa interior ni de baño**, y el probador solo admite prendas exteriores: así se reduce el riesgo de generar imágenes sexualizadas.
- La **política de uso aceptable** prohíbe desnudos, contenido ofensivo y fotos de terceros o de menores. Incluye un canal de denuncia y la retirada inmediata del contenido.
- Las imágenes generadas son **privadas** y llevan la marca «Generada con IA». Difundir imágenes manipuladas de otra persona puede vulnerar sus derechos e incluso ser delito: los términos lo prohíben y Outfitario colaborará con las autoridades.


## 10.5 Reglamento Europeo de Inteligencia Artificial

El **Reglamento (UE) 2024/1689** clasifica los sistemas de IA por riesgo. Outfitario **no es de alto riesgo** (no está en el anexo III) y **no realiza prácticas prohibidas** del artículo 5: no reconoce emociones, no clasifica a las personas por rasgos sensibles a partir de datos biométricos y no manipula a colectivos vulnerables. Sí le afectan:

| Obligación | Qué exige | Cómo lo cumple Outfitario |
|---|---|---|
| Art. 50.1 · Interacción con IA | Informar de que se interactúa con un sistema de IA (si no es evidente). | Distintivo «Analizado con IA» en las sugerencias y el aviso de IA (`AI_NOTICE`). |
| Art. 50.2 · Marcado de contenido sintético | Los proveedores de sistemas que generan imágenes deben marcarlas de forma legible por máquina. | Se exige al proveedor del probador; Outfitario además conserva y añade metadatos de origen sintético (C2PA o IPTC). |
| Art. 50.4 · Ultrafalsificaciones | Quien despliega un sistema que genera imágenes de personas reales debe indicar que son artificiales. | Marca visible «Imagen generada con IA» en todas las imágenes del probador, también si se descargan. |
| Art. 4 · Alfabetización en IA | Quien usa IA debe tener conocimientos suficientes sobre ella. | Formación documentada del equipo (al inicio, el propio autor). |

**Fechas:** el artículo 4 se aplica desde febrero de 2025 y el 50 desde el **2 de agosto de 2026**. Según las fuentes consultadas, el paquete «Ómnibus digital» ha dado de plazo hasta el **2 de diciembre de 2026** para el marcado del artículo 50.2 en los sistemas comercializados antes de agosto de 2026. Hay que comprobar el texto publicado en el Diario Oficial de la UE antes del lanzamiento.

**Fase 3 (comunidad):** si se permitiera publicar looks para otros usuarios, Outfitario pasaría a ser una plataforma en línea sujeta al **Reglamento de Servicios Digitales (DSA)**: mecanismo de notificación y retirada, transparencia de los sistemas de recomendación, etc.


## 10.6 Servicios de la sociedad de la información (LSSI-CE)

- **Aviso legal (art. 10 de la Ley 34/2002):** nombre o razón social, NIF, domicilio, email de contacto y, si es una sociedad, sus datos registrales.
- **Cookies (art. 22.2):** Outfitario solo usa la cookie técnica del refresh token y la caché del service worker. Son estrictamente necesarias, así que **no requieren consentimiento**, aunque se informa de ellas en la política de cookies. No hay cookies de analítica ni de publicidad en la fase 1. Si se añadieran, haría falta un banner con «Rechazar» tan visible como «Aceptar» (guía de cookies de la AEPD).
- **Comunicaciones comerciales (arts. 20 y 21):** solo con consentimiento previo, identificadas como publicidad y con un enlace para darse de baja en cada envío.


## 10.7 Consumidores y suscripciones

Cuando haya planes de pago se aplica el **Real Decreto Legislativo 1/2007** (Ley General para la Defensa de los Consumidores y Usuarios):

- **Información previa:** precio final con IVA, periodicidad, renovación automática, cómo cancelar y funciones incluidas, antes de pagar.
- **Derecho de desistimiento de 14 días** en los contratos a distancia. Si el usuario pide empezar a usar Premium de inmediato, debe aceptarlo expresamente; si luego desiste, paga la parte proporcional.
- **Función de desistimiento en línea:** la Directiva (UE) 2023/2673 exige, desde el **19 de junio de 2026**, un botón claro tipo «Desistir del contrato aquí» durante todo el plazo. En junio de 2026 España aún no la había transpuesto, según la OCU, pero Outfitario lo implementa igualmente.
- **Cancelar debe ser tan fácil como contratar** (desde el portal de cliente, sin llamadas ni pasos ocultos). Aviso 7 días antes de cada renovación anual y antes de que termine una prueba gratuita.
- **Sin patrones oscuros:** ni casillas premarcadas, ni cuentas atrás falsas, ni presión para no cancelar.
- **Resolución de litigios:** la plataforma europea de resolución de litigios en línea dejó de funcionar en julio de 2025; no hay que enlazarla. Se indica un email de atención y, si se adhiere, el sistema arbitral de consumo.


## 10.8 Propiedad industrial e intelectual


### Elección del nombre: Outfitario

> **Comprobación del nombre (12/10/2026)**
> El primer nombre provisional del proyecto se descartó al comprobar que ya lo usaba una empresa española en activo, de un sector cercano (IA aplicada a la imagen de las personas), y que sus dominios .com, .es y .app estaban registrados por terceros. Usarlo habría supuesto un riesgo alto de conflicto de marca.
> El nombre elegido es **Outfitario** (de *outfit* + *armario*). A 12/10/2026, los dominios **outfitario.com**, **outfitario.es** y **outfitario.app** no estaban registrados, y no se encontró ninguna empresa, app ni marca pública con ese nombre.
> Antes de publicar hay que: (1) **registrar los tres dominios cuanto antes**, porque cuestan poco y evitan que otro se adelante; (2) buscar marcas idénticas o parecidas en el Localizador de marcas de la OEPM y en TMview de la EUIPO, en las clases 9, 42 y 35; y (3) **solicitar el registro de la marca**. Como el nombre combina palabras comunes, conviene registrar también la marca mixta (nombre + logotipo), que refuerza su carácter distintivo.

- **Registro de la marca:** en la OEPM para España (tasa de unos 125-150 € por la primera clase por vía electrónica; consultar la tasa vigente) o en la EUIPO para toda la UE (850 € por una clase). Clases recomendadas: **9** (software y apps descargables) y **42** (software como servicio); opcionalmente **35** (publicidad y afiliación).
- **Dominios:** registrar .com, .es y .app del nombre elegido el mismo día en que se decida.
- **Software propio:** los derechos de autor nacen con la obra. El historial de GitHub sirve como prueba de autoría y fecha; opcionalmente se puede inscribir en el Registro de la Propiedad Intelectual. El repositorio es **privado** y su licencia es «todos los derechos reservados».
- **Contenido de los usuarios:** los términos conceden a Outfitario una licencia limitada para tratar las fotos **solo para prestar el servicio**. El usuario sigue siendo el dueño de sus fotos.
- **Imágenes de producto** para «qué me falta» y el modo tienda: ilustraciones propias o catálogos de programas de afiliación con licencia. **Nunca** se copian imágenes de tiendas.


### Licencias de software de terceros

| Componente | Licencia | ¿Uso comercial? |
|---|---|---|
| Spring Boot, Spring Framework, Spring Security, Flyway Community | Apache 2.0 | Sí |
| Hibernate ORM 7 | Apache 2.0 | Sí |
| MySQL Community Server y Connector/J | GPL v2 (con la excepción FOSS en el conector) | Sí, usado como servicio en el servidor (no se distribuye) |
| Angular, Angular Material, Transloco, Capacitor | MIT | Sí |
| RxJS, springdoc-openapi, Material Symbols | Apache 2.0 | Sí |
| SDK de Anthropic para Java, Thumbnailator, Lombok | MIT | Sí |
| rembg (herramienta de recorte) | MIT | Sí; **revisar la licencia de cada modelo** (u2net: Apache 2.0; los modelos de BRIA son no comerciales) |
| Fuentes tipográficas | SIL Open Font License (las de Google Fonts) | Sí, alojadas en el propio servidor |

Antes de cada versión se genera el inventario de licencias: `npx license-checker --summary` en el frontend (Angular ya crea `3rdpartylicenses.txt` al compilar) y el plugin `license-maven-plugin` en el backend.


## 10.9 Accesibilidad

La **Ley 11/2023**, que transpone la Directiva Europea de Accesibilidad, se aplica desde el 28 de junio de 2025 a los servicios de comercio electrónico. Las **microempresas** de servicios (menos de 10 personas y hasta 2 millones de euros de facturación) están exentas. Aun así, Outfitario apunta a **WCAG 2.2 AA** desde el principio (apartado 8.9): así cumple de antemano si el proyecto crece y llega a más personas.


## 10.10 Publicidad, afiliación y recomendaciones

- Los outfits **nunca** se alteran a cambio de dinero: el motor solo usa el armario y los gustos del usuario.
- Los enlaces a tiendas para comprar una prenda que falta se marcan como **«Enlace de afiliado»**: la publicidad debe ser identificable (Ley General de Publicidad, art. 20 LSSI y la normativa de prácticas comerciales desleales).
- Si en el futuro alguna marca pagara por aparecer en las sugerencias de compra, se indicaría claramente como «Patrocinado».


## 10.11 Documentos legales que hay que redactar

| Documento | Contenido mínimo | Dónde se muestra |
|---|---|---|
| Aviso legal | Titular, NIF, domicilio, contacto, datos registrales. | Pie de la web y de la app |
| Política de privacidad | Información de los arts. 13 y 14 RGPD: responsable, finalidades, bases, plazos, destinatarios, transferencias, derechos, AEPD. | Registro, pie, Privacidad |
| Política de cookies | Cookies y almacenamiento usados y su finalidad. | Pie |
| Términos y condiciones | +18, cuenta, uso aceptable, licencia sobre el contenido, naturaleza orientativa de las recomendaciones y de la IA, responsabilidad, baja, ley aplicable. | Registro (aceptación versionada) |
| Aviso de IA | Qué IA se usa, para qué, cómo se etiquetan las imágenes, sus limitaciones y cómo desactivarla. | Alta de prendas, probador, Privacidad |
| Política de uso aceptable | Solo fotos propias; contenido prohibido; denuncias; consecuencias. | Registro, probador |
| Condiciones de suscripción (F2) | Precio con IVA, renovación, cancelación, desistimiento, reembolsos. | Antes del pago |

Cada documento se versiona en la tabla `legal_documents` y cada aceptación queda registrada en `user_consents` con la versión aceptada: esa es la prueba ante la AEPD.


## 10.12 Para empezar a cobrar

- **Alta en Hacienda** (modelo 036 o 037) en el epígrafe de servicios informáticos y **alta en la Seguridad Social** como autónomo (existe una cuota reducida para los nuevos autónomos) o constitución de una sociedad limitada.
- **IVA:** 21 % en España. A partir de 10.000 € anuales de ventas a consumidores de otros países de la UE, se aplica el IVA del país del cliente mediante la **ventanilla única (OSS)**. En las ventas a través de las tiendas de apps, la tienda suele liquidar el IVA.
- **Facturación** de cada cobro y conservación de las facturas durante 6 años.
- Recomendable contar con un **gestor** y un **seguro de responsabilidad civil y ciberriesgos** cuando haya usuarios de pago.


## 10.13 Resumen de acciones legales por fase

| Momento | Acciones |
|---|---|
| Durante el curso (F1) | - Datos de prueba propios<br>• Borradores de los textos legales<br>• Consentimientos, exportación y borrado funcionando<br>• Edad mínima de 18 años y política de uso aceptable |
| Antes de abrir al público | - **Registrar los dominios y la marca Outfitario**<br>• Revisión por un abogado<br>• EIPD y registro de actividades<br>• DPA con cada proveedor<br>• Textos legales definitivos |
| Antes de cobrar (F2) | - Alta fiscal<br>• Condiciones de suscripción y botón de desistimiento<br>• Facturación e IVA (OSS)<br>• Revisión de las normas de pago de las tiendas de apps |
| Si hay comunidad (F3) | - Obligaciones del Reglamento de Servicios Digitales<br>• Moderación y canal de denuncias reforzado |


# 11. Plan de pruebas


## 11.1 Estrategia

Se sigue la **pirámide de pruebas**: muchas pruebas unitarias (rápidas y baratas), un número moderado de pruebas de integración (con base de datos y HTTP reales) y pocas pruebas de extremo a extremo (lentas pero muy realistas). El motor de recomendación, que es lógica pura, se desarrolla guiado por pruebas: primero el test con el caso de estilismo y después el código.

| Nivel | Qué se prueba | Herramientas | Cuándo |
|---|---|---|---|
| Unitarias (~70 %) | Dominio, motor de outfits, color, aprendizaje, utilidades, servicios con dependencias simuladas | JUnit 5, AssertJ, Mockito · Vitest | En cada compilación |
| Integración (~20 %) | Repositorios contra MySQL, controladores con seguridad, migraciones Flyway | Spring Boot Test con MySQL (WampServer, contenedor de CI o Testcontainers) | En cada push (CI) |
| Extremo a extremo (~10 %) | Flujos completos en el navegador | Playwright | Antes de cada versión |
| No funcionales | Rendimiento, seguridad, accesibilidad, usabilidad | k6, OWASP ZAP, Lighthouse/axe, usuarios reales | Antes de la entrega |


## 11.2 Pruebas ya automatizadas en el esqueleto

El esqueleto que acompaña a esta documentación ya incluye estas pruebas, **todas superadas**:

| Prueba | Casos | Qué demuestra |
|---|---|---|
| `GarmentTest` (backend) | 3 | Confirmar un borrador lo activa; no se puede confirmar dos veces; registrar usos guarda la fecha más reciente. |
| `MediaSecurityTest` (backend) | 4 | Bloqueo del *path traversal*; URLs firmadas que no se pueden manipular y caducan; redimensionado y eliminación de EXIF; rechazo de ficheros que no son imágenes. |
| `ColorHarmonyTest` (backend) | 6 | CIEDE2000 frente a los datos de referencia de Sharma; conversión a CIELAB; armonías (neutros + acento, análogos, complementarios, choque). |
| `app.spec.ts` (frontend) | 2 | La aplicación arranca y contiene el router. |
| `auth.interceptor.spec.ts` (frontend) | 2 | Sin sesión no se envía cabecera; tras el login se añade el token Bearer. |
| `OutfitarioBackendApplicationTests` | 1 | El contexto completo arranca contra MySQL (Flyway + validación del esquema). Se ejecuta en el CI con un contenedor MySQL 8.4. |

*MediaSecurityTest.java (path traversal)*
```java
    void elAlmacenamientoRechazaPathTraversal(@TempDir Path dir) {
        LocalStorageService storage = new LocalStorageService(dir.toString());
        for (String malicious : new String[]{"../secreto.txt", "a/../../b", "/etc/passwd", "C:/Windows/win.ini", ""}) {
            assertThatThrownBy(() -> storage.put(malicious, new byte[]{1}, "image/jpeg"))
                    .isInstanceOf(IllegalArgumentException.class);
        }
        storage.put("users/u1/garments/g1/original.jpg", new byte[]{1, 2, 3}, "image/jpeg");
        assertThat(storage.get("users/u1/garments/g1/original.jpg")).containsExactly(1, 2, 3);
        storage.deletePrefix("users/u1");
        assertThat(dir.resolve("users/u1")).doesNotExist();
```

*MediaSecurityTest.java (EXIF)*
```java
    void lasFotosSeRedimensionanYPierdenLosMetadatosExif() throws Exception {
        byte[] jpegWithExif = insertExif(jpeg(3000, 2000));
        assertThat(new String(jpegWithExif, StandardCharsets.ISO_8859_1)).contains("Exif");

        ImageProcessor.ProcessedImage out = new ImageProcessor().normalize(jpegWithExif);

        assertThat(out.width()).isEqualTo(2048);
        assertThat(out.height()).isEqualTo(1365);
        assertThat(new String(out.jpeg(), StandardCharsets.ISO_8859_1)).doesNotContain("Exif");
        assertThat(new ImageProcessor().thumbnail(jpegWithExif).width()).isEqualTo(400);
```

Además se ejecutaron manualmente, con el backend contra MySQL 9.1, las 14 pruebas de seguridad de la API del apartado 6.7 y una prueba de extremo a extremo con Chrome automatizado: abrir la app, redirigir al login, iniciar sesión, ver las 19 prendas, filtrar por calzado y recargar la página manteniendo la sesión.

Para ejecutar las pruebas: `mvnw.cmd test` en `backend/` (el test de contexto necesita la BD arrancada) y `npx ng test --watch=false` en `frontend/`.


## 11.3 Casos de prueba del sistema

| ID | RF | Caso | Resultado esperado | Tipo |
|---|---|---|---|---|
| CP-01 | RF-01 | Registro con fecha de nacimiento de hace 17 años | 400; la cuenta no se crea | I |
| CP-02 | RF-01 | Registro con un email ya usado | Mismo mensaje que un registro correcto; no se revela que existe | I |
| CP-03 | RF-02 | Enlace de verificación usado dos veces o caducado | Error; la cuenta sigue sin verificar | I |
| CP-04 | RF-03 | 5 contraseñas erróneas seguidas | Bloqueo de 15 minutos (429) ✔ comprobado | I |
| CP-05 | RF-04 | Reutilizar un refresh token ya rotado | 401 y revocación de la familia ✔ comprobado | I |
| CP-06 | RF-07 | Retirar el consentimiento de fotos corporales | Se borran las fotos y las imágenes del probador | I |
| CP-07 | RF-08 | Exportar mis datos | ZIP con JSON válido y todas las imágenes del usuario, y solo las suyas | E2E |
| CP-08 | RF-09 | Baja y paso de 14 días (reloj simulado) | No queda ninguna fila ni fichero del usuario | I |
| CP-09 | RF-14 | Subir un PDF renombrado a .jpg | 415 / rechazo ✔ comprobado (unitario) | U |
| CP-10 | RF-14 | Subir una foto con GPS en el EXIF | La imagen guardada no tiene EXIF ✔ comprobado (unitario) | U |
| CP-11 | RF-16 | IA desactivada por flag o sin cuota | El alta continúa en modo manual | I |
| CP-12 | RF-18 | Pedir la prenda de otro usuario | 404 ✔ comprobado | I |
| CP-13 | RF-20 | Prenda en la lavandería | No aparece en los outfits generados | U |
| CP-14 | RF-23 | Armario sin calzado | Mensaje de qué falta, sin outfits | U |
| CP-15 | RF-23 | Ocasión «entrevista» con prendas de formalidad 1-2 | Ningún outfit con prendas fuera de rango | U |
| CP-16 | RF-23 | 100 prendas, 5 outfits | Respuesta en menos de 2 s | Rend. |
| CP-17 | RF-23 | Dos prendas con estampado llamativo | Nunca aparecen juntas | U |
| CP-18 | RF-29 | 10 «no me gusta» sobre un color | Ese color baja en el ranking de las siguientes generaciones | U |
| CP-19 | RF-26 | «No me gusta» sobre una combinación | No se vuelve a proponer en 30 días | U |
| CP-20 | RF-33 | Armario de demo | La camisa blanca aparece entre los básicos con más outfits desbloqueados | I |
| CP-21 | RF-37 | Escanear una prenda casi idéntica a una que ya se tiene | Veredicto «no recomendada» por duplicado | U |
| CP-22 | RF-39 | Escaneo sin decidir tras 30 días | Borrado del escaneo, la candidata y la imagen | I |
| CP-23 | RF-44 | Apagar el flag SHOP_MODE | El endpoint responde 404/403 y la app oculta la opción | I |
| CP-24 | RF-43 | Usuario sin ROLE_ADMIN llama a /admin | 403 ✔ comprobado | I |
| CP-25 | RNF-03 | Carga inicial de la PWA | JS inicial < 100 KB comprimido ✔ (79 KB medidos) | Rend. |
| CP-26 | RNF-11 | Pantallas principales con Lighthouse | Accesibilidad ≥ 90 | Acc. |

Tipos: U = unitaria, I = integración, E2E = extremo a extremo, Rend. = rendimiento, Acc. = accesibilidad.


## 11.4 Pruebas de integración con la base de datos

- **En el PC:** una base de datos `outfitario_test` en el MySQL de WampServer y un perfil `test` que apunta a ella. Flyway la crea desde cero en cada ejecución (`spring.flyway.clean-disabled=false` solo en ese perfil).
- **En GitHub Actions:** un contenedor MySQL 8.4 como servicio del trabajo (ya configurado en `.github/workflows/ci.yml`).
- **Alternativa:** Testcontainers levanta un MySQL desechable por test. Es lo más limpio, pero requiere Docker Desktop.
- Los tests con reloj usan el bean `Clock` (inyectable), así se puede «adelantar el tiempo» para probar caducidades y bajas.


## 11.5 Pruebas de rendimiento

Con **k6** (gratuito) se simulan 50 usuarios que inician sesión, listan su armario y generan outfits durante 5 minutos. Criterios: percentil 95 < 300 ms en las lecturas y < 2 s en la generación, y 0 % de errores. El motor tiene además una prueba de tiempo con un armario sintético de 100 prendas.


## 11.6 Pruebas de usabilidad

Con **5 personas** del público objetivo (con 5 usuarios se detectan la mayoría de los problemas graves de usabilidad). Cada una hace estas tareas mientras piensa en voz alta, sin ayuda:

1. Registrarse y completar el cuestionario inicial.
2. Añadir tres prendas con la cámara.
3. Conseguir un outfit para ir a trabajar mañana y valorarlo.
4. Averiguar qué prenda le conviene comprar.
5. En el modo tienda, saber si una prenda (foto de prueba) combina con su armario.
6. Descargar sus datos y encontrar cómo borrar la cuenta.

Se mide si completa cada tarea, el tiempo y los errores, y al final responde el cuestionario **SUS** (System Usability Scale, 10 preguntas). Objetivo: SUS ≥ 75 y todas las tareas completadas por al menos 4 de 5 personas.


## 11.7 Criterios de aceptación de la entrega

- Todos los requisitos **Imprescindibles** de la fase 1 implementados y con sus casos de prueba superados.
- Integración continua en verde; cobertura ≥ 70 % en servicios y motor (informe de JaCoCo).
- OWASP ZAP sin alertas altas; Lighthouse ≥ 90 en accesibilidad.
- Exportación y borrado de cuenta comprobados de principio a fin.
- Demo desplegada y accesible, con la cuenta de prueba.


# 12. Despliegue y puesta en producción


## 12.1 Entornos

| Entorno | Dónde | Base de datos | Para qué |
|---|---|---|---|
| Desarrollo | PC del alumno: `ng serve` + `spring-boot:run` | MySQL 9.1 de WampServer (3308) con datos de demo | Programar y probar |
| Integración continua | GitHub Actions (Ubuntu) | Contenedor MySQL 8.4 desechable | Compilar y probar cada cambio |
| Demo / producción | VPS en la UE con Docker Compose | MySQL 8.4 LTS en contenedor, con volumen y copias | Presentación del proyecto y, después, usuarios reales |

![Figura 34. Diagrama de despliegue: desarrollo, GitHub y producción](diagramas/20-despliegue.png)

*Figura 34. Diagrama de despliegue: desarrollo, GitHub y producción*


## 12.2 Contenedores

La carpeta `deploy/` del repositorio contiene las plantillas de producción. **No se han podido probar en el equipo de desarrollo porque no tiene Docker instalado**: se probarán al contratar el servidor. Siguen las prácticas habituales: compilación en varias etapas, imagen final mínima, usuario sin privilegios y MySQL sin puertos abiertos a Internet.

*deploy/Dockerfile.backend*
```dockerfile
# ---------------------------------------------------------------------
#  Outfitario · imagen del backend (se construye desde la raíz del repositorio)
#  docker build -f deploy/Dockerfile.backend -t outfitario-backend .
#  Plantilla para la fase de despliegue: no se ha podido probar en el
#  equipo de desarrollo porque no tiene Docker instalado.
# ---------------------------------------------------------------------

# Etapa 1: compilar con el JDK y el wrapper de Maven del proyecto
FROM eclipse-temurin:25-jdk AS build
WORKDIR /app
COPY backend/.mvn .mvn
COPY backend/mvnw backend/pom.xml ./
RUN chmod +x mvnw && ./mvnw -B dependency:go-offline
COPY backend/src src
# Los tests ya se ejecutan en GitHub Actions antes de llegar aquí
RUN ./mvnw -B -DskipTests package

# Etapa 2: imagen final solo con el JRE (más pequeña y con menos superficie de ataque)
FROM eclipse-temurin:25-jre
RUN useradd --system --uid 10001 outfitario && mkdir -p /data/uploads && chown outfitario /data/uploads
WORKDIR /app
COPY --from=build /app/target/outfitario-backend-*.jar app.jar
USER outfitario
EXPOSE 8080
ENV SPRING_PROFILES_ACTIVE=prod \
    STORAGE_DIR=/data/uploads
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
```

*deploy/Dockerfile.frontend*
```dockerfile
# ---------------------------------------------------------------------
#  Outfitario · imagen del frontend: compila la PWA y la sirve con Nginx,
#  que además hace de proxy de /api hacia el backend.
#  Plantilla no probada en el equipo de desarrollo (sin Docker).
# ---------------------------------------------------------------------
FROM node:24-alpine AS build
WORKDIR /app
COPY frontend/package*.json ./
RUN npm ci
COPY frontend/ ./
RUN npx ng build

FROM nginx:stable-alpine
COPY deploy/nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/outfitario-frontend/browser /usr/share/nginx/html
EXPOSE 80 443
```

*deploy/docker-compose.yml*
```yaml
# Producción en un VPS: docker compose --env-file .env.prod up -d --build
# (se ejecuta desde la carpeta deploy/). Plantilla no probada en el equipo de desarrollo.
services:
  db:
    image: mysql:8.4
    restart: unless-stopped
    environment:
      MYSQL_DATABASE: outfitario
      MYSQL_USER: outfitario_app
      MYSQL_PASSWORD: ${DB_PASSWORD}
      MYSQL_ROOT_PASSWORD: ${DB_ROOT_PASSWORD}
    volumes:
      - db-data:/var/lib/mysql
    healthcheck:
      test: ["CMD", "mysqladmin", "ping", "-h", "127.0.0.1", "-uroot", "-p${DB_ROOT_PASSWORD}"]
      interval: 10s
      retries: 12
    # Sin "ports": MySQL no es accesible desde Internet, solo desde la red interna

  backend:
    build:
      context: ..
      dockerfile: deploy/Dockerfile.backend
    restart: unless-stopped
    environment:
      DB_HOST: db
      DB_PORT: "3306"
      DB_USER: outfitario_app
      DB_PASSWORD: ${DB_PASSWORD}
      JWT_SECRET: ${JWT_SECRET}
      CORS_ORIGINS: ${CORS_ORIGINS}
      AI_PROVIDER: ${AI_PROVIDER:-manual}
      ANTHROPIC_API_KEY: ${ANTHROPIC_API_KEY:-}
      AI_MODEL: ${AI_MODEL:-claude-opus-5-5}
    volumes:
      - uploads:/data/uploads
    depends_on:
      db:
        condition: service_healthy

  frontend:
    build:
      context: ..
      dockerfile: deploy/Dockerfile.frontend
    restart: unless-stopped
    ports:
      - "80:80"
      - "443:443"
    volumes:
      - /etc/letsencrypt:/etc/letsencrypt:ro
      - /var/www/certbot:/var/www/certbot:ro
    depends_on:
      - backend

volumes:
  db-data:
  uploads:
```

El fichero `deploy/nginx.conf` sirve la PWA, hace de proxy de `/api` hacia el backend (mismo origen, sin CORS), fuerza HTTPS, añade las cabeceras de seguridad del capítulo 9 y evita que el navegador guarde en caché el service worker (si lo hiciera, las actualizaciones tardarían en llegar).


## 12.3 Alojamiento y costes

Precios orientativos a octubre de 2026 (comprobarlos al contratar). Se eligen proveedores con centros de datos en la UE para simplificar el cumplimiento del RGPD.

| Necesidad | Opción recomendada | Coste aproximado |
|---|---|---|
| Servidor | VPS de 2 vCPU y 4 GB de RAM en la UE (Hetzner, OVHcloud, IONOS, Scaleway...) | 5-10 €/mes |
| Imágenes | Almacenamiento de objetos compatible con S3 en la UE | 1-6 €/mes al principio |
| Dominio | .com o .es del nombre definitivo (y .app, opcional) | 10-20 €/año cada uno |
| Certificado HTTPS | Let's Encrypt con Certbot | 0 € |
| Email transaccional | Proveedor europeo con plan gratuito para pocos envíos diarios | 0 € al principio |
| Copias externas | Bucket en otro proveedor de la UE | 1-3 €/mes |
| Monitorización | Uptime Kuma autoalojado o un plan gratuito de un servicio de disponibilidad | 0 € |

Para la presentación de clase basta con el VPS más pequeño durante uno o dos meses, o incluso con una demo en local. Coste total del curso: **menos de 20 €** (más los céntimos de la IA, si se activa).


## 12.4 Integración continua

![Figura 35. Flujo de trabajo con ramas, pull requests y GitHub Actions](diagramas/24-integracion-continua.png)

*Figura 35. Flujo de trabajo con ramas, pull requests y GitHub Actions*

*.github/workflows/ci.yml*
```yaml
# Integración continua: cada push o pull request compila y prueba backend y frontend.
name: CI

on:
  push:
    branches: [main]
  pull_request:

permissions:
  contents: read

jobs:
  backend:
    runs-on: ubuntu-latest
    services:
      mysql:
        image: mysql:8.4
        env:
          MYSQL_ROOT_PASSWORD: root_solo_para_ci
          MYSQL_DATABASE: outfitario
          MYSQL_USER: outfitario_app
          MYSQL_PASSWORD: password_solo_para_ci
        ports: ['3306:3306']
        options: >-
          --health-cmd="mysqladmin ping -h 127.0.0.1 -uroot -proot_solo_para_ci"
          --health-interval=10s --health-timeout=5s --health-retries=12
    defaults:
      run:
        working-directory: backend
    steps:
      - uses: actions/checkout@v5
      - uses: actions/setup-java@v5
        with:
          distribution: temurin
          java-version: '25'
          cache: maven
      - name: Compilar y ejecutar los tests
        env:
          DB_HOST: 127.0.0.1
          DB_PORT: '3306'
          DB_USER: outfitario_app
          DB_PASSWORD: password_solo_para_ci
        run: |
          chmod +x mvnw
          export JWT_SECRET="$(openssl rand -base64 48)"
          ./mvnw -B verify

  frontend:
    runs-on: ubuntu-latest
    defaults:
      run:
        working-directory: frontend
    steps:
      - uses: actions/checkout@v5
      - uses: actions/setup-node@v5
        with:
          node-version: '24'
          cache: npm
          cache-dependency-path: frontend/package-lock.json
      - run: npm ci
      - run: npx ng test --watch=false
      - run: npx ng build
```


## 12.5 Puesta en producción paso a paso

1. **Contratar el VPS** (Ubuntu LTS) y apuntar el dominio a su IP (registro DNS A).
2. **Asegurar el servidor:** acceso SSH solo con clave (sin contraseña ni root), cortafuegos que solo abra los puertos 22, 80 y 443, y actualizaciones automáticas de seguridad.
3. **Instalar Docker** y el plugin Compose.
4. **Clonar el repositorio** (con una *deploy key* de solo lectura) y crear `deploy/.env.prod` a partir de `.env.prod.example` con secretos nuevos y largos.
5. **Obtener el certificado:** `certbot certonly --standalone -d TU_DOMINIO` (antes de arrancar Nginx) y programar la renovación automática.
6. **Arrancar:** `docker compose --env-file .env.prod up -d --build` desde `deploy/`. Flyway crea las tablas en el primer arranque.
7. **Comprobar** `https://TU_DOMINIO/actuator/health` (debe responder `UP`), el login, las cabeceras (securityheaders.com) y el certificado.
8. **Programar las copias de seguridad** (apartado 5.13) y la monitorización.
9. Repasar la **lista de comprobación del apartado 9.13**.


## 12.6 Mantenimiento

- **Actualizaciones:** Dependabot propone las de las dependencias; las imágenes base se reconstruyen una vez al mes.
- **Nuevas versiones:** se etiqueta `vX.Y.Z` y se despliega con `git pull` + `docker compose up -d --build`. Flyway aplica las migraciones nuevas al arrancar.
- **Vuelta atrás:** se conserva la imagen anterior y una copia de la BD previa a cada migración.
- **Revisión mensual:** costes de IA, errores en los logs, espacio en disco y prueba de restauración de una copia.


# 13. Planificación y gestión del proyecto


## 13.1 Metodología

Al ser un proyecto **individual** y con fecha fija, no se usa Scrum (está pensado para equipos), sino un **Kanban personal** con **hitos semanales**:

- **Tablero en GitHub Projects** con las columnas *Pendiente → Esta semana → En curso → Revisión → Hecho*. Cada tarjeta es un issue enlazado a sus commits.
- **Límite de 2 tareas en curso** a la vez: terminar antes de empezar otra cosa.
- **Revisión semanal** (domingo, 30 minutos): qué se ha hecho, qué se ha retrasado y qué se recorta si hace falta. Si es posible, se enseña al profesor cada dos semanas.
- **Priorización MoSCoW** (capítulo 3): primero lo Imprescindible; lo Deseable solo si sobra tiempo.
- **Registro de horas** por tarea (en la propia tarjeta) para comparar con la estimación y aprender a estimar mejor.


## 13.2 Calendario

Del 13 de octubre al 18 de diciembre de 2026 (10 semanas). La fecha exacta de entrega está por confirmar: si cambia, se mueven los hitos y se recorta según el apartado 13.3. La dedicación prevista es de unas **23 horas por semana**.

| Tarea | h | 13/10 | 20/10 | 27/10 | 3/11 | 10/11 | 17/11 | 24/11 | 1/12 | 8/12 | 15/12 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| Análisis, requisitos y diseño (este documento) | 20 |  |  |  |  |  |  |  |  |  |  |
| Bocetos y guía de estilo | 6 |  |  |  |  |  |  |  |  |  |  |
| Repositorio, esqueleto, Flyway e integración continua | 6 |  |  |  |  |  |  |  |  |  |  |
| Autenticación completa y consentimientos | 22 |  |  |  |  |  |  |  |  |  |  |
| Armario (backend): alta con foto, imágenes, colores, IA | 26 |  |  |  |  |  |  |  |  |  |  |
| Armario (frontend): rejilla, cámara, detalle | 24 |  |  |  |  |  |  |  |  |  |  |
| Motor de outfits y aprendizaje | 32 |  |  |  |  |  |  |  |  |  |  |
| Avatar 2D y vista de outfit | 14 |  |  |  |  |  |  |  |  |  |  |
| Qué me falta y modo tienda | 20 |  |  |  |  |  |  |  |  |  |  |
| Privacidad: exportar, borrar, tareas programadas | 10 |  |  |  |  |  |  |  |  |  |  |
| Administración y estadísticas | 10 |  |  |  |  |  |  |  |  |  |  |
| Pruebas (continuas, usabilidad, seguridad) | 18 |  |  |  |  |  |  |  |  |  |  |
| Despliegue de la demo | 8 |  |  |  |  |  |  |  |  |  |  |
| Memoria final y presentación | 16 |  |  |  |  |  |  |  |  |  |  |
| **Hitos** |  |  | **H1** |  | **H2** |  | **H3** |  | **H4** |  | **H5** |
| **Total** | **232** |  |  |  |  |  |  |  |  |  |  |

Morado oscuro: dedicación principal · morado claro: dedicación parcial · coral: hito.

| Hito | Fecha | Entregable |
|---|---|---|
| H1 | 25/10 | Diseño cerrado: requisitos, BD, arquitectura y bocetos (esta documentación) |
| H2 | 8/11 | Cuenta completa: registro, verificación, login, consentimientos y perfil |
| H3 | 22/11 | Armario completo: alta con foto, análisis, edición y rejilla en el móvil |
| H4 | 6/12 | Outfits, aprendizaje, qué me falta y modo tienda funcionando |
| H5 | 18/12 | Entrega: pruebas, demo desplegada, memoria y presentación |

El mismo calendario está en formato Mermaid en `docs/diagramas/23-planificacion-gantt.mmd` para verlo y editarlo en GitHub.


## 13.3 Plan de contingencia

Si el proyecto se retrasa, se recorta en este orden, protegiendo siempre el núcleo (armario + outfits + aprendizaje + privacidad):

1. Estadísticas avanzadas (se dejan las básicas).
2. Interfaz del panel de administración (los catálogos se gestionan desde phpMyAdmin).
3. Detalle visual del avatar (se muestra el outfit como «flat lay», con las prendas en rejilla).
4. Modo tienda simplificado (compatibilidad y prendas parecidas, sin coste por uso).
5. Análisis con IA (se queda el modo manual con detección de color, que ya cumple los requisitos).


## 13.4 Riesgos

| ID | Riesgo | Probab. | Impacto | Mitigación |
|---|---|---|---|---|
| R1 | Curva de aprendizaje (Spring Security, JPA avanzado, Angular 22) | Alta | Alto | Esqueleto ya verificado con las partes difíciles; tutoriales oficiales; preguntar pronto al profesor. |
| R2 | El motor de outfits resulta más complejo de lo previsto | Media | Alto | Versión mínima primero (filtros + color + formalidad) e ir añadiendo criterios; tests para cada regla. |
| R3 | Cambios de precio o de condiciones de las APIs de IA | Media | Medio | Modo manual gratuito; interruptor para apagarla; límite de gasto en la consola. |
| R4 | Pérdida de código o de datos | Baja | Alto | GitHub con commits diarios; copias de la BD; nada importante solo en el portátil. |
| R5 | Problemas con WampServer (MySQL frente a MariaDB, puertos) | Media | Medio | Puerto 3308 documentado; script 00; guía de errores (capítulo 17). |
| R6 | Rendimiento en el móvil con muchas fotos | Media | Medio | Compresión en el cliente, miniaturas, carga diferida, paginación. |
| R7 | La fecha de entrega se adelanta | Media | Alto | Producto usable desde H4; plan de contingencia (13.3). |
| R8 | Que otra persona registre antes el nombre «Outfitario» o sus dominios | Baja | Alto | Registrar los dominios ya y solicitar la marca antes del lanzamiento (capítulo 10). |
| R9 | Enfermedad u otros imprevistos | Baja | Alto | Margen en la última semana; priorización MoSCoW. |


## 13.5 Gestión del repositorio en GitHub

*Estructura del repositorio*
```text
outfitario/                       (repositorio privado; monorepo)
├── README.md                 presentación, puesta en marcha y estado
├── .gitignore · .vscode/extensions.json
├── .github/
│   ├── workflows/ci.yml      integración continua (backend + frontend)
│   └── dependabot.yml        avisos de dependencias
├── backend/                  Spring Boot (incluye las migraciones en src/main/resources/db)
├── frontend/                 Angular (PWA)
├── database/                 script de creación de la BD y del usuario, consultas de ejemplo
├── deploy/                   Docker, Nginx y docker-compose de producción
└── docs/
    ├── Outfitario_Documentacion_Proyecto.docx   (este documento)
    ├── Outfitario_Documentacion_Proyecto.md     (versión navegable en GitHub)
    └── diagramas/            PNG + fuentes Mermaid (.mmd) editables
```

- **Repositorio privado**, con el profesor invitado como colaborador de solo lectura. Si es público, cualquiera puede copiar la idea y el código.
- **Ramas (GitHub Flow):** `main` siempre funciona y está protegida (solo se fusiona con la integración continua en verde); cada tarea en una rama `feature/nombre-corto` con su *pull request*, aunque se trabaje solo, porque deja un historial claro y pasa por el CI.
- **Commits convencionales:** `feat(wardrobe): alta de prendas con foto`, `fix(auth): rotación del refresh token`, `docs: diagrama de despliegue`, `test(engine): regla de estampados`. Pequeños y frecuentes (al menos uno al día de trabajo).
- **Issues** con etiquetas de tipo (`feat`, `bug`, `docs`), área (`backend`, `frontend`, `db`) y prioridad; un **milestone** por hito (H1-H5).
- **Versiones:** etiquetas semánticas (`v0.1.0` en H2... `v1.0.0` en la entrega) con notas de cambios.
- **Secretos:** nunca en el repositorio; activar *secret scanning* y *push protection*.


## 13.6 Entorno de trabajo en VS Code

| Extensión | Identificador | Para qué |
|---|---|---|
| Extension Pack for Java | `vscjava.vscode-java-pack` | Java: compilar, depurar, tests, Maven (incluye el soporte de Lombok). |
| Spring Boot Extension Pack | `vmware.vscode-boot-dev-pack` | Spring Initializr, panel de la app, ayuda en `application.yml`. |
| Angular Language Service | `angular.ng-template` | Autocompletado y errores en las plantillas. |
| Vitest | `vitest.explorer` | Ejecutar los tests del frontend desde el editor. |
| ESLint · Prettier · EditorConfig | `dbaeumer.vscode-eslint` · `esbenp.prettier-vscode` · `editorconfig.editorconfig` | Estilo de código uniforme. |
| GitLens | `eamodio.gitlens` | Historial y autoría de cada línea. |
| REST Client | `humao.rest-client` | Probar la API con ficheros `.http` versionados. |
| SonarQube for IDE | `sonarsource.sonarlint-vscode` | Detecta errores y problemas de seguridad mientras se escribe. |
| Markdown Mermaid | `bierner.markdown-mermaid` | Ver y editar los diagramas `.mmd` del repositorio. |

El fichero `.vscode/extensions.json` del repositorio las recomienda automáticamente al abrir la carpeta. Ajustes recomendados: formatear al guardar, Java 25 como JDK del proyecto y codificación UTF-8.


# 14. Presupuesto y costes


## 14.1 Coste del desarrollo

Aunque el desarrollo lo hace el propio alumno, conviene valorarlo como si se encargara a un profesional. Esto da una idea del valor del proyecto y sirve para el plan de empresa:

| Concepto | Cálculo | Importe |
|---|---|---|
| Desarrollo de la fase 1 | 232 horas × 20 €/h (desarrollador junior) | 4.640 € |
| Herramientas de desarrollo | VS Code, JDK, Node, WampServer, GitHub: gratuitas | 0 € |
| IA durante el desarrollo (opcional) | Pruebas con unas 200 fotos | < 5 € |
| **Total valorado** |  | **≈ 4.645 €** |


## 14.2 Costes fijos

| Concepto | Durante el curso | Al lanzar (al mes) | Pago único al lanzar |
|---|---|---|---|
| Servidor VPS en la UE | 0 € (local) | ≈ 8 € |  |
| Almacenamiento de imágenes y copias | 0 € | ≈ 5 € |  |
| Dominios (.com, .es, .app) | opcional | ≈ 3 € (prorrateado) |  |
| Email transaccional | 0 € | 0 € (plan gratuito) |  |
| Registro de la marca (OEPM, clases 9 y 42) |  |  | ≈ 150-250 € |
| Revisión legal (textos, EIPD) |  |  | ≈ 500-1.500 € (estimación) |
| Cuentas de desarrollador (fase 2) |  | Apple: 99 $/año (≈ 8 €/mes) | Google Play: 25 $ |
| Seguro de responsabilidad y ciberriesgos |  | ≈ 20-40 € (con usuarios de pago) |  |
| **Total** | **< 20 € en todo el curso** | **≈ 16 €/mes** (sin seguro ni Apple) | **≈ 700-1.800 €** |


## 14.3 Coste variable por usuario

El coste que crece con los usuarios es sobre todo la **IA**. Con las estimaciones del apartado 6.9 (≈ 0,017 $ por análisis con Opus 5.5, 0,0085 $ con Sonnet 5.5 y 0,0004 $ con Haiku 5.5) y unos 0,075 $ por imagen del probador:

| Perfil de uso (al mes) | Opus 5.5 | Sonnet 5.5 | Haiku 5.5 |
|---|---|---|---|
| Usuario gratuito: 5 análisis + 3 escaneos | 0,14 $ | 0,07 $ | 0,003 $ |
| Primer mes del usuario gratuito: 30 análisis (alta del armario) | 0,51 $ | 0,26 $ | 0,012 $ |
| Usuario Premium: 15 análisis + 10 escaneos + 10 pruebas del probador | 1,18 $ | 0,96 $ | 0,76 $ |

Almacenamiento: unas 100 fotos por usuario (original + miniatura) son ≈ 45 MB. Mil usuarios ocupan ≈ 45 GB, unos pocos euros al mes.


## 14.4 Rentabilidad y punto de equilibrio

Ingreso neto de una suscripción mensual de 4,99 €: sin IVA (21 %) quedan 4,12 €, y tras la comisión de la pasarela (≈ 1,5 % + 0,25 €) quedan **≈ 3,80 €**. Escenarios (con dólares ≈ euros):

| Escenario | Con Opus 5.5 para todos | Con Haiku 5.5 para todos |
|---|---|---|
| 1.000 usuarios activos, 4 % Premium (40) | Ingresos 152 € − IA 182 € − fijos 20 € = **−50 €/mes** | Ingresos 152 € − IA 33 € − fijos 20 € = **+99 €/mes** |
| 10.000 usuarios activos, 5 % Premium (500) | Ingresos 1.900 € − IA 1.920 € − fijos 60 € = **−80 €/mes** | Ingresos 1.900 € − IA 410 € − fijos 60 € = **+1.430 €/mes** |

> **Conclusión de negocio**
> Los costes fijos son tan bajos que **bastan unos 6 suscriptores para cubrir la infraestructura**. Lo que decide la rentabilidad a escala es **qué modelo de IA se usa en el plan gratuito**. Como el modelo se cambia con una variable (`AI_MODEL`), la decisión se tomará con datos: se mide la precisión de cada modelo con un conjunto de unas 100 fotos de prendas y se elige la mejor relación calidad-coste para cada plan. Otras palancas: limitar el análisis con IA del plan gratuito al alta inicial del armario (después, el modo manual con detección de color) y los ingresos por afiliación (capítulo 15).


# 15. Modelo de negocio y monetización


## 15.1 Modelo freemium

Los límites viven en la tabla `plan_entitlements`: se pueden ajustar o crear ofertas sin tocar el código.

| Ventaja | Gratis | Premium |
|---|---|---|
| Prendas en el armario | Hasta 100 | Ilimitadas |
| Análisis automático con IA | 30 al mes | 300 al mes |
| Generaciones de outfits | 10 al día | Ilimitadas |
| Modo tienda | 5 escaneos al mes | Ilimitado |
| Probador virtual con tu foto | — | 30 al mes |
| Qué me falta y aprendizaje | ✔ | ✔ |
| Calendario de looks | ✔ | ✔ |
| Estadísticas avanzadas (coste por uso, evolución del estilo) | — | ✔ |
| Exportar y borrar tus datos | ✔ siempre | ✔ siempre |
| **Precio (IVA incluido)** | **0 €** | **4,99 €/mes o 39,99 €/año** (−33 %) · 7 días de prueba |


## 15.2 Otras fuentes de ingresos

| Fuente | Cómo funciona | Fase |
|---|---|---|
| Afiliación | Cuando «qué me falta» recomienda una prenda, se puede enlazar a tiendas con programa de afiliados (comisión por venta). Siempre marcado como enlace de afiliado. | F2-F3 |
| Packs del probador | Pruebas sueltas sin suscribirse (p. ej. 10 pruebas por 2,99 €). | F2 |
| Outfitario para tiendas (B2B) | Widget «¿Combina con tu armario?» para tiendas online pequeñas, por una cuota mensual. Reduce las devoluciones y ayuda a vender mejor. | F3 |
| Estilistas profesionales | Herramienta para que los estilistas gestionen los armarios de sus clientes; o un servicio de asesoría con comisión. | F3 |
| Tendencias agregadas | Informes de tendencias **anónimos y agregados** (nunca datos individuales), solo con una base jurídica válida. | F3 |

> **Lo que Outfitario no hará nunca**
> Vender datos personales, mostrar publicidad intrusiva o alterar los outfits a cambio de dinero. Esa confianza es la principal ventaja frente a las apps de las grandes marcas.


## 15.3 Métricas clave (KPI)

| Métrica | Definición | Objetivo inicial |
|---|---|---|
| Activación | % de nuevos usuarios con ≥ 15 prendas en sus primeros 7 días | ≥ 40 % |
| Usuarios activos | Activos semanales (WAU) ÷ activos mensuales (MAU) | ≥ 40 % |
| Retención | % que vuelve a los 1, 7 y 30 días | 50 % / 30 % / 20 % |
| Valor entregado | Outfits aceptados por usuario y semana | ≥ 3 |
| Conversión | % de usuarios gratuitos que pasan a Premium | 3-5 % |
| Cancelación (churn) | % de suscriptores que cancelan cada mes | < 6 % |
| Economía por usuario | Valor de vida del cliente (LTV) ÷ coste de adquisición (CAC) | > 3 |
| Satisfacción | Net Promoter Score (NPS) | > 30 |


## 15.4 Hoja de ruta del producto

| Versión | Fecha prevista | Contenido |
|---|---|---|
| v1.0 · MVP | Diciembre de 2026 | Entrega del curso: armario, outfits, aprendizaje, qué me falta, modo tienda, privacidad, PWA. |
| v1.1 · Beta privada | Febrero de 2027 | Nueva marca, textos legales definitivos, 50-100 usuarios de prueba, mejoras de usabilidad. |
| v1.5 | Primavera de 2027 | Login con Google, clima, calendario, recorte del fondo, Premium con Stripe, probador virtual, app Android. |
| v2.0 | 2027-2028 | App iOS, compartir looks, afiliación, inglés, B2B piloto. |
| v3.0 | Según la tracción | Avatar 3D, recomendación con aprendizaje automático colaborativo, asistente conversacional. |


## 15.5 Estrategia de lanzamiento

1. **Lista de espera** con una página sencilla y el mensaje «Vístete mejor con lo que ya tienes».
2. **Beta privada** con estudiantes del centro y universitarios de la zona: comunidad pequeña, opiniones rápidas.
3. **Contenido en TikTok e Instagram:** retos como «30 días, 30 looks con mi armario», antes y después, «la prenda que más outfits me dio».
4. **Microcreadores** de moda sostenible y de armario cápsula: suelen ser más cercanos y más baratos, y su público encaja con el producto.
5. **Boca a boca:** compartir un look (con la marca de agua de la app) invita a otros a probarla (fase 3).
6. **Tiendas de apps** en la fase 2, con una ficha cuidada (capturas, vídeo y reseñas de la beta).


## 15.6 Financiación y apoyos

- **Autofinanciación** al principio: los costes fijos son de unos 16 € al mes.
- **Programas de emprendimiento** para jóvenes: aceleradoras de la Comunidad Valenciana (como Lanzadera, en Valencia), programas de las universidades y concursos de emprendimiento de FP.
- **Préstamos para jóvenes emprendedores** (por ejemplo, la línea Jóvenes Emprendedores de ENISA) y ayudas autonómicas o municipales al autoempleo. Hay que revisar las convocatorias vigentes.


# 16. Ideas de mejora

Ideas para hacer Outfitario más útil y diferenciarla, con su valor para el usuario, su complejidad y la fase en la que encajan.

| # | Idea | Valor | Complejidad | Fase |
|---|---|---|---|---|
| 1 | **Planificador de maletas:** días, destino (con su previsión) y planes → la lista mínima de prendas que combinan entre sí. | Muy alto | Media | F2 |
| 2 | **Calendario conectado** a Google Calendar: un evento «boda» propone el outfit adecuado ese día. | Alto | Media | F2 |
| 3 | **«No repetir»:** recuerda qué llevaste en cada evento y con quién, para no repetir look con las mismas personas. | Alto | Baja | F2 |
| 4 | **Asistente de estilo conversacional:** «¿qué me pongo para una boda en la playa en junio?», usando tu armario como contexto. | Muy alto | Media | F3 |
| 5 | **Colorimetría guiada:** un test con luz natural para que el usuario descubra (y declare) su estación de color. | Alto | Baja | F2 |
| 6 | **Prendas olvidadas → segunda vida:** propuestas para usarlas o enlaces para donarlas o venderlas en plataformas de segunda mano. | Alto | Baja | F2 |
| 7 | **Coste por uso y estadísticas de sostenibilidad:** cuánto te cuesta cada puesta y cuánto usas tu armario. | Medio | Baja | F1-F2 |
| 8 | **Escáner de la etiqueta de composición** (OCR): material e instrucciones de lavado automáticos. | Medio | Media | F2 |
| 9 | **Cuidado de las prendas:** lavandería, tintorería y arreglos con recordatorios. | Medio | Baja | F2 |
| 10 | **Retos y logros:** «30 días, 30 looks», rachas, insignia «armario cápsula». | Medio | Baja | F2 |
| 11 | **Pedir opinión a amigos:** compartir dos opciones en privado y que voten. | Alto | Media | F3 |
| 12 | **Widget del móvil** con el outfit del día (con Capacitor). | Medio | Media | F2 |
| 13 | **Lista de deseos** con aviso de bajada de precio (afiliación). | Medio | Media | F3 |
| 14 | **Armario compartido** (pareja, hermanos) o préstamo de prendas entre amigos. | Medio | Alta | F3 |
| 15 | **Modo profesional para estilistas** que gestionan los armarios de sus clientes (B2B). | Alto | Alta | F3 |
| 16 | **Widget para tiendas online:** «cómo combina esta prenda con tu armario» antes de comprar (B2B). | Muy alto | Alta | F3 |
| 17 | **Avatar 3D** con poses y probador con varias vistas. | Alto | Muy alta | F3 |
| 18 | **Modo daltónico y lectura en voz alta** de los outfits. | Alto (inclusión) | Baja | F1 |


# 17. Guía de instalación

Pasos para poner en marcha el proyecto en un PC con Windows, por ejemplo el del profesor.


## 17.1 Requisitos

| Software | Versión | Descarga |
|---|---|---|
| JDK (Java) | 25 LTS (también vale 21 LTS) | adoptium.net (Temurin) u oracle.com/java |
| Node.js | 24 LTS | nodejs.org |
| WampServer | 3.3.x con MySQL 9.1 activado | wampserver.com |
| Git | reciente | git-scm.com |
| Visual Studio Code | reciente | code.visualstudio.com (extensiones del apartado 13.6) |
| Navegador | Chrome, Edge o Firefox recientes | — |

No hace falta instalar Maven ni Angular CLI: el proyecto usa el wrapper `mvnw` y `npx`.


## 17.2 Pasos

1. **Clonar el repositorio:** `git clone <url-del-repositorio> outfitario` y abrir la carpeta en VS Code (aceptar las extensiones recomendadas).
2. **Base de datos:** seguir el apartado 5.10 (WampServer → phpMyAdmin con el servidor MySQL del puerto 3308 → ejecutar `database/00_crear_bd_y_usuario.sql` con una contraseña propia).
3. **Configurar el backend:** en `backend/`, copiar `.env.example` como `.env`, poner la contraseña en `DB_PASSWORD` y generar un secreto para `JWT_SECRET`:

*Generar JWT_SECRET*
```bash
node -e "console.log(require('crypto').randomBytes(48).toString('base64'))"
```

1. **Arrancar el backend:** `mvnw.cmd spring-boot:run` dentro de `backend/`. El primer arranque descarga las dependencias (unos minutos) y Flyway crea las tablas. Comprobación: <http://localhost:8080/actuator/health> debe responder `{"status":"UP"}`, y la documentación interactiva está en <http://localhost:8080/swagger-ui/index.html>.
2. **Arrancar el frontend:** dentro de `frontend/`, ejecutar `npm install` (solo la primera vez) y `npm start`. Abrir <http://localhost:4200>.
3. **Entrar** con la cuenta de demostración. Su usuario y contraseña están en `backend/src/main/resources/db/dev/V100__demo_data.sql`.
4. **Ejecutar las pruebas:** `mvnw.cmd test` en `backend/` y `npx ng test --watch=false` en `frontend/`.
5. **(Opcional) Activar la IA:** en `.env`, `AI_PROVIDER=claude` y la clave en `ANTHROPIC_API_KEY`, y reiniciar el backend.


## 17.3 Solución de problemas

| Mensaje o síntoma | Causa | Solución |
|---|---|---|
| `Access denied for user 'outfitario_app'` | La contraseña del `.env` no coincide, o se está conectando a MariaDB. | Revisar `DB_PASSWORD` y que `DB_PORT=3308`. |
| `Communications link failure` | MySQL no está arrancado o el puerto no es el correcto. | Icono de WampServer en verde y MySQL activo en el puerto 3308. |
| `Public Key Retrieval is not allowed` | Conexión sin TLS a MySQL 8+ fuera del perfil `dev`. | Arrancar con el perfil `dev` (es el predeterminado). |
| `Schema-validation: missing table` | Flyway no se ejecutó o la BD es otra. | Comprobar `DB_NAME=outfitario` y que existe la tabla `flyway_schema_history`. |
| `Found non-empty schema(s) without schema history table` | Las tablas se importaron a mano antes de arrancar. | Vaciar la BD `outfitario` y dejar que Flyway la cree. |
| `JWT_SECRET debe tener al menos 32 bytes` | Falta el secreto o es corto. | Generarlo con el comando del apartado 17.2. |
| `Port 8080 was already in use` | Otro programa usa el puerto. | Cerrarlo o arrancar con `--server.port=8081` (y cambiar `proxy.conf.json`). |
| Error del proxy `ECONNREFUSED` en `ng serve` | El backend no está arrancado. | Arrancar primero el backend. |
| `The Angular CLI requires a minimum Node.js version` | Node.js antiguo. | Instalar Node.js 24 LTS. |
| Avisos `sun.misc.Unsafe` al compilar | Lombok con Java 25. | Son inofensivos; se pueden ignorar. |


# 18. Manual de usuario (resumen)

| Quiero... | Cómo se hace |
|---|---|
| Crear mi cuenta | Pantalla inicial → «Crear cuenta» → datos y fecha de nacimiento → acepto términos y privacidad → abro el enlace del email. |
| Que Outfitario me conozca | Cuestionario inicial: tipo de moda, estilos y colores que me gustan y que no, ocasiones habituales, avatar. |
| Añadir una prenda | Armario → botón «+» → hago la foto (mejor sobre un fondo liso y con buena luz) → reviso los datos sugeridos → Guardar. |
| Saber qué ponerme | Inicio → «Tu outfit de hoy», o Outfits → Generar → elijo la ocasión y el día. |
| Enseñarle mis gustos | En cada outfit: ♥ me gusta, ✕ no me gusta (y por qué), Guardar o «Me lo pongo». |
| Saber qué me conviene comprar | Insights → «Qué me falta»: prendas ordenadas por los outfits nuevos que me darían. |
| Decidir en una tienda | Tienda → foto de la prenda (y su precio) → leo el veredicto → «Me lo he comprado» o Descartar. |
| Mandar ropa a lavar | En la prenda → «A la lavandería»; vuelve con «Limpia». |
| Probarme un outfit (Premium) | En el outfit → «Pruébamelo» → elijo mi foto → en unos segundos veo la imagen generada. |
| Controlar mis datos | Perfil → Privacidad: activar o retirar permisos, «Descargar mis datos» o «Eliminar mi cuenta». |
| Instalar la app en el móvil | En Chrome o Android: menú → «Instalar aplicación». En iPhone, desde Safari: Compartir → «Añadir a pantalla de inicio». |


# 19. Conclusiones y líneas futuras

> **Capítulo vivo**
> Este capítulo se completará al terminar la implementación, con el grado de cumplimiento de cada objetivo, las métricas reales y las lecciones aprendidas. Este es el estado al cerrar el diseño (hito H1).


## 19.1 Estado al cerrar el diseño

- El producto está **definido de principio a fin**: problema, mercado, requisitos, arquitectura, 45 tablas, más de 80 endpoints, algoritmo de recomendación, seguridad, marco legal, planificación y negocio.
- Las decisiones técnicas más arriesgadas ya están **verificadas en código real**: esquema y migraciones en MySQL 9.1, mapeo de Hibernate 7, seguridad JWT con refresh rotatorio, imágenes privadas sin EXIF, integración con la IA y frontend Angular 22, probados de extremo a extremo.
- Se detectó a tiempo un **riesgo legal**: el primer nombre provisional ya lo usaba otra empresa. Se sustituyó por **Outfitario**, cuyos dominios estaban libres.


## 19.2 Lecciones aprendidas (hasta ahora)

- Comprobar antes de escribir: en WampServer, MySQL no estaba en el puerto 3306; y Spring Boot 4 ha cambiado nombres de dependencias que muchos tutoriales todavía no recogen.
- Diseñar para cambiar: interfaces para los servicios externos, catálogos y planes en la base de datos e interruptores de funciones hacen que el producto pueda crecer sin reescribirse.
- La privacidad se diseña, no se añade al final: decidir no deducir datos de las fotos simplifica todo el cumplimiento legal.


## 19.3 Líneas futuras

Las de la hoja de ruta (apartado 15.4) y las ideas del capítulo 16: planificador de maletas, asistente conversacional, app nativa, comunidad, B2B y recomendación con aprendizaje automático.


# 20. Bibliografía y recursos


## 20.1 Documentación técnica

- Spring Boot: <https://docs.spring.io/spring-boot/>
- Spring Security: <https://docs.spring.io/spring-security/reference/>
- Spring Data JPA: <https://docs.spring.io/spring-data/jpa/reference/>
- Hibernate ORM: <https://hibernate.org/orm/documentation/>
- Flyway: <https://documentation.red-gate.com/flyway>
- MySQL 9.1 Reference Manual: <https://dev.mysql.com/doc/refman/9.1/en/>
- Angular: <https://angular.dev>
- Angular Material: <https://material.angular.dev>
- Transloco: <https://jsverse.gitbook.io/transloco>
- Capacitor: <https://capacitorjs.com/docs>
- springdoc-openapi: <https://springdoc.org>
- Mermaid (diagramas): <https://mermaid.js.org>
- API de Claude (Anthropic): <https://platform.claude.com/docs/en/about-claude/models/overview> y precios en <https://platform.claude.com/docs/en/about-claude/pricing>
- RFC 9457 · Problem Details for HTTP APIs: <https://www.rfc-editor.org/rfc/rfc9457>
- RFC 7519 · JSON Web Token: <https://www.rfc-editor.org/rfc/rfc7519>


## 20.2 Seguridad y accesibilidad

- OWASP Top 10:2025: <https://owasp.org/Top10/>
- OWASP ASVS: <https://owasp.org/www-project-application-security-verification-standard/>
- OWASP Cheat Sheet Series (JWT, autenticación, subida de ficheros): <https://cheatsheetseries.owasp.org>
- WCAG 2.2: <https://www.w3.org/TR/WCAG22/>


## 20.3 Normativa

- Reglamento General de Protección de Datos (UE) 2016/679: <https://eur-lex.europa.eu/eli/reg/2016/679/oj>
- Ley Orgánica 3/2018 (LOPDGDD): <https://www.boe.es/eli/es/lo/2018/12/05/3/con>
- Reglamento (UE) 2024/1689 de Inteligencia Artificial: <https://eur-lex.europa.eu/eli/reg/2024/1689/oj>
- Ley 34/2002 (LSSI-CE): <https://www.boe.es/eli/es/l/2002/07/11/34/con>
- Real Decreto Legislativo 1/2007 (consumidores): <https://www.boe.es/eli/es/rdlg/2007/11/16/1/con>
- Ley 11/2023 (accesibilidad de productos y servicios): <https://www.boe.es/eli/es/l/2023/05/08/11/con>
- Ley Orgánica 1/1982 (honor, intimidad y propia imagen): <https://www.boe.es/eli/es/lo/1982/05/05/1/con>
- Agencia Española de Protección de Datos (guías de cookies, EIPD, IA y herramientas): <https://www.aepd.es>
- Oficina Española de Patentes y Marcas: <https://www.oepm.es> · EUIPO: <https://euipo.europa.eu> · TMview: <https://www.tmdn.org/tmview>


## 20.4 Referencias científicas y de estilismo

- Sharma, G., Wu, W. y Dalal, E. N. (2005). *The CIEDE2000 color-difference formula: Implementation notes, supplementary test data, and mathematical observations*. Color Research & Application, 30(1), 21-30.
- Carbonell, J. y Goldstein, J. (1998). *The use of MMR, diversity-based reranking for reordering documents and producing summaries*. Actas de SIGIR '98.
- Itten, J. (1961). *Kunst der Farbe* (El arte del color): fundamentos clásicos de la armonía cromática.
- Brooke, J. (1996). *SUS: A quick and dirty usability scale*. En Usability Evaluation in Industry. Taylor & Francis.


# Anexos


## Anexo A. Índice de figuras

Las figuras numeradas están en la versión Word; las imágenes y sus fuentes Mermaid están en la carpeta [diagramas](diagramas/).


## Anexo B. Lista de comprobación de la entrega

| ✓ | Elemento | Dónde |
|---|---|---|
| ☐ | Memoria actualizada (capítulo 19 completado, capturas reales) | `docs/` |
| ☐ | Repositorio con el README, la integración continua en verde y la etiqueta `v1.0.0` | GitHub |
| ☐ | Script de creación de la BD y migraciones | `database/` y `backend/src/main/resources/db/` |
| ☐ | Demo desplegada o instrucciones para ejecutarla en local | Capítulos 12 y 17 |
| ☐ | Cuenta de demostración operativa | `V100__demo_data.sql` |
| ☐ | Informe de pruebas (unitarias, integración, usabilidad, accesibilidad, seguridad) | Capítulo 11 |
| ☐ | Textos legales en borrador accesibles en la app | `/legal/...` |
| ☐ | Presentación (10-15 diapositivas) y vídeo de demostración de 3 minutos | — |
| ☐ | Dominios registrados y solicitud de la marca Outfitario (capítulo 10) | — |


## Anexo C. Respuesta estructurada del analizador de prendas

El SDK convierte este record en el JSON Schema que el modelo debe cumplir. Las descripciones de cada campo funcionan como instrucciones adicionales para el modelo.

*integration/ai/GarmentAnalysis.java*
```java
package com.outfitario.integration.ai;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import java.util.List;

/** Resultado estructurado del análisis. Con Claude, el JSON Schema se genera a partir de este record. */
public record GarmentAnalysis(
        @JsonPropertyDescription("Código de categoría del catálogo, p. ej. JEANS, SHIRT, SNEAKERS")
        String categoryCode,
        @JsonPropertyDescription("Códigos de color del catálogo, del más al menos presente")
        List<String> colorCodes,
        @JsonPropertyDescription("Código de estampado: SOLID, STRIPES, CHECKS, FLORAL...")
        String patternCode,
        @JsonPropertyDescription("Código de material probable: COTTON, DENIM, WOOL...")
        String materialCode,
        @JsonPropertyDescription("Códigos de estilo: CASUAL, SMART_CASUAL, FORMAL...")
        List<String> styleCodes,
        @JsonPropertyDescription("Formalidad de 1 (deportivo) a 5 (etiqueta)")
        int formality,
        @JsonPropertyDescription("Abrigo de 1 (muy fresco) a 5 (muy abrigado)")
        int warmth,
        @JsonPropertyDescription("Temporadas: SPRING, SUMMER, AUTUMN, WINTER")
        List<String> seasons,
        @JsonPropertyDescription("Confianza global entre 0 y 1")
        double confidence,
        @JsonPropertyDescription("true si la foto no muestra una prenda de ropa")
        boolean notAGarment) {

    /** Valores neutros para el modo gratuito: el usuario completa el formulario. */
    public static GarmentAnalysis empty() {
        return new GarmentAnalysis(null, List.of(), "SOLID", null, List.of(), 3, 3, List.of(), 0.0, false);
    }
}
```


## Anexo D. Scripts de la base de datos

Copia literal de los scripts probados en MySQL 9.1.0. Los ficheros originales están en el repositorio.


### D.1 Creación de la base de datos y del usuario

*database/00_crear_bd_y_usuario.sql*
```sql
-- =====================================================================
--  OUTFITARIO · 00 · Creación de la base de datos y del usuario de la aplicación
-- ---------------------------------------------------------------------
--  Ejecutar UNA sola vez, en phpMyAdmin, conectado como root al servidor
--  MySQL de WampServer (puerto 3308; el 3306 es MariaDB).
--
--  IMPORTANTE: cambia la contraseña antes de ejecutarlo y guárdala en el
--  fichero .env del backend (NUNCA en GitHub).
-- =====================================================================

CREATE DATABASE IF NOT EXISTS outfitario
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;

-- Usuario propio para la aplicación (principio de mínimo privilegio:
-- la aplicación nunca debe conectarse como root).
CREATE USER IF NOT EXISTS 'outfitario_app'@'localhost'
  IDENTIFIED BY 'CAMBIA_ESTA_CONTRASENA_POR_UNA_LARGA_Y_ALEATORIA';

-- En desarrollo Flyway necesita permisos DDL para crear/modificar tablas.
-- En producción se recomienda separar: un usuario de migraciones (DDL)
-- y otro de ejecución con solo SELECT, INSERT, UPDATE, DELETE.
GRANT SELECT, INSERT, UPDATE, DELETE,
      CREATE, ALTER, DROP, INDEX, REFERENCES
  ON outfitario.* TO 'outfitario_app'@'localhost';

FLUSH PRIVILEGES;
```


### D.2 Esquema completo (V1)

*backend/src/main/resources/db/migration/V1__schema.sql*
```sql
-- =====================================================================
--  OUTFITARIO · V1 · Esquema completo de la base de datos
-- ---------------------------------------------------------------------
--  SGBD objetivo : MySQL 8.0 o superior (probado en MySQL 9.1, WampServer)
--  Motor         : InnoDB (transacciones + claves foráneas)
--  Juego de car. : utf8mb4 (admite tildes, ñ y emojis)
--  Uso           : migración Flyway (src/main/resources/db/migration) o
--                  importación manual en phpMyAdmin sobre la BD `outfitario`.
--
--  Convenciones:
--   · Tablas en inglés, snake_case y en plural. Comentarios en español.
--   · PK `id BIGINT AUTO_INCREMENT`. Las entidades expuestas en la API
--     tienen además `public_id` (UUID) para no revelar IDs secuenciales.
--   · Valores enumerados como VARCHAR + CHECK (ampliables con una
--     migración sin reconstruir la tabla).
--   · Fechas en UTC con DATETIME(6).
--   · Fase: [F1] = MVP (Navidad 2026) · [F2] = v1.5 · [F3] = v2.0+
-- =====================================================================

SET NAMES utf8mb4;

-- =====================================================================
--  MÓDULO 1 · USUARIOS, SEGURIDAD Y CUMPLIMIENTO
-- =====================================================================

-- [F1] Cuentas de usuario
CREATE TABLE users (
  id                    BIGINT       NOT NULL AUTO_INCREMENT,
  public_id             CHAR(36)     NOT NULL COMMENT 'UUID expuesto en la API',
  email                 VARCHAR(254) NOT NULL,
  password_hash         VARCHAR(255) NULL     COMMENT 'BCrypt/Argon2. NULL si solo usa login social',
  display_name          VARCHAR(60)  NOT NULL,
  birth_date            DATE         NOT NULL COMMENT 'Solo para comprobar mayoría de edad (+18)',
  fashion_preference    VARCHAR(20)  NOT NULL DEFAULT 'BOTH' COMMENT 'Tipo de moda que quiere ver, no el género',
  locale                VARCHAR(10)  NOT NULL DEFAULT 'es-ES',
  timezone              VARCHAR(50)  NOT NULL DEFAULT 'Europe/Madrid',
  country_code          CHAR(2)      NOT NULL DEFAULT 'ES',
  status                VARCHAR(30)  NOT NULL DEFAULT 'PENDING_VERIFICATION',
  email_verified_at     DATETIME(6)  NULL,
  last_login_at         DATETIME(6)  NULL,
  failed_login_attempts INT          NOT NULL DEFAULT 0,
  locked_until          DATETIME(6)  NULL     COMMENT 'Bloqueo temporal por intentos fallidos',
  created_at            DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at            DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  deleted_at            DATETIME(6)  NULL     COMMENT 'Solicitud de baja (periodo de gracia antes del borrado físico)',
  PRIMARY KEY (id),
  UNIQUE KEY uk_users_public_id (public_id),
  UNIQUE KEY uk_users_email (email),
  KEY idx_users_status (status),
  CONSTRAINT chk_users_fashion_preference CHECK (fashion_preference IN ('MENSWEAR','WOMENSWEAR','BOTH')),
  CONSTRAINT chk_users_status CHECK (status IN ('PENDING_VERIFICATION','ACTIVE','SUSPENDED','PENDING_DELETION')),
  CONSTRAINT chk_users_failed_attempts CHECK (failed_login_attempts >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Cuentas de usuario';

-- [F1] Roles de autorización
CREATE TABLE roles (
  id          BIGINT      NOT NULL AUTO_INCREMENT,
  name        VARCHAR(30) NOT NULL COMMENT 'ROLE_USER, ROLE_ADMIN',
  description VARCHAR(150) NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_roles_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Roles de Spring Security';

-- [F1] Relación N:M usuarios-roles
CREATE TABLE user_roles (
  user_id BIGINT NOT NULL,
  role_id BIGINT NOT NULL,
  PRIMARY KEY (user_id, role_id),
  KEY idx_user_roles_role (role_id),
  CONSTRAINT fk_user_roles_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_user_roles_role FOREIGN KEY (role_id) REFERENCES roles (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Roles asignados a cada usuario';

-- [F2] Identidades externas (login con Google / Apple)
CREATE TABLE user_identities (
  id               BIGINT       NOT NULL AUTO_INCREMENT,
  user_id          BIGINT       NOT NULL,
  provider         VARCHAR(20)  NOT NULL,
  provider_subject VARCHAR(255) NOT NULL COMMENT 'Identificador del usuario en el proveedor (claim sub)',
  created_at       DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_identities_provider_subject (provider, provider_subject),
  KEY idx_user_identities_user (user_id),
  CONSTRAINT fk_user_identities_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT chk_user_identities_provider CHECK (provider IN ('GOOGLE','APPLE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Cuentas vinculadas de proveedores OAuth2/OIDC';

-- [F1] Refresh tokens (rotación + detección de reutilización)
CREATE TABLE refresh_tokens (
  id             BIGINT       NOT NULL AUTO_INCREMENT,
  user_id        BIGINT       NOT NULL,
  token_hash     CHAR(64)     NOT NULL COMMENT 'SHA-256 del token; el token en claro nunca se guarda',
  family_id      CHAR(36)     NOT NULL COMMENT 'Cadena de rotación: si se reutiliza uno revocado se revoca toda la familia',
  expires_at     DATETIME(6)  NOT NULL,
  revoked_at     DATETIME(6)  NULL,
  replaced_by_id BIGINT       NULL,
  user_agent     VARCHAR(255) NULL,
  created_at     DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  UNIQUE KEY uk_refresh_tokens_hash (token_hash),
  KEY idx_refresh_tokens_user (user_id),
  KEY idx_refresh_tokens_family (family_id),
  KEY idx_refresh_tokens_expires (expires_at),
  CONSTRAINT fk_refresh_tokens_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_refresh_tokens_replaced_by FOREIGN KEY (replaced_by_id) REFERENCES refresh_tokens (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Sesiones de larga duración';

-- [F1] Tokens de un solo uso (verificar email, restablecer contraseña...)
CREATE TABLE verification_tokens (
  id         BIGINT      NOT NULL AUTO_INCREMENT,
  user_id    BIGINT      NOT NULL,
  token_hash CHAR(64)    NOT NULL,
  purpose    VARCHAR(30) NOT NULL,
  expires_at DATETIME(6) NOT NULL,
  used_at    DATETIME(6) NULL,
  created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  UNIQUE KEY uk_verification_tokens_hash (token_hash),
  KEY idx_verification_tokens_user_purpose (user_id, purpose),
  CONSTRAINT fk_verification_tokens_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT chk_verification_tokens_purpose CHECK (purpose IN ('EMAIL_VERIFICATION','PASSWORD_RESET','EMAIL_CHANGE','ACCOUNT_DELETION'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Tokens temporales enviados por email';

-- [F1] Versiones de los textos legales
CREATE TABLE legal_documents (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  doc_type     VARCHAR(30)  NOT NULL,
  version      VARCHAR(20)  NOT NULL,
  locale       VARCHAR(10)  NOT NULL DEFAULT 'es-ES',
  url          VARCHAR(500) NOT NULL,
  content_hash CHAR(64)     NULL COMMENT 'SHA-256 del texto publicado (prueba de qué se aceptó)',
  published_at DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  is_current   BOOLEAN      NOT NULL DEFAULT FALSE,
  PRIMARY KEY (id),
  UNIQUE KEY uk_legal_documents_type_version_locale (doc_type, version, locale),
  CONSTRAINT chk_legal_documents_type CHECK (doc_type IN ('TERMS','PRIVACY','COOKIES','AI_NOTICE','ACCEPTABLE_USE','SUBSCRIPTION_TERMS'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Aviso legal, privacidad, cookies, términos...';

-- [F1] Registro de consentimientos (solo inserciones: sirve de prueba ante la AEPD)
CREATE TABLE user_consents (
  id                BIGINT       NOT NULL AUTO_INCREMENT,
  user_id           BIGINT       NOT NULL,
  consent_type      VARCHAR(40)  NOT NULL,
  granted           BOOLEAN      NOT NULL COMMENT 'TRUE = otorga · FALSE = retira',
  legal_document_id BIGINT       NULL,
  source            VARCHAR(20)  NOT NULL DEFAULT 'WEB',
  user_agent        VARCHAR(255) NULL,
  created_at        DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  KEY idx_user_consents_user_type (user_id, consent_type, created_at),
  KEY idx_user_consents_document (legal_document_id),
  CONSTRAINT fk_user_consents_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_user_consents_document FOREIGN KEY (legal_document_id) REFERENCES legal_documents (id) ON DELETE RESTRICT,
  CONSTRAINT chk_user_consents_type CHECK (consent_type IN ('TERMS','PRIVACY','BODY_PHOTO_PROCESSING','AI_GARMENT_ANALYSIS','VIRTUAL_TRY_ON','PERSONALIZATION','MARKETING_EMAIL','ANALYTICS')),
  CONSTRAINT chk_user_consents_source CHECK (source IN ('WEB','PWA','ANDROID','IOS'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Historial de consentimientos RGPD';

-- [F1] Preferencias de la aplicación (1:1 con users)
CREATE TABLE user_settings (
  user_id              BIGINT       NOT NULL,
  theme                VARCHAR(10)  NOT NULL DEFAULT 'SYSTEM',
  notifications_email  BOOLEAN      NOT NULL DEFAULT TRUE,
  notifications_push   BOOLEAN      NOT NULL DEFAULT FALSE,
  weather_enabled      BOOLEAN      NOT NULL DEFAULT FALSE,
  weather_city         VARCHAR(100) NULL,
  weather_lat          DECIMAL(5,2) NULL COMMENT 'Redondeada a 2 decimales (~1 km) por privacidad',
  weather_lon          DECIMAL(6,2) NULL,
  colorblind_mode      BOOLEAN      NOT NULL DEFAULT FALSE COMMENT 'Muestra el nombre de cada color',
  updated_at           DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (user_id),
  CONSTRAINT fk_user_settings_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT chk_user_settings_theme CHECK (theme IN ('SYSTEM','LIGHT','DARK'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Ajustes de la app por usuario';

-- [F1] Auditoría de acciones sensibles (sin datos personales en claro)
CREATE TABLE audit_logs (
  id          BIGINT      NOT NULL AUTO_INCREMENT,
  user_id     BIGINT      NULL,
  actor_type  VARCHAR(10) NOT NULL DEFAULT 'USER',
  action      VARCHAR(60) NOT NULL COMMENT 'LOGIN_OK, LOGIN_FAILED, PASSWORD_CHANGED, DATA_EXPORTED...',
  entity_type VARCHAR(40) NULL,
  entity_id   BIGINT      NULL,
  metadata    JSON        NULL,
  ip_hash     CHAR(64)    NULL COMMENT 'Hash con sal de la IP (seudonimizada)',
  created_at  DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  KEY idx_audit_logs_user_date (user_id, created_at),
  KEY idx_audit_logs_action_date (action, created_at),
  CONSTRAINT fk_audit_logs_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE SET NULL,
  CONSTRAINT chk_audit_logs_actor CHECK (actor_type IN ('USER','ADMIN','SYSTEM'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Registro de seguridad';

-- [F1] Solicitudes de derechos RGPD (acceso, portabilidad, supresión...)
CREATE TABLE gdpr_requests (
  id              BIGINT       NOT NULL AUTO_INCREMENT,
  user_id         BIGINT       NULL     COMMENT 'NULL tras completar una supresión',
  email_hash      CHAR(64)     NOT NULL COMMENT 'Para poder acreditar que se atendió la solicitud',
  request_type    VARCHAR(20)  NOT NULL,
  status          VARCHAR(20)  NOT NULL DEFAULT 'RECEIVED',
  export_file_key VARCHAR(255) NULL,
  requested_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  due_at          DATETIME(6)  NOT NULL COMMENT 'Plazo legal: 1 mes',
  completed_at    DATETIME(6)  NULL,
  notes           VARCHAR(500) NULL,
  PRIMARY KEY (id),
  KEY idx_gdpr_requests_user (user_id),
  KEY idx_gdpr_requests_status_due (status, due_at),
  CONSTRAINT fk_gdpr_requests_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE SET NULL,
  CONSTRAINT chk_gdpr_requests_type CHECK (request_type IN ('ACCESS','PORTABILITY','RECTIFICATION','ERASURE','RESTRICTION','OBJECTION')),
  CONSTRAINT chk_gdpr_requests_status CHECK (status IN ('RECEIVED','IN_PROGRESS','COMPLETED','REJECTED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Ejercicio de derechos de protección de datos';

-- [F2] Notificaciones dentro de la app
CREATE TABLE notifications (
  id         BIGINT       NOT NULL AUTO_INCREMENT,
  user_id    BIGINT       NOT NULL,
  type       VARCHAR(40)  NOT NULL COMMENT 'OUTFIT_OF_THE_DAY, TRYON_READY, GAP_DETECTED...',
  title_key  VARCHAR(100) NOT NULL COMMENT 'Clave i18n del título',
  payload    JSON         NULL,
  read_at    DATETIME(6)  NULL,
  created_at DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  KEY idx_notifications_user_read (user_id, read_at),
  CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Avisos para el usuario';

-- =====================================================================
--  MÓDULO 2 · PERFIL DE ESTILO Y AVATAR
-- =====================================================================

-- [F1] Perfil de estilo (1:1 con users). Todo autodeclarado y opcional.
CREATE TABLE user_profiles (
  user_id                 BIGINT       NOT NULL,
  height_cm               SMALLINT     NULL,
  body_shape              VARCHAR(30)  NULL COMMENT 'Autodeclarado; nunca se infiere de las fotos',
  skin_undertone          VARCHAR(10)  NULL COMMENT 'Subtono para colorimetría (cálido/frío/neutro), autodeclarado',
  color_season            VARCHAR(10)  NULL COMMENT 'Estación de color: SPRING, SUMMER, AUTUMN, WINTER',
  preferred_fit           VARCHAR(20)  NULL,
  top_size                VARCHAR(10)  NULL,
  bottom_size             VARCHAR(10)  NULL,
  shoe_size_eu            DECIMAL(3,1) NULL,
  budget_level            VARCHAR(10)  NULL,
  onboarding_completed_at DATETIME(6)  NULL,
  updated_at              DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (user_id),
  CONSTRAINT fk_user_profiles_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT chk_user_profiles_height CHECK (height_cm IS NULL OR height_cm BETWEEN 100 AND 250),
  CONSTRAINT chk_user_profiles_body_shape CHECK (body_shape IS NULL OR body_shape IN ('RECTANGLE','TRIANGLE','INVERTED_TRIANGLE','HOURGLASS','OVAL','PREFER_NOT_TO_SAY')),
  CONSTRAINT chk_user_profiles_undertone CHECK (skin_undertone IS NULL OR skin_undertone IN ('WARM','COOL','NEUTRAL')),
  CONSTRAINT chk_user_profiles_season CHECK (color_season IS NULL OR color_season IN ('SPRING','SUMMER','AUTUMN','WINTER')),
  CONSTRAINT chk_user_profiles_fit CHECK (preferred_fit IS NULL OR preferred_fit IN ('SLIM','REGULAR','RELAXED','OVERSIZED')),
  CONSTRAINT chk_user_profiles_budget CHECK (budget_level IS NULL OR budget_level IN ('LOW','MEDIUM','HIGH'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Perfil de estilo del usuario';

-- [F1] Fotos del usuario (cuerpo entero) para avatar y probador virtual
CREATE TABLE user_photos (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  public_id   CHAR(36)     NOT NULL,
  user_id     BIGINT       NOT NULL,
  photo_type  VARCHAR(20)  NOT NULL,
  storage_key VARCHAR(255) NOT NULL COMMENT 'Ruta en el almacenamiento privado (nunca pública)',
  mime_type   VARCHAR(30)  NOT NULL,
  width_px    INT          NOT NULL,
  height_px   INT          NOT NULL,
  size_bytes  INT          NOT NULL,
  sha256      CHAR(64)     NOT NULL,
  created_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_photos_public_id (public_id),
  KEY idx_user_photos_user (user_id),
  CONSTRAINT fk_user_photos_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT chk_user_photos_type CHECK (photo_type IN ('FULL_BODY_FRONT','FULL_BODY_SIDE','HALF_BODY')),
  CONSTRAINT chk_user_photos_mime CHECK (mime_type IN ('image/jpeg','image/png','image/webp'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Fotos personales (dato delicado: almacenamiento privado)';

-- [F1] Avatar del usuario
CREATE TABLE avatars (
  id             BIGINT      NOT NULL AUTO_INCREMENT,
  user_id        BIGINT      NOT NULL,
  avatar_type    VARCHAR(20) NOT NULL DEFAULT 'ILLUSTRATED_2D',
  base_photo_id  BIGINT      NULL COMMENT 'Foto base si el avatar es fotográfico',
  body_template  VARCHAR(30) NOT NULL DEFAULT 'NEUTRAL_REGULAR',
  skin_tone_hex  CHAR(7)     NULL COMMENT 'Tono de la ilustración elegido por el usuario',
  hair_style     VARCHAR(30) NULL,
  hair_color_hex CHAR(7)     NULL,
  config         JSON        NULL COMMENT 'Parámetros extra de dibujo (ampliable sin migraciones)',
  is_active      BOOLEAN     NOT NULL DEFAULT TRUE,
  created_at     DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at     DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  KEY idx_avatars_user_active (user_id, is_active),
  KEY idx_avatars_photo (base_photo_id),
  CONSTRAINT fk_avatars_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_avatars_photo FOREIGN KEY (base_photo_id) REFERENCES user_photos (id) ON DELETE SET NULL,
  CONSTRAINT chk_avatars_type CHECK (avatar_type IN ('ILLUSTRATED_2D','PHOTO_BASED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Avatar 2D o fotográfico';

-- =====================================================================
--  MÓDULO 3 · CATÁLOGOS (datos maestros; las etiquetas se traducen con i18n)
-- =====================================================================

-- [F1] Categorías jerárquicas de prendas
CREATE TABLE categories (
  id                BIGINT      NOT NULL AUTO_INCREMENT,
  parent_id         BIGINT      NULL,
  code              VARCHAR(40) NOT NULL COMMENT 'Clave estable; el nombre visible sale de i18n (catalog.category.CODE)',
  slot              VARCHAR(20) NOT NULL COMMENT 'Hueco que ocupa en un outfit',
  layer_level       TINYINT     NOT NULL DEFAULT 0 COMMENT 'Orden de dibujo en el avatar',
  target            VARCHAR(12) NOT NULL DEFAULT 'UNISEX',
  default_formality TINYINT     NOT NULL DEFAULT 3,
  default_warmth    TINYINT     NOT NULL DEFAULT 3,
  sort_order        SMALLINT    NOT NULL DEFAULT 0,
  is_active         BOOLEAN     NOT NULL DEFAULT TRUE,
  PRIMARY KEY (id),
  UNIQUE KEY uk_categories_code (code),
  KEY idx_categories_parent (parent_id),
  KEY idx_categories_slot (slot),
  CONSTRAINT fk_categories_parent FOREIGN KEY (parent_id) REFERENCES categories (id) ON DELETE RESTRICT,
  CONSTRAINT chk_categories_slot CHECK (slot IN ('TOP','MIDLAYER','BOTTOM','ONE_PIECE','OUTERWEAR','FOOTWEAR','BAG','HEADWEAR','ACCESSORY')),
  CONSTRAINT chk_categories_target CHECK (target IN ('MENSWEAR','WOMENSWEAR','UNISEX')),
  CONSTRAINT chk_categories_formality CHECK (default_formality BETWEEN 1 AND 5),
  CONSTRAINT chk_categories_warmth CHECK (default_warmth BETWEEN 1 AND 5)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Tipos de prenda (camiseta, vaquero, zapatilla...)';

-- [F1] Paleta de colores de referencia
CREATE TABLE colors (
  id         BIGINT      NOT NULL AUTO_INCREMENT,
  code       VARCHAR(30) NOT NULL,
  hex        CHAR(7)     NOT NULL,
  family     VARCHAR(10) NOT NULL COMMENT 'NEUTRAL, WARM, COOL, EARTH, METALLIC',
  is_neutral BOOLEAN     NOT NULL DEFAULT FALSE COMMENT 'Combina con casi todo',
  sort_order SMALLINT    NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_colors_code (code),
  CONSTRAINT chk_colors_hex CHECK (hex REGEXP '^#[0-9A-Fa-f]{6}$'),
  CONSTRAINT chk_colors_family CHECK (family IN ('NEUTRAL','WARM','COOL','EARTH','METALLIC'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Colores con nombre (el tono exacto detectado se guarda en garment_colors)';

-- [F1] Estampados
CREATE TABLE patterns (
  id       BIGINT      NOT NULL AUTO_INCREMENT,
  code     VARCHAR(30) NOT NULL,
  boldness TINYINT     NOT NULL DEFAULT 0 COMMENT '0 liso · 1 sutil · 2 medio · 3 llamativo',
  PRIMARY KEY (id),
  UNIQUE KEY uk_patterns_code (code),
  CONSTRAINT chk_patterns_boldness CHECK (boldness BETWEEN 0 AND 3)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Liso, rayas, cuadros, flores...';

-- [F1] Materiales / tejidos
CREATE TABLE materials (
  id     BIGINT      NOT NULL AUTO_INCREMENT,
  code   VARCHAR(30) NOT NULL,
  warmth TINYINT     NOT NULL DEFAULT 3 COMMENT '1 muy fresco · 5 muy abrigado',
  PRIMARY KEY (id),
  UNIQUE KEY uk_materials_code (code),
  CONSTRAINT chk_materials_warmth CHECK (warmth BETWEEN 1 AND 5)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Algodón, lino, lana, cuero...';

-- [F1] Estilos
CREATE TABLE styles (
  id         BIGINT      NOT NULL AUTO_INCREMENT,
  code       VARCHAR(30) NOT NULL,
  sort_order SMALLINT    NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_styles_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Casual, formal, streetwear, minimalista...';

-- [F1] Ocasiones de uso con su rango de formalidad
CREATE TABLE occasions (
  id            BIGINT      NOT NULL AUTO_INCREMENT,
  code          VARCHAR(30) NOT NULL,
  min_formality TINYINT     NOT NULL,
  max_formality TINYINT     NOT NULL,
  icon          VARCHAR(40) NULL COMMENT 'Nombre del icono (Material Symbols)',
  sort_order    SMALLINT    NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_occasions_code (code),
  CONSTRAINT chk_occasions_formality CHECK (min_formality BETWEEN 1 AND 5 AND max_formality BETWEEN 1 AND 5 AND min_formality <= max_formality)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Trabajo, cita, boda, deporte...';

-- [F1] Marcas (texto libre normalizado)
CREATE TABLE brands (
  id         BIGINT      NOT NULL AUTO_INCREMENT,
  name       VARCHAR(80) NOT NULL,
  created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  UNIQUE KEY uk_brands_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Marcas introducidas por los usuarios';

-- [F1] Prendas básicas de referencia para detectar huecos en el armario
CREATE TABLE essential_items (
  id          BIGINT      NOT NULL AUTO_INCREMENT,
  code        VARCHAR(40) NOT NULL,
  category_id BIGINT      NOT NULL,
  color_id    BIGINT      NULL,
  pattern_id  BIGINT      NULL,
  style_id    BIGINT      NULL,
  target      VARCHAR(12) NOT NULL DEFAULT 'UNISEX',
  formality   TINYINT     NOT NULL DEFAULT 3,
  warmth      TINYINT     NOT NULL DEFAULT 3,
  priority    TINYINT     NOT NULL DEFAULT 3 COMMENT '1 imprescindible · 5 opcional',
  is_active   BOOLEAN     NOT NULL DEFAULT TRUE,
  PRIMARY KEY (id),
  UNIQUE KEY uk_essential_items_code (code),
  KEY idx_essential_items_category (category_id),
  KEY idx_essential_items_color (color_id),
  KEY idx_essential_items_pattern (pattern_id),
  KEY idx_essential_items_style (style_id),
  CONSTRAINT fk_essential_items_category FOREIGN KEY (category_id) REFERENCES categories (id) ON DELETE RESTRICT,
  CONSTRAINT fk_essential_items_color FOREIGN KEY (color_id) REFERENCES colors (id) ON DELETE RESTRICT,
  CONSTRAINT fk_essential_items_pattern FOREIGN KEY (pattern_id) REFERENCES patterns (id) ON DELETE RESTRICT,
  CONSTRAINT fk_essential_items_style FOREIGN KEY (style_id) REFERENCES styles (id) ON DELETE RESTRICT,
  CONSTRAINT chk_essential_items_target CHECK (target IN ('MENSWEAR','WOMENSWEAR','UNISEX')),
  CONSTRAINT chk_essential_items_formality CHECK (formality BETWEEN 1 AND 5),
  CONSTRAINT chk_essential_items_warmth CHECK (warmth BETWEEN 1 AND 5),
  CONSTRAINT chk_essential_items_priority CHECK (priority BETWEEN 1 AND 5)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Fondo de armario de referencia';

-- =====================================================================
--  MÓDULO 4 · ARMARIO
-- =====================================================================

-- [F1] Prendas del usuario
CREATE TABLE garments (
  id                BIGINT        NOT NULL AUTO_INCREMENT,
  public_id         CHAR(36)      NOT NULL,
  user_id           BIGINT        NOT NULL,
  category_id       BIGINT        NOT NULL,
  brand_id          BIGINT        NULL,
  pattern_id        BIGINT        NULL,
  material_id       BIGINT        NULL,
  name              VARCHAR(80)   NULL,
  notes             VARCHAR(500)  NULL,
  fit               VARCHAR(20)   NULL,
  formality         TINYINT       NOT NULL DEFAULT 3 COMMENT '1 deportivo · 3 smart casual · 5 etiqueta',
  warmth            TINYINT       NOT NULL DEFAULT 3 COMMENT '1 muy fresco · 5 muy abrigado',
  size_label        VARCHAR(20)   NULL,
  purchase_price    DECIMAL(10,2) NULL,
  currency          CHAR(3)       NOT NULL DEFAULT 'EUR',
  purchased_on      DATE          NULL,
  status            VARCHAR(20)   NOT NULL DEFAULT 'DRAFT',
  archive_reason    VARCHAR(20)   NULL,
  is_favorite       BOOLEAN       NOT NULL DEFAULT FALSE,
  times_worn        INT           NOT NULL DEFAULT 0,
  last_worn_on      DATE          NULL,
  source            VARCHAR(20)   NOT NULL DEFAULT 'PHOTO',
  ai_confidence     DECIMAL(4,3)  NULL COMMENT 'Confianza global del análisis IA (0-1)',
  ai_analyzed_at    DATETIME(6)   NULL,
  user_confirmed_at DATETIME(6)   NULL COMMENT 'El usuario revisó los datos sugeridos',
  created_at        DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at        DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  UNIQUE KEY uk_garments_public_id (public_id),
  KEY idx_garments_user_status (user_id, status),
  KEY idx_garments_user_category (user_id, category_id),
  KEY idx_garments_category (category_id),
  KEY idx_garments_brand (brand_id),
  KEY idx_garments_pattern (pattern_id),
  KEY idx_garments_material (material_id),
  CONSTRAINT fk_garments_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_garments_category FOREIGN KEY (category_id) REFERENCES categories (id) ON DELETE RESTRICT,
  CONSTRAINT fk_garments_brand FOREIGN KEY (brand_id) REFERENCES brands (id) ON DELETE SET NULL,
  CONSTRAINT fk_garments_pattern FOREIGN KEY (pattern_id) REFERENCES patterns (id) ON DELETE SET NULL,
  CONSTRAINT fk_garments_material FOREIGN KEY (material_id) REFERENCES materials (id) ON DELETE SET NULL,
  CONSTRAINT chk_garments_fit CHECK (fit IS NULL OR fit IN ('SLIM','REGULAR','RELAXED','OVERSIZED')),
  CONSTRAINT chk_garments_formality CHECK (formality BETWEEN 1 AND 5),
  CONSTRAINT chk_garments_warmth CHECK (warmth BETWEEN 1 AND 5),
  CONSTRAINT chk_garments_price CHECK (purchase_price IS NULL OR purchase_price >= 0),
  CONSTRAINT chk_garments_status CHECK (status IN ('DRAFT','ACTIVE','IN_LAUNDRY','ARCHIVED','CANDIDATE')),
  CONSTRAINT chk_garments_archive_reason CHECK (archive_reason IS NULL OR archive_reason IN ('SOLD','DONATED','DISCARDED','LOST')),
  CONSTRAINT chk_garments_times_worn CHECK (times_worn >= 0),
  CONSTRAINT chk_garments_source CHECK (source IN ('PHOTO','MANUAL','SHOP_SCAN')),
  CONSTRAINT chk_garments_ai_confidence CHECK (ai_confidence IS NULL OR ai_confidence BETWEEN 0 AND 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Armario digital';

-- [F1] Imágenes de cada prenda (original, recortada sin fondo, miniatura)
CREATE TABLE garment_images (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  garment_id  BIGINT       NOT NULL,
  image_type  VARCHAR(20)  NOT NULL,
  storage_key VARCHAR(255) NOT NULL,
  mime_type   VARCHAR(30)  NOT NULL,
  width_px    INT          NOT NULL,
  height_px   INT          NOT NULL,
  size_bytes  INT          NOT NULL,
  created_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  UNIQUE KEY uk_garment_images_garment_type (garment_id, image_type),
  CONSTRAINT fk_garment_images_garment FOREIGN KEY (garment_id) REFERENCES garments (id) ON DELETE CASCADE,
  CONSTRAINT chk_garment_images_type CHECK (image_type IN ('ORIGINAL','CUTOUT','THUMBNAIL')),
  CONSTRAINT chk_garment_images_mime CHECK (mime_type IN ('image/jpeg','image/png','image/webp'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Ficheros de imagen de las prendas';

-- [F1] Colores de cada prenda (N:M con porcentaje)
CREATE TABLE garment_colors (
  garment_id   BIGINT  NOT NULL,
  color_id     BIGINT  NOT NULL,
  percentage   TINYINT NOT NULL DEFAULT 100 COMMENT '% de superficie de la prenda',
  detected_hex CHAR(7) NULL COMMENT 'Tono exacto medido en la foto',
  is_primary   BOOLEAN NOT NULL DEFAULT FALSE,
  PRIMARY KEY (garment_id, color_id),
  KEY idx_garment_colors_color (color_id),
  CONSTRAINT fk_garment_colors_garment FOREIGN KEY (garment_id) REFERENCES garments (id) ON DELETE CASCADE,
  CONSTRAINT fk_garment_colors_color FOREIGN KEY (color_id) REFERENCES colors (id) ON DELETE RESTRICT,
  CONSTRAINT chk_garment_colors_percentage CHECK (percentage BETWEEN 1 AND 100)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Composición de color de la prenda';

-- [F1] Estilos de cada prenda (N:M)
CREATE TABLE garment_styles (
  garment_id BIGINT NOT NULL,
  style_id   BIGINT NOT NULL,
  PRIMARY KEY (garment_id, style_id),
  KEY idx_garment_styles_style (style_id),
  CONSTRAINT fk_garment_styles_garment FOREIGN KEY (garment_id) REFERENCES garments (id) ON DELETE CASCADE,
  CONSTRAINT fk_garment_styles_style FOREIGN KEY (style_id) REFERENCES styles (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Estilos a los que pertenece la prenda';

-- [F1] Temporadas de cada prenda
CREATE TABLE garment_seasons (
  garment_id BIGINT      NOT NULL,
  season     VARCHAR(10) NOT NULL,
  PRIMARY KEY (garment_id, season),
  CONSTRAINT fk_garment_seasons_garment FOREIGN KEY (garment_id) REFERENCES garments (id) ON DELETE CASCADE,
  CONSTRAINT chk_garment_seasons_season CHECK (season IN ('SPRING','SUMMER','AUTUMN','WINTER'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Primavera, verano, otoño, invierno';

-- [F2] Etiquetas libres del usuario
CREATE TABLE tags (
  id      BIGINT      NOT NULL AUTO_INCREMENT,
  user_id BIGINT      NOT NULL,
  name    VARCHAR(40) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_tags_user_name (user_id, name),
  CONSTRAINT fk_tags_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Etiquetas personales (#viaje, #regalo...)';

-- [F2] Relación N:M prendas-etiquetas
CREATE TABLE garment_tags (
  garment_id BIGINT NOT NULL,
  tag_id     BIGINT NOT NULL,
  PRIMARY KEY (garment_id, tag_id),
  KEY idx_garment_tags_tag (tag_id),
  CONSTRAINT fk_garment_tags_garment FOREIGN KEY (garment_id) REFERENCES garments (id) ON DELETE CASCADE,
  CONSTRAINT fk_garment_tags_tag FOREIGN KEY (tag_id) REFERENCES tags (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Etiquetas asignadas a prendas';

-- =====================================================================
--  MÓDULO 5 · MODO TIENDA
-- =====================================================================

-- [F1] Escaneos de prendas en tienda (se borran solos a los 30 días)
CREATE TABLE shop_scans (
  id                     BIGINT        NOT NULL AUTO_INCREMENT,
  public_id              CHAR(36)      NOT NULL,
  user_id                BIGINT        NOT NULL,
  candidate_garment_id   BIGINT        NULL COMMENT 'Prenda en estado CANDIDATE creada a partir de la foto',
  store_name             VARCHAR(100)  NULL,
  price                  DECIMAL(10,2) NULL,
  currency               CHAR(3)       NOT NULL DEFAULT 'EUR',
  compatibility_score    DECIMAL(5,2)  NULL COMMENT '0-100',
  new_outfits_count      INT           NOT NULL DEFAULT 0 COMMENT 'Outfits nuevos que permitiría crear',
  similar_garments_count INT           NOT NULL DEFAULT 0 COMMENT 'Prendas parecidas que ya tiene',
  verdict                VARCHAR(20)   NULL,
  analysis               JSON          NULL COMMENT 'Detalle del cálculo y explicaciones',
  decision               VARCHAR(20)   NOT NULL DEFAULT 'UNDECIDED',
  created_at             DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  expires_at             DATETIME(6)   NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_shop_scans_public_id (public_id),
  KEY idx_shop_scans_user_date (user_id, created_at),
  KEY idx_shop_scans_candidate (candidate_garment_id),
  KEY idx_shop_scans_expires (expires_at),
  CONSTRAINT fk_shop_scans_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_shop_scans_candidate FOREIGN KEY (candidate_garment_id) REFERENCES garments (id) ON DELETE SET NULL,
  CONSTRAINT chk_shop_scans_price CHECK (price IS NULL OR price >= 0),
  CONSTRAINT chk_shop_scans_verdict CHECK (verdict IS NULL OR verdict IN ('RECOMMENDED','CONSIDER','NOT_RECOMMENDED')),
  CONSTRAINT chk_shop_scans_decision CHECK (decision IN ('UNDECIDED','BOUGHT','DISCARDED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Análisis de prendas vistas en tienda';

-- =====================================================================
--  MÓDULO 6 · OUTFITS, PROBADOR Y APRENDIZAJE
-- =====================================================================

-- [F1] Outfits (sugeridos por el motor o creados a mano)
CREATE TABLE outfits (
  id                BIGINT       NOT NULL AUTO_INCREMENT,
  public_id         CHAR(36)     NOT NULL,
  user_id           BIGINT       NOT NULL,
  name              VARCHAR(80)  NULL,
  source            VARCHAR(20)  NOT NULL DEFAULT 'GENERATED',
  status            VARCHAR(20)  NOT NULL DEFAULT 'SUGGESTED',
  occasion_id       BIGINT       NULL,
  season            VARCHAR(10)  NULL,
  target_temp_c     DECIMAL(4,1) NULL,
  score             DECIMAL(5,2) NULL COMMENT 'Puntuación 0-100 del motor',
  score_breakdown   JSON         NULL COMMENT 'Puntuación por criterio (color, estilo, clima...)',
  explanation       JSON         NULL COMMENT 'Claves i18n con los motivos de la recomendación',
  algorithm_version VARCHAR(20)  NULL,
  combination_hash  CHAR(64)     NOT NULL COMMENT 'SHA-256 de los IDs de prenda ordenados (detecta repetidos)',
  shop_scan_id      BIGINT       NULL,
  is_favorite       BOOLEAN      NOT NULL DEFAULT FALSE,
  created_at        DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at        DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  UNIQUE KEY uk_outfits_public_id (public_id),
  KEY idx_outfits_user_status_date (user_id, status, created_at),
  KEY idx_outfits_user_combination (user_id, combination_hash),
  KEY idx_outfits_occasion (occasion_id),
  KEY idx_outfits_shop_scan (shop_scan_id),
  CONSTRAINT fk_outfits_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_outfits_occasion FOREIGN KEY (occasion_id) REFERENCES occasions (id) ON DELETE SET NULL,
  CONSTRAINT fk_outfits_shop_scan FOREIGN KEY (shop_scan_id) REFERENCES shop_scans (id) ON DELETE CASCADE,
  CONSTRAINT chk_outfits_source CHECK (source IN ('GENERATED','MANUAL','SHOP_SCAN')),
  CONSTRAINT chk_outfits_status CHECK (status IN ('SUGGESTED','SAVED','DISCARDED')),
  CONSTRAINT chk_outfits_season CHECK (season IS NULL OR season IN ('SPRING','SUMMER','AUTUMN','WINTER')),
  CONSTRAINT chk_outfits_score CHECK (score IS NULL OR score BETWEEN 0 AND 100)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Conjuntos de prendas';

-- [F1] Prendas que forman cada outfit
CREATE TABLE outfit_items (
  outfit_id   BIGINT      NOT NULL,
  garment_id  BIGINT      NOT NULL,
  slot        VARCHAR(20) NOT NULL,
  layer_order TINYINT     NOT NULL DEFAULT 0,
  PRIMARY KEY (outfit_id, garment_id),
  KEY idx_outfit_items_garment (garment_id),
  CONSTRAINT fk_outfit_items_outfit FOREIGN KEY (outfit_id) REFERENCES outfits (id) ON DELETE CASCADE,
  CONSTRAINT fk_outfit_items_garment FOREIGN KEY (garment_id) REFERENCES garments (id) ON DELETE CASCADE,
  CONSTRAINT chk_outfit_items_slot CHECK (slot IN ('TOP','MIDLAYER','BOTTOM','ONE_PIECE','OUTERWEAR','FOOTWEAR','BAG','HEADWEAR','ACCESSORY'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Composición de cada outfit';

-- [F1] Opiniones del usuario sobre los outfits (fuente del aprendizaje)
CREATE TABLE outfit_feedback (
  id            BIGINT      NOT NULL AUTO_INCREMENT,
  user_id       BIGINT      NOT NULL,
  outfit_id     BIGINT      NULL COMMENT 'NULL si el outfit se borró (el aprendizaje se conserva)',
  feedback_type VARCHAR(20) NOT NULL,
  reason        VARCHAR(30) NULL,
  rating        TINYINT     NULL,
  features      JSON        NOT NULL COMMENT 'Copia de las características del outfit en ese momento',
  created_at    DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  KEY idx_outfit_feedback_user_date (user_id, created_at),
  KEY idx_outfit_feedback_outfit (outfit_id),
  CONSTRAINT fk_outfit_feedback_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_outfit_feedback_outfit FOREIGN KEY (outfit_id) REFERENCES outfits (id) ON DELETE SET NULL,
  CONSTRAINT chk_outfit_feedback_type CHECK (feedback_type IN ('LIKE','DISLIKE','SAVE','WEAR','SKIP','DISCARD')),
  CONSTRAINT chk_outfit_feedback_reason CHECK (reason IS NULL OR reason IN ('COLORS','STYLE','FORMALITY','WEATHER','COMFORT','NOT_MY_STYLE','REPEATED','OTHER')),
  CONSTRAINT chk_outfit_feedback_rating CHECK (rating IS NULL OR rating BETWEEN 1 AND 5)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Me gusta / no me gusta / me lo he puesto';

-- [F1] Pesos aprendidos y declarados de las preferencias del usuario
CREATE TABLE user_preferences (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  user_id      BIGINT       NOT NULL,
  feature_type VARCHAR(20)  NOT NULL,
  feature_key  VARCHAR(100) NOT NULL COMMENT 'Ej.: NAVY, NAVY|WHITE, CASUAL, 152|318',
  weight       DECIMAL(7,4) NOT NULL DEFAULT 0 COMMENT 'Entre -3 y +3. Positivo = le gusta',
  source       VARCHAR(10)  NOT NULL DEFAULT 'LEARNED',
  interactions INT          NOT NULL DEFAULT 0,
  updated_at   DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_preferences_feature (user_id, feature_type, feature_key),
  CONSTRAINT fk_user_preferences_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT chk_user_preferences_type CHECK (feature_type IN ('COLOR','COLOR_PAIR','STYLE','CATEGORY','PATTERN','MATERIAL','FORMALITY','GARMENT','GARMENT_PAIR','BRAND','OCCASION')),
  CONSTRAINT chk_user_preferences_weight CHECK (weight BETWEEN -3 AND 3),
  CONSTRAINT chk_user_preferences_source CHECK (source IN ('EXPLICIT','LEARNED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Modelo de gustos del usuario';

-- [F2] Calendario: outfits planificados y llevados
CREATE TABLE calendar_entries (
  id             BIGINT       NOT NULL AUTO_INCREMENT,
  user_id        BIGINT       NOT NULL,
  outfit_id      BIGINT       NULL,
  entry_date     DATE         NOT NULL,
  entry_type     VARCHAR(10)  NOT NULL,
  occasion_id    BIGINT       NULL,
  event_name     VARCHAR(100) NULL,
  weather_temp_c DECIMAL(4,1) NULL,
  notes          VARCHAR(500) NULL,
  created_at     DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at     DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  KEY idx_calendar_entries_user_date (user_id, entry_date),
  KEY idx_calendar_entries_outfit (outfit_id),
  KEY idx_calendar_entries_occasion (occasion_id),
  CONSTRAINT fk_calendar_entries_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_calendar_entries_outfit FOREIGN KEY (outfit_id) REFERENCES outfits (id) ON DELETE SET NULL,
  CONSTRAINT fk_calendar_entries_occasion FOREIGN KEY (occasion_id) REFERENCES occasions (id) ON DELETE SET NULL,
  CONSTRAINT chk_calendar_entries_type CHECK (entry_type IN ('PLANNED','WORN'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Agenda de looks';

-- [F2] Imágenes del probador virtual generadas por IA
CREATE TABLE tryon_renders (
  id                 BIGINT       NOT NULL AUTO_INCREMENT,
  public_id          CHAR(36)     NOT NULL,
  user_id            BIGINT       NOT NULL,
  outfit_id          BIGINT       NULL,
  user_photo_id      BIGINT       NOT NULL,
  provider           VARCHAR(30)  NOT NULL,
  provider_job_id    VARCHAR(100) NULL,
  status             VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
  result_storage_key VARCHAR(255) NULL,
  error_code         VARCHAR(60)  NULL,
  cost_usd           DECIMAL(8,4) NULL,
  ai_generated       BOOLEAN      NOT NULL DEFAULT TRUE COMMENT 'Siempre TRUE: obliga a etiquetar la imagen (Reglamento de IA)',
  created_at         DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  completed_at       DATETIME(6)  NULL,
  expires_at         DATETIME(6)  NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_tryon_renders_public_id (public_id),
  KEY idx_tryon_renders_user_date (user_id, created_at),
  KEY idx_tryon_renders_outfit (outfit_id),
  KEY idx_tryon_renders_photo (user_photo_id),
  KEY idx_tryon_renders_status (status),
  CONSTRAINT fk_tryon_renders_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_tryon_renders_outfit FOREIGN KEY (outfit_id) REFERENCES outfits (id) ON DELETE SET NULL,
  CONSTRAINT fk_tryon_renders_photo FOREIGN KEY (user_photo_id) REFERENCES user_photos (id) ON DELETE CASCADE,
  CONSTRAINT chk_tryon_renders_status CHECK (status IN ('PENDING','PROCESSING','COMPLETED','FAILED','EXPIRED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Resultados del probador virtual';

-- [F1] Huecos detectados en el armario
CREATE TABLE wardrobe_gaps (
  id                  BIGINT       NOT NULL AUTO_INCREMENT,
  user_id             BIGINT       NOT NULL,
  gap_type            VARCHAR(20)  NOT NULL,
  essential_item_id   BIGINT       NULL,
  occasion_id         BIGINT       NULL,
  unlock_count        INT          NOT NULL DEFAULT 0 COMMENT 'Outfits nuevos que desbloquearía',
  priority_score      DECIMAL(6,2) NOT NULL DEFAULT 0,
  status              VARCHAR(20)  NOT NULL DEFAULT 'OPEN',
  resolved_garment_id BIGINT       NULL,
  computed_at         DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  KEY idx_wardrobe_gaps_user_status (user_id, status),
  KEY idx_wardrobe_gaps_essential (essential_item_id),
  KEY idx_wardrobe_gaps_occasion (occasion_id),
  KEY idx_wardrobe_gaps_garment (resolved_garment_id),
  CONSTRAINT fk_wardrobe_gaps_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_wardrobe_gaps_essential FOREIGN KEY (essential_item_id) REFERENCES essential_items (id) ON DELETE CASCADE,
  CONSTRAINT fk_wardrobe_gaps_occasion FOREIGN KEY (occasion_id) REFERENCES occasions (id) ON DELETE CASCADE,
  CONSTRAINT fk_wardrobe_gaps_garment FOREIGN KEY (resolved_garment_id) REFERENCES garments (id) ON DELETE SET NULL,
  CONSTRAINT chk_wardrobe_gaps_type CHECK (gap_type IN ('ESSENTIAL_ITEM','OCCASION_UNCOVERED')),
  CONSTRAINT chk_wardrobe_gaps_status CHECK (status IN ('OPEN','DISMISSED','RESOLVED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Qué le falta al armario';

-- =====================================================================
--  MÓDULO 7 · NEGOCIO Y PLATAFORMA
-- =====================================================================

-- [F2] Planes de suscripción
CREATE TABLE plans (
  id               BIGINT      NOT NULL AUTO_INCREMENT,
  code             VARCHAR(30) NOT NULL,
  price_cents      INT         NOT NULL DEFAULT 0 COMMENT 'IVA incluido',
  currency         CHAR(3)     NOT NULL DEFAULT 'EUR',
  billing_interval VARCHAR(10) NOT NULL DEFAULT 'NONE',
  is_active        BOOLEAN     NOT NULL DEFAULT TRUE,
  created_at       DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  UNIQUE KEY uk_plans_code (code),
  CONSTRAINT chk_plans_price CHECK (price_cents >= 0),
  CONSTRAINT chk_plans_interval CHECK (billing_interval IN ('NONE','MONTH','YEAR'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Gratis, Premium mensual, Premium anual';

-- [F2] Límites y funciones incluidas en cada plan (añadir una fila = nueva ventaja)
CREATE TABLE plan_entitlements (
  plan_id          BIGINT      NOT NULL,
  entitlement_code VARCHAR(40) NOT NULL,
  limit_value      INT         NULL COMMENT 'NULL = ilimitado',
  is_enabled       BOOLEAN     NOT NULL DEFAULT TRUE,
  PRIMARY KEY (plan_id, entitlement_code),
  CONSTRAINT fk_plan_entitlements_plan FOREIGN KEY (plan_id) REFERENCES plans (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='MAX_GARMENTS, MONTHLY_TRY_ONS...';

-- [F2] Suscripciones de los usuarios
CREATE TABLE subscriptions (
  id                       BIGINT       NOT NULL AUTO_INCREMENT,
  user_id                  BIGINT       NOT NULL,
  plan_id                  BIGINT       NOT NULL,
  status                   VARCHAR(20)  NOT NULL,
  provider                 VARCHAR(20)  NOT NULL DEFAULT 'INTERNAL',
  provider_customer_id     VARCHAR(100) NULL,
  provider_subscription_id VARCHAR(100) NULL,
  current_period_start     DATETIME(6)  NULL,
  current_period_end       DATETIME(6)  NULL,
  cancel_at_period_end     BOOLEAN      NOT NULL DEFAULT FALSE,
  canceled_at              DATETIME(6)  NULL,
  created_at               DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at               DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  UNIQUE KEY uk_subscriptions_provider_id (provider, provider_subscription_id),
  KEY idx_subscriptions_user_status (user_id, status),
  KEY idx_subscriptions_plan (plan_id),
  CONSTRAINT fk_subscriptions_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_subscriptions_plan FOREIGN KEY (plan_id) REFERENCES plans (id) ON DELETE RESTRICT,
  CONSTRAINT chk_subscriptions_status CHECK (status IN ('TRIALING','ACTIVE','PAST_DUE','CANCELED','EXPIRED')),
  CONSTRAINT chk_subscriptions_provider CHECK (provider IN ('INTERNAL','STRIPE','APP_STORE','GOOGLE_PLAY'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Estado de la suscripción';

-- [F3] Pagos (NUNCA se guardan datos de tarjeta: los gestiona la pasarela)
CREATE TABLE payments (
  id                  BIGINT       NOT NULL AUTO_INCREMENT,
  subscription_id     BIGINT       NOT NULL,
  amount_cents        INT          NOT NULL,
  currency            CHAR(3)      NOT NULL DEFAULT 'EUR',
  status              VARCHAR(20)  NOT NULL,
  provider_payment_id VARCHAR(100) NOT NULL,
  invoice_url         VARCHAR(500) NULL,
  paid_at             DATETIME(6)  NULL,
  created_at          DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  UNIQUE KEY uk_payments_provider_payment (provider_payment_id),
  KEY idx_payments_subscription (subscription_id),
  CONSTRAINT fk_payments_subscription FOREIGN KEY (subscription_id) REFERENCES subscriptions (id) ON DELETE CASCADE,
  CONSTRAINT chk_payments_amount CHECK (amount_cents >= 0),
  CONSTRAINT chk_payments_status CHECK (status IN ('PENDING','SUCCEEDED','FAILED','REFUNDED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Historial de cobros';

-- [F1] Contadores de uso mensual (para límites y control de costes)
CREATE TABLE usage_counters (
  user_id     BIGINT      NOT NULL,
  metric_code VARCHAR(40) NOT NULL COMMENT 'AI_ANALYSIS, TRY_ON, SHOP_SCAN...',
  period      CHAR(7)     NOT NULL COMMENT 'YYYY-MM',
  used        INT         NOT NULL DEFAULT 0,
  PRIMARY KEY (user_id, metric_code, period),
  CONSTRAINT fk_usage_counters_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT chk_usage_counters_used CHECK (used >= 0),
  CONSTRAINT chk_usage_counters_period CHECK (period REGEXP '^[0-9]{4}-(0[1-9]|1[0-2])$')
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Consumo mensual por usuario';

-- [F1] Interruptores de funcionalidades (activar/desactivar sin desplegar)
CREATE TABLE feature_flags (
  id              BIGINT       NOT NULL AUTO_INCREMENT,
  code            VARCHAR(50)  NOT NULL,
  description     VARCHAR(200) NULL,
  is_enabled      BOOLEAN      NOT NULL DEFAULT FALSE,
  rollout_percent TINYINT      NOT NULL DEFAULT 100 COMMENT '% de usuarios que la ven',
  updated_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  UNIQUE KEY uk_feature_flags_code (code),
  CONSTRAINT chk_feature_flags_rollout CHECK (rollout_percent BETWEEN 0 AND 100)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Feature toggles';

-- [F1] Registro de llamadas a servicios de IA (solo metadatos, nunca imágenes ni textos)
CREATE TABLE ai_requests (
  id            BIGINT        NOT NULL AUTO_INCREMENT,
  user_id       BIGINT        NULL,
  request_type  VARCHAR(30)   NOT NULL,
  provider      VARCHAR(30)   NOT NULL,
  model         VARCHAR(60)   NULL,
  status        VARCHAR(20)   NOT NULL,
  input_tokens  INT           NULL,
  output_tokens INT           NULL,
  cost_usd      DECIMAL(10,6) NULL,
  latency_ms    INT           NULL,
  error_code    VARCHAR(60)   NULL,
  created_at    DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  KEY idx_ai_requests_user_date (user_id, created_at),
  KEY idx_ai_requests_type_date (request_type, created_at),
  CONSTRAINT fk_ai_requests_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE SET NULL,
  CONSTRAINT chk_ai_requests_type CHECK (request_type IN ('GARMENT_ANALYSIS','SHOP_ANALYSIS','BACKGROUND_REMOVAL','TRY_ON','STYLE_CHAT')),
  CONSTRAINT chk_ai_requests_status CHECK (status IN ('SUCCESS','ERROR','REFUSED','TIMEOUT','RATE_LIMITED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Costes y errores de IA';
```


### D.3 Datos maestros (V2)

*backend/src/main/resources/db/migration/V2__seed_catalogs.sql*
```sql
-- =====================================================================
--  OUTFITARIO · V2 · Datos maestros (catálogos, planes, flags, textos legales)
-- ---------------------------------------------------------------------
--  Los nombres visibles NO se guardan aquí: el frontend los traduce con
--  la clave i18n `catalog.<tipo>.<CODE>` (ej. catalog.category.JEANS).
--  Así añadir un idioma no exige tocar la base de datos.
-- =====================================================================

SET NAMES utf8mb4;

-- ---------------------------------------------------------------------
-- Roles
-- ---------------------------------------------------------------------
INSERT INTO roles (id, name, description) VALUES
 (1, 'ROLE_USER',  'Usuario registrado'),
 (2, 'ROLE_ADMIN', 'Administrador de la plataforma');

-- ---------------------------------------------------------------------
-- Categorías · grupos (padres)
-- formalidad 1 deportivo … 5 etiqueta · abrigo 1 muy fresco … 5 muy abrigado
-- ---------------------------------------------------------------------
INSERT INTO categories (id, parent_id, code, slot, layer_level, target, default_formality, default_warmth, sort_order) VALUES
 (1, NULL, 'TOPS',        'TOP',       20, 'UNISEX', 2, 2, 10),
 (2, NULL, 'MIDLAYERS',   'MIDLAYER',  30, 'UNISEX', 3, 3, 20),
 (3, NULL, 'BOTTOMS',     'BOTTOM',    10, 'UNISEX', 3, 3, 30),
 (4, NULL, 'ONE_PIECES',  'ONE_PIECE', 20, 'UNISEX', 3, 2, 40),
 (5, NULL, 'OUTERWEAR',   'OUTERWEAR', 40, 'UNISEX', 3, 4, 50),
 (6, NULL, 'FOOTWEAR',    'FOOTWEAR',   5, 'UNISEX', 3, 3, 60),
 (7, NULL, 'BAGS',        'BAG',       50, 'UNISEX', 3, 3, 70),
 (8, NULL, 'HEADWEAR',    'HEADWEAR',  60, 'UNISEX', 2, 3, 80),
 (9, NULL, 'ACCESSORIES', 'ACCESSORY', 55, 'UNISEX', 3, 3, 90);

-- Categorías · tipos concretos
INSERT INTO categories (parent_id, code, slot, layer_level, target, default_formality, default_warmth, sort_order) VALUES
 -- Partes de arriba
 (1, 'TSHIRT',             'TOP',       20, 'UNISEX',     2, 1, 11),
 (1, 'LONGSLEEVE_TSHIRT',  'TOP',       20, 'UNISEX',     2, 2, 12),
 (1, 'POLO',               'TOP',       20, 'UNISEX',     3, 1, 13),
 (1, 'SHIRT',              'TOP',       20, 'UNISEX',     4, 2, 14),
 (1, 'BLOUSE',             'TOP',       20, 'WOMENSWEAR', 4, 1, 15),
 (1, 'TANK_TOP',           'TOP',       20, 'UNISEX',     1, 1, 16),
 (1, 'CROP_TOP',           'TOP',       20, 'WOMENSWEAR', 2, 1, 17),
 (1, 'SPORTS_TOP',         'TOP',       20, 'UNISEX',     1, 1, 18),
 -- Capas intermedias
 (2, 'SWEATER',            'MIDLAYER',  30, 'UNISEX',     3, 4, 21),
 (2, 'CARDIGAN',           'MIDLAYER',  30, 'UNISEX',     3, 3, 22),
 (2, 'SWEATSHIRT',         'MIDLAYER',  30, 'UNISEX',     1, 3, 23),
 (2, 'HOODIE',             'MIDLAYER',  30, 'UNISEX',     1, 3, 24),
 (2, 'VEST',               'MIDLAYER',  30, 'UNISEX',     4, 2, 25),
 (2, 'OVERSHIRT',          'MIDLAYER',  30, 'UNISEX',     2, 3, 26),
 -- Partes de abajo
 (3, 'JEANS',              'BOTTOM',    10, 'UNISEX',     2, 3, 31),
 (3, 'CHINOS',             'BOTTOM',    10, 'UNISEX',     3, 2, 32),
 (3, 'TAILORED_TROUSERS',  'BOTTOM',    10, 'UNISEX',     5, 2, 33),
 (3, 'JOGGERS',            'BOTTOM',    10, 'UNISEX',     1, 3, 34),
 (3, 'CARGO_PANTS',        'BOTTOM',    10, 'UNISEX',     1, 3, 35),
 (3, 'SHORTS',             'BOTTOM',    10, 'UNISEX',     1, 1, 36),
 (3, 'SKIRT_MINI',         'BOTTOM',    10, 'WOMENSWEAR', 2, 1, 37),
 (3, 'SKIRT_MIDI',         'BOTTOM',    10, 'WOMENSWEAR', 3, 2, 38),
 (3, 'LEGGINGS',           'BOTTOM',    10, 'UNISEX',     1, 2, 39),
 -- Piezas únicas
 (4, 'CASUAL_DRESS',       'ONE_PIECE', 20, 'WOMENSWEAR', 2, 1, 41),
 (4, 'COCKTAIL_DRESS',     'ONE_PIECE', 20, 'WOMENSWEAR', 4, 1, 42),
 (4, 'EVENING_GOWN',       'ONE_PIECE', 20, 'WOMENSWEAR', 5, 1, 43),
 (4, 'JUMPSUIT',           'ONE_PIECE', 20, 'UNISEX',     3, 2, 44),
 -- Prendas de abrigo
 (5, 'BLAZER',             'OUTERWEAR', 40, 'UNISEX',     4, 2, 51),
 (5, 'SUIT_JACKET',        'OUTERWEAR', 40, 'UNISEX',     5, 2, 52),
 (5, 'DENIM_JACKET',       'OUTERWEAR', 40, 'UNISEX',     2, 3, 53),
 (5, 'LEATHER_JACKET',     'OUTERWEAR', 40, 'UNISEX',     2, 3, 54),
 (5, 'BOMBER_JACKET',      'OUTERWEAR', 40, 'UNISEX',     2, 3, 55),
 (5, 'TRENCH_COAT',        'OUTERWEAR', 40, 'UNISEX',     4, 3, 56),
 (5, 'WOOL_COAT',          'OUTERWEAR', 40, 'UNISEX',     4, 5, 57),
 (5, 'PUFFER_JACKET',      'OUTERWEAR', 40, 'UNISEX',     1, 5, 58),
 (5, 'PARKA',              'OUTERWEAR', 40, 'UNISEX',     2, 5, 59),
 (5, 'RAINCOAT',           'OUTERWEAR', 40, 'UNISEX',     1, 3, 60),
 -- Calzado
 (6, 'SNEAKERS',           'FOOTWEAR',   5, 'UNISEX',     2, 3, 61),
 (6, 'RUNNING_SHOES',      'FOOTWEAR',   5, 'UNISEX',     1, 3, 62),
 (6, 'LOAFERS',            'FOOTWEAR',   5, 'UNISEX',     4, 3, 63),
 (6, 'OXFORD_SHOES',       'FOOTWEAR',   5, 'UNISEX',     5, 3, 64),
 (6, 'CHELSEA_BOOTS',      'FOOTWEAR',   5, 'UNISEX',     3, 4, 65),
 (6, 'ANKLE_BOOTS',        'FOOTWEAR',   5, 'UNISEX',     3, 4, 66),
 (6, 'TALL_BOOTS',         'FOOTWEAR',   5, 'UNISEX',     3, 5, 67),
 (6, 'HIGH_HEELS',         'FOOTWEAR',   5, 'WOMENSWEAR', 5, 2, 68),
 (6, 'BALLET_FLATS',       'FOOTWEAR',   5, 'WOMENSWEAR', 3, 2, 69),
 (6, 'SANDALS',            'FOOTWEAR',   5, 'UNISEX',     1, 1, 70),
 -- Bolsos
 (7, 'HANDBAG',            'BAG',       50, 'WOMENSWEAR', 4, 3, 71),
 (7, 'TOTE_BAG',           'BAG',       50, 'UNISEX',     2, 3, 72),
 (7, 'CROSSBODY_BAG',      'BAG',       50, 'UNISEX',     2, 3, 73),
 (7, 'BACKPACK',           'BAG',       50, 'UNISEX',     1, 3, 74),
 (7, 'CLUTCH',             'BAG',       50, 'WOMENSWEAR', 5, 3, 75),
 -- Cabeza
 (8, 'CAP',                'HEADWEAR',  60, 'UNISEX',     1, 2, 81),
 (8, 'BEANIE',             'HEADWEAR',  60, 'UNISEX',     1, 4, 82),
 (8, 'HAT',                'HEADWEAR',  60, 'UNISEX',     3, 3, 83),
 -- Complementos
 (9, 'BELT',               'ACCESSORY', 55, 'UNISEX',     3, 3, 91),
 (9, 'SCARF',              'ACCESSORY', 55, 'UNISEX',     3, 4, 92),
 (9, 'TIE',                'ACCESSORY', 55, 'UNISEX',     5, 3, 93),
 (9, 'SUNGLASSES',         'ACCESSORY', 55, 'UNISEX',     2, 3, 94),
 (9, 'WATCH',              'ACCESSORY', 55, 'UNISEX',     3, 3, 95),
 (9, 'JEWELRY',            'ACCESSORY', 55, 'UNISEX',     3, 3, 96);

-- ---------------------------------------------------------------------
-- Colores de referencia (el motor calcula HSL/CIELAB a partir del hex)
-- ---------------------------------------------------------------------
INSERT INTO colors (code, hex, family, is_neutral, sort_order) VALUES
 ('BLACK',       '#1C1C1C', 'NEUTRAL',  TRUE,   1),
 ('CHARCOAL',    '#3E3E42', 'NEUTRAL',  TRUE,   2),
 ('GREY',        '#8C8C8C', 'NEUTRAL',  TRUE,   3),
 ('LIGHT_GREY',  '#C8C8C8', 'NEUTRAL',  TRUE,   4),
 ('WHITE',       '#FFFFFF', 'NEUTRAL',  TRUE,   5),
 ('OFF_WHITE',   '#F3EFE6', 'NEUTRAL',  TRUE,   6),
 ('BEIGE',       '#D8C3A5', 'NEUTRAL',  TRUE,   7),
 ('CAMEL',       '#C19A6B', 'EARTH',    TRUE,   8),
 ('BROWN',       '#6B4423', 'EARTH',    TRUE,   9),
 ('KHAKI',       '#A89F6B', 'EARTH',    TRUE,  10),
 ('OLIVE',       '#6B6B3A', 'EARTH',    TRUE,  11),
 ('NAVY',        '#1F2A44', 'NEUTRAL',  TRUE,  12),
 ('DENIM_BLUE',  '#4A6A8A', 'NEUTRAL',  TRUE,  13),
 ('LIGHT_BLUE',  '#A9CBE8', 'COOL',     FALSE, 14),
 ('BLUE',        '#2F5DA8', 'COOL',     FALSE, 15),
 ('TURQUOISE',   '#2BB3B1', 'COOL',     FALSE, 16),
 ('MINT',        '#A8DCC1', 'COOL',     FALSE, 17),
 ('GREEN',       '#2E8B57', 'COOL',     FALSE, 18),
 ('BOTTLE_GREEN','#1E4D3A', 'COOL',     FALSE, 19),
 ('LAVENDER',    '#B8A6D9', 'COOL',     FALSE, 20),
 ('PURPLE',      '#5E3A8C', 'COOL',     FALSE, 21),
 ('FUCHSIA',     '#C2185B', 'COOL',     FALSE, 22),
 ('PINK',        '#F2A6B8', 'WARM',     FALSE, 23),
 ('RED',         '#C62828', 'WARM',     FALSE, 24),
 ('BURGUNDY',    '#7B1E30', 'WARM',     FALSE, 25),
 ('CORAL',       '#F27A63', 'WARM',     FALSE, 26),
 ('ORANGE',      '#EF7D1A', 'WARM',     FALSE, 27),
 ('MUSTARD',     '#D4A017', 'WARM',     FALSE, 28),
 ('YELLOW',      '#F5D547', 'WARM',     FALSE, 29),
 ('TERRACOTTA',  '#B5553A', 'EARTH',    FALSE, 30),
 ('GOLD',        '#C9A227', 'METALLIC', FALSE, 31),
 ('SILVER',      '#BFC1C2', 'METALLIC', TRUE,  32);

-- ---------------------------------------------------------------------
-- Estampados (boldness: 0 liso · 1 sutil · 2 medio · 3 llamativo)
-- ---------------------------------------------------------------------
INSERT INTO patterns (code, boldness) VALUES
 ('SOLID', 0), ('TEXTURED', 1), ('PINSTRIPE', 1), ('HERRINGBONE', 1),
 ('STRIPES', 2), ('CHECKS', 2), ('HOUNDSTOOTH', 2), ('POLKA_DOTS', 2),
 ('GEOMETRIC', 2), ('GRAPHIC_PRINT', 2), ('FLORAL', 3), ('ANIMAL_PRINT', 3),
 ('CAMOUFLAGE', 3), ('PAISLEY', 3), ('TIE_DYE', 3);

-- ---------------------------------------------------------------------
-- Materiales (warmth 1 muy fresco … 5 muy abrigado)
-- ---------------------------------------------------------------------
INSERT INTO materials (code, warmth) VALUES
 ('COTTON', 2), ('LINEN', 1), ('DENIM', 3), ('WOOL', 5), ('CASHMERE', 5),
 ('KNIT', 4), ('SILK', 2), ('SATIN', 2), ('POLYESTER', 2), ('VISCOSE', 2),
 ('LEATHER', 3), ('FAUX_LEATHER', 3), ('SUEDE', 3), ('CORDUROY', 4),
 ('FLEECE', 4), ('DOWN', 5), ('TECHNICAL', 2), ('CANVAS', 2);

-- ---------------------------------------------------------------------
-- Estilos
-- ---------------------------------------------------------------------
INSERT INTO styles (code, sort_order) VALUES
 ('CASUAL', 1), ('SMART_CASUAL', 2), ('BUSINESS', 3), ('FORMAL', 4),
 ('STREETWEAR', 5), ('ATHLEISURE', 6), ('MINIMALIST', 7), ('CLASSIC', 8),
 ('BOHEMIAN', 9), ('ROCK', 10), ('PREPPY', 11), ('ROMANTIC', 12), ('VINTAGE', 13);

-- ---------------------------------------------------------------------
-- Ocasiones (rango de formalidad admitido)
-- ---------------------------------------------------------------------
INSERT INTO occasions (code, min_formality, max_formality, icon, sort_order) VALUES
 ('CASUAL_DAY',       1, 3, 'sunny',            1),
 ('UNIVERSITY',       1, 3, 'school',           2),
 ('WORK_CASUAL',      2, 4, 'work',             3),
 ('WORK_OFFICE',      3, 5, 'business_center',  4),
 ('JOB_INTERVIEW',    4, 5, 'handshake',        5),
 ('DATE',             2, 4, 'favorite',         6),
 ('PARTY_NIGHT',      2, 5, 'nightlife',        7),
 ('FAMILY_GATHERING', 2, 4, 'family_restroom',  8),
 ('WEDDING_GUEST',    4, 5, 'celebration',      9),
 ('FORMAL_EVENT',     5, 5, 'theater_comedy',  10),
 ('TRAVEL',           1, 3, 'flight',          11),
 ('BEACH',            1, 2, 'beach_access',    12),
 ('SPORT',            1, 1, 'fitness_center',  13);

-- ---------------------------------------------------------------------
-- Fondo de armario de referencia (para "¿qué me falta?")
-- Se resuelven los IDs por código para no depender del orden de inserción.
-- ---------------------------------------------------------------------
INSERT INTO essential_items (code, category_id, color_id, pattern_id, style_id, target, formality, warmth, priority)
SELECT e.code, c.id, col.id, p.id, s.id, e.target, e.formality, e.warmth, e.priority
FROM (
  SELECT 'WHITE_TSHIRT'         AS code, 'TSHIRT'            AS cat, 'WHITE'      AS col, 'SOLID'   AS pat, 'MINIMALIST'   AS sty, 'UNISEX'     AS target, 2 AS formality, 1 AS warmth, 1 AS priority
  UNION ALL SELECT 'BLACK_TSHIRT',        'TSHIRT',            'BLACK',      'SOLID',   'MINIMALIST',   'UNISEX',     2, 1, 2
  UNION ALL SELECT 'BRETON_TOP',          'LONGSLEEVE_TSHIRT', 'WHITE',      'STRIPES', 'CLASSIC',      'UNISEX',     2, 2, 4
  UNION ALL SELECT 'WHITE_SHIRT',         'SHIRT',             'WHITE',      'SOLID',   'CLASSIC',      'UNISEX',     4, 2, 1
  UNION ALL SELECT 'LIGHT_BLUE_SHIRT',    'SHIRT',             'LIGHT_BLUE', 'SOLID',   'CLASSIC',      'UNISEX',     4, 2, 2
  UNION ALL SELECT 'NAVY_POLO',           'POLO',              'NAVY',       'SOLID',   'PREPPY',       'MENSWEAR',   3, 1, 3
  UNION ALL SELECT 'SILK_BLOUSE',         'BLOUSE',            'OFF_WHITE',  'SOLID',   'CLASSIC',      'WOMENSWEAR', 4, 1, 2
  UNION ALL SELECT 'GREY_SWEATER',        'SWEATER',           'GREY',       'SOLID',   'MINIMALIST',   'UNISEX',     3, 4, 2
  UNION ALL SELECT 'NAVY_SWEATER',        'SWEATER',           'NAVY',       'SOLID',   'CLASSIC',      'UNISEX',     3, 4, 3
  UNION ALL SELECT 'NEUTRAL_CARDIGAN',    'CARDIGAN',          'BEIGE',      'SOLID',   'CLASSIC',      'UNISEX',     3, 3, 4
  UNION ALL SELECT 'DARK_JEANS',          'JEANS',             'DENIM_BLUE', 'SOLID',   'CASUAL',       'UNISEX',     2, 3, 1
  UNION ALL SELECT 'BEIGE_CHINOS',        'CHINOS',            'BEIGE',      'SOLID',   'SMART_CASUAL', 'UNISEX',     3, 2, 2
  UNION ALL SELECT 'BLACK_TROUSERS',      'TAILORED_TROUSERS', 'BLACK',      'SOLID',   'BUSINESS',     'UNISEX',     5, 2, 2
  UNION ALL SELECT 'GREY_TROUSERS',       'TAILORED_TROUSERS', 'GREY',       'SOLID',   'BUSINESS',     'MENSWEAR',   5, 2, 3
  UNION ALL SELECT 'BLACK_MIDI_SKIRT',    'SKIRT_MIDI',        'BLACK',      'SOLID',   'CLASSIC',      'WOMENSWEAR', 3, 2, 3
  UNION ALL SELECT 'LITTLE_BLACK_DRESS',  'COCKTAIL_DRESS',    'BLACK',      'SOLID',   'CLASSIC',      'WOMENSWEAR', 4, 1, 2
  UNION ALL SELECT 'NAVY_BLAZER',         'BLAZER',            'NAVY',       'SOLID',   'SMART_CASUAL', 'UNISEX',     4, 2, 1
  UNION ALL SELECT 'DENIM_JACKET',        'DENIM_JACKET',      'DENIM_BLUE', 'SOLID',   'CASUAL',       'UNISEX',     2, 3, 3
  UNION ALL SELECT 'BLACK_LEATHER_JACKET','LEATHER_JACKET',    'BLACK',      'SOLID',   'ROCK',         'UNISEX',     2, 3, 4
  UNION ALL SELECT 'BEIGE_TRENCH',        'TRENCH_COAT',       'BEIGE',      'SOLID',   'CLASSIC',      'UNISEX',     4, 3, 2
  UNION ALL SELECT 'CAMEL_COAT',          'WOOL_COAT',         'CAMEL',      'SOLID',   'CLASSIC',      'UNISEX',     4, 5, 2
  UNION ALL SELECT 'WHITE_SNEAKERS',      'SNEAKERS',          'WHITE',      'SOLID',   'MINIMALIST',   'UNISEX',     2, 3, 1
  UNION ALL SELECT 'BROWN_CHELSEA_BOOTS', 'CHELSEA_BOOTS',     'BROWN',      'SOLID',   'SMART_CASUAL', 'UNISEX',     3, 4, 2
  UNION ALL SELECT 'BLACK_ANKLE_BOOTS',   'ANKLE_BOOTS',       'BLACK',      'SOLID',   'CLASSIC',      'WOMENSWEAR', 3, 4, 2
  UNION ALL SELECT 'BLACK_LOAFERS',       'LOAFERS',           'BLACK',      'SOLID',   'CLASSIC',      'UNISEX',     4, 3, 3
  UNION ALL SELECT 'BROWN_OXFORDS',       'OXFORD_SHOES',      'BROWN',      'SOLID',   'FORMAL',       'MENSWEAR',   5, 3, 3
  UNION ALL SELECT 'NUDE_HEELS',          'HIGH_HEELS',        'BEIGE',      'SOLID',   'FORMAL',       'WOMENSWEAR', 5, 2, 3
  UNION ALL SELECT 'BLACK_BALLET_FLATS',  'BALLET_FLATS',      'BLACK',      'SOLID',   'CLASSIC',      'WOMENSWEAR', 3, 2, 3
  UNION ALL SELECT 'NEUTRAL_HANDBAG',     'HANDBAG',           'CAMEL',      'SOLID',   'CLASSIC',      'WOMENSWEAR', 4, 3, 3
  UNION ALL SELECT 'BROWN_BELT',          'BELT',              'BROWN',      'SOLID',   'CLASSIC',      'UNISEX',     3, 3, 2
  UNION ALL SELECT 'BLACK_BELT',          'BELT',              'BLACK',      'SOLID',   'CLASSIC',      'UNISEX',     3, 3, 2
) AS e
JOIN categories c ON c.code = e.cat
LEFT JOIN colors   col ON col.code = e.col
LEFT JOIN patterns p   ON p.code   = e.pat
LEFT JOIN styles   s   ON s.code   = e.sty;

-- ---------------------------------------------------------------------
-- Planes y ventajas (precios IVA incluido; ajustables sin tocar código)
-- ---------------------------------------------------------------------
INSERT INTO plans (id, code, price_cents, currency, billing_interval) VALUES
 (1, 'FREE',            0,    'EUR', 'NONE'),
 (2, 'PREMIUM_MONTHLY', 499,  'EUR', 'MONTH'),
 (3, 'PREMIUM_YEARLY',  3999, 'EUR', 'YEAR');

INSERT INTO plan_entitlements (plan_id, entitlement_code, limit_value, is_enabled) VALUES
 (1, 'MAX_GARMENTS',            100,  TRUE),
 (1, 'MONTHLY_AI_ANALYSES',     30,   TRUE),
 (1, 'MONTHLY_SHOP_SCANS',      5,    TRUE),
 (1, 'MONTHLY_TRY_ONS',         0,    FALSE),
 (1, 'DAILY_OUTFIT_GENERATIONS',10,   TRUE),
 (1, 'ADVANCED_STATS',          NULL, FALSE),
 (1, 'CALENDAR_PLANNER',        NULL, TRUE),
 (2, 'MAX_GARMENTS',            NULL, TRUE),
 (2, 'MONTHLY_AI_ANALYSES',     300,  TRUE),
 (2, 'MONTHLY_SHOP_SCANS',      NULL, TRUE),
 (2, 'MONTHLY_TRY_ONS',         30,   TRUE),
 (2, 'DAILY_OUTFIT_GENERATIONS',NULL, TRUE),
 (2, 'ADVANCED_STATS',          NULL, TRUE),
 (2, 'CALENDAR_PLANNER',        NULL, TRUE),
 (3, 'MAX_GARMENTS',            NULL, TRUE),
 (3, 'MONTHLY_AI_ANALYSES',     300,  TRUE),
 (3, 'MONTHLY_SHOP_SCANS',      NULL, TRUE),
 (3, 'MONTHLY_TRY_ONS',         30,   TRUE),
 (3, 'DAILY_OUTFIT_GENERATIONS',NULL, TRUE),
 (3, 'ADVANCED_STATS',          NULL, TRUE),
 (3, 'CALENDAR_PLANNER',        NULL, TRUE);

-- ---------------------------------------------------------------------
-- Interruptores de funcionalidades (estado inicial del MVP)
-- ---------------------------------------------------------------------
INSERT INTO feature_flags (code, description, is_enabled, rollout_percent) VALUES
 ('AI_GARMENT_ANALYSIS', 'Análisis automático de prendas con IA',        TRUE,  100),
 ('BACKGROUND_REMOVAL',  'Recorte automático del fondo de las fotos',    FALSE, 100),
 ('SHOP_MODE',           'Modo tienda',                                  TRUE,  100),
 ('VIRTUAL_TRY_ON',      'Probador virtual con foto real (IA generativa)',FALSE, 0),
 ('WEATHER',             'Outfits según el tiempo',                      FALSE, 100),
 ('GOOGLE_LOGIN',        'Iniciar sesión con Google',                    FALSE, 0),
 ('SUBSCRIPTIONS',       'Planes de pago',                               FALSE, 0);

-- ---------------------------------------------------------------------
-- Textos legales vigentes (v1.0). Redactarlos antes de abrir a usuarios reales.
-- ---------------------------------------------------------------------
INSERT INTO legal_documents (doc_type, version, locale, url, is_current) VALUES
 ('TERMS',          '1.0', 'es-ES', '/legal/terminos',       TRUE),
 ('PRIVACY',        '1.0', 'es-ES', '/legal/privacidad',     TRUE),
 ('COOKIES',        '1.0', 'es-ES', '/legal/cookies',        TRUE),
 ('AI_NOTICE',      '1.0', 'es-ES', '/legal/aviso-ia',       TRUE),
 ('ACCEPTABLE_USE', '1.0', 'es-ES', '/legal/uso-aceptable',  TRUE);
```
