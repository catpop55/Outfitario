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
