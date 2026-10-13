import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { RouterLink } from '@angular/router';

interface LegalSection {
  heading: string;
  paragraphs: string[];
}

interface LegalDoc {
  title: string;
  sections: LegalSection[];
}

/**
 * Textos legales v1.0 (los consentimientos guardan la versión aceptada en legal_documents).
 * Son el borrador de un proyecto académico: antes de abrir a usuarios reales los debe revisar un profesional.
 */
const DOCS: Record<string, LegalDoc> = {
  terminos: {
    title: 'Términos de uso',
    sections: [
      { heading: 'Qué es Outfitario', paragraphs: [
        'Outfitario es una aplicación para digitalizar tu armario con fotos, recibir propuestas de outfits y valorar posibles compras. Las recomendaciones son sugerencias de estilo orientativas, no un asesoramiento profesional.',
      ] },
      { heading: 'Quién puede usarla', paragraphs: [
        'Solo personas mayores de 18 años. Al registrarte declaras que tu fecha de nacimiento es real.',
      ] },
      { heading: 'Tu cuenta', paragraphs: [
        'Eres responsable de mantener tu contraseña en secreto. Si sospechas que alguien la conoce, cámbiala desde tu perfil: se cerrarán todas tus sesiones.',
      ] },
      { heading: 'Contenido que subes', paragraphs: [
        'Las fotos siguen siendo tuyas. Nos das permiso solo para guardarlas y procesarlas con el fin de prestarte el servicio.',
        'Sube únicamente fotos de prendas. No subas fotos de otras personas sin su permiso ni contenido ilegal u ofensivo.',
      ] },
      { heading: 'Baja', paragraphs: [
        'Puedes dejar de usar Outfitario cuando quieras y pedir que borremos tu cuenta y todas tus fotos.',
      ] },
    ],
  },
  privacidad: {
    title: 'Política de privacidad',
    sections: [
      { heading: 'Responsable', paragraphs: [
        'Outfitario (proyecto académico). Contacto para cualquier asunto de privacidad: privacidad@outfitario.example.',
      ] },
      { heading: 'Qué datos tratamos y para qué', paragraphs: [
        'Cuenta: email, nombre y contraseña cifrada (BCrypt), para identificarte. Fecha de nacimiento, solo para comprobar que eres mayor de edad.',
        'Armario: fotos de tus prendas y sus características, para mostrarte tu armario y proponerte outfits. Al subir una foto se eliminan sus metadatos (modelo del móvil, fecha y ubicación GPS).',
        'Valoraciones de outfits: solo si lo autorizas, para aprender tus gustos.',
      ] },
      { heading: 'Base legal', paragraphs: [
        'La ejecución del servicio que solicitas (cuenta y armario) y tu consentimiento para lo opcional (aprendizaje de gustos, análisis con IA y emails informativos), que puedes retirar en cualquier momento desde tu perfil.',
      ] },
      { heading: 'Dónde se guardan', paragraphs: [
        'En servidores situados en la Unión Europea. Las fotos están en un almacenamiento privado y solo se muestran con enlaces firmados que caducan.',
      ] },
      { heading: 'Cuánto tiempo', paragraphs: [
        'Mientras tengas la cuenta. Las fotos sin terminar de revisar se borran a los 7 días y los escaneos de tienda a los 30 días.',
      ] },
      { heading: 'Tus derechos', paragraphs: [
        'Puedes acceder, rectificar, suprimir, limitar u oponerte al tratamiento de tus datos y pedir su portabilidad escribiendo al contacto anterior. También puedes reclamar ante la Agencia Española de Protección de Datos (aepd.es).',
      ] },
    ],
  },
  cookies: {
    title: 'Política de cookies',
    sections: [
      { heading: 'Qué usamos', paragraphs: [
        'Una única cookie técnica, «outfitario_rt», necesaria para mantener tu sesión iniciada. Es HttpOnly (el código de la página no puede leerla), solo viaja por conexión segura y nunca se envía a otras webs.',
        'No usamos cookies de publicidad ni de analítica de terceros, por eso no te pedimos que aceptes cookies.',
      ] },
    ],
  },
  'aviso-ia': {
    title: 'Aviso sobre el uso de inteligencia artificial',
    sections: [
      { heading: 'Qué hace la IA', paragraphs: [
        'Si lo activas, la foto de una prenda se envía a un servicio de IA de visión para sugerir su tipo, colores, estampado, tejido y estilo. Tú revisas y confirmas siempre esos datos antes de guardarlos.',
        'Sin este permiso, los colores se detectan dentro de nuestro propio servidor y el resto de datos los eliges tú.',
      ] },
      { heading: 'Límites', paragraphs: [
        'Se analiza solo la prenda. La IA tiene instrucciones de no describir a las personas ni deducir nada sobre ellas.',
        'Las sugerencias pueden equivocarse: son una ayuda, no una decisión automática.',
        'Puedes retirar este permiso en cualquier momento desde tu perfil.',
      ] },
    ],
  },
};

@Component({
  selector: 'app-legal-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink],
  template: `
    <main class="legal">
      <a class="logo" routerLink="/">Outfit<span>ario</span></a>
      @if (content(); as d) {
        <h1>{{ d.title }}</h1>
        <p class="version">Versión 1.0 · Borrador de un proyecto académico</p>
        @for (s of d.sections; track s.heading) {
          <h2>{{ s.heading }}</h2>
          @for (p of s.paragraphs; track $index) { <p>{{ p }}</p> }
        }
      } @else {
        <h1>Documento no encontrado</h1>
      }
      <nav aria-label="Textos legales">
        <a routerLink="/legal/terminos">Términos</a> ·
        <a routerLink="/legal/privacidad">Privacidad</a> ·
        <a routerLink="/legal/cookies">Cookies</a> ·
        <a routerLink="/legal/aviso-ia">Aviso de IA</a>
      </nav>
    </main>
  `,
  styles: `
    .legal { max-width: 720px; margin: 0 auto; padding: 24px 16px 48px; }
    h1 { margin: 24px 0 4px; font-size: 28px; }
    h2 { margin: 28px 0 8px; font-size: 18px; }
    p { margin: 0 0 10px; }
    .version { color: var(--c-text-2); font-size: 14px; }
    nav { margin-top: 40px; padding-top: 16px; border-top: 1px solid var(--c-border); font-size: 14px; }
  `,
})
export class LegalPage {
  /** Parámetro :doc de la ruta (terminos, privacidad, cookies, aviso-ia). */
  readonly doc = input.required<string>();
  readonly content = computed(() => DOCS[this.doc()] ?? null);
}
