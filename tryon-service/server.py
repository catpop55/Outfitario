"""
Servicio del probador virtual de Outfitario (PROTOTIPO, solo para desarrollo).

Viste la foto de una persona con la foto de una prenda usando FASHN VTON v1.5 (Apache-2.0, código y pesos:
https://github.com/fashn-AI/fashn-vton-1.5). Solo lo llama el backend: escucha en 127.0.0.1 y no tiene
autenticación propia.

Las personas son modelos ficticios generados por IA (carpeta MODELS_DIR, ver gen_models.py): todavía no se usan
fotos de usuarios.

Arranque (con el entorno donde está instalado fashn_vton):
    python server.py --weights C:/ruta/fashn-vton-1.5/weights --models ./models
"""
import argparse
import io
import json
import os
import threading
import time

import uvicorn
from fastapi import FastAPI, File, Form, HTTPException, UploadFile
from fastapi.responses import FileResponse, Response
from PIL import Image

parser = argparse.ArgumentParser()
parser.add_argument('--weights', required=True, help='carpeta de pesos de FASHN VTON')
parser.add_argument('--models', default=os.path.join(os.path.dirname(__file__), 'models'), help='fotos de los modelos')
parser.add_argument('--port', type=int, default=8090)
args = parser.parse_args()

from fashn_vton import TryOnPipeline  # noqa: E402  (tarda: se importa tras validar los argumentos)

pipe = TryOnPipeline(weights_dir=args.weights)
gpu = threading.Lock()  # una sola generación a la vez: la GPU no da para más
app = FastAPI(title='Outfitario try-on (prototipo)')

CATEGORIES = {'tops', 'bottoms', 'one-pieces'}
PHOTO_TYPES = {'model', 'flat-lay'}


def load_models() -> list[dict]:
    """models.json describe cada modelo: id, nombre, descripción y fichero."""
    with open(os.path.join(args.models, 'models.json'), encoding='utf-8') as f:
        return json.load(f)


def model_file(model_id: str) -> str:
    for m in load_models():
        if m['id'] == model_id:
            return os.path.join(args.models, m['file'])
    raise HTTPException(404, 'Modelo desconocido')


def read_image(data: bytes) -> Image.Image:
    img = Image.open(io.BytesIO(data))
    if img.mode in ('RGBA', 'LA', 'P'):
        # Las prendas recortadas traen fondo transparente: se pone blanco (negro confundiría al modelo)
        img = img.convert('RGBA')
        bg = Image.new('RGB', img.size, 'white')
        bg.paste(img, mask=img.split()[3])
        return bg
    return img.convert('RGB')


@app.get('/health')
def health():
    return {'status': 'ok'}


@app.get('/models')
def models():
    return [{k: m[k] for k in ('id', 'name', 'description')} for m in load_models()]


@app.get('/models/{model_id}/image')
def model_image(model_id: str):
    return FileResponse(model_file(model_id), media_type='image/png')


@app.post('/tryon')
def tryon(garment: UploadFile = File(...), category: str = Form(...), photo_type: str = Form('model'),
          model_id: str | None = Form(None), person: UploadFile | None = File(None), seed: int = Form(42),
          steps: int = Form(30)):
    """Persona: un modelo (model_id) o una imagen (person, p. ej. el resultado de la pasada anterior)."""
    if category not in CATEGORIES or photo_type not in PHOTO_TYPES:
        raise HTTPException(400, 'Categoría o tipo de foto no válidos')
    if person is not None:
        person_img = read_image(person.file.read())
    elif model_id:
        person_img = Image.open(model_file(model_id)).convert('RGB')
    else:
        raise HTTPException(400, 'Falta la persona')
    garment_img = read_image(garment.file.read())
    with gpu:
        t0 = time.time()
        result = pipe(person_image=person_img, garment_image=garment_img, category=category,
                      garment_photo_type=photo_type, seed=seed, num_timesteps=max(10, min(steps, 50)))
        took = time.time() - t0
    out = io.BytesIO()
    result.images[0].save(out, format='PNG')
    return Response(out.getvalue(), media_type='image/png', headers={'X-Generation-Seconds': f'{took:.1f}'})


if __name__ == '__main__':
    uvicorn.run(app, host='127.0.0.1', port=args.port)
