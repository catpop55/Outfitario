"""
Servicio del probador virtual de Outfitario (PROTOTIPO, solo para desarrollo).

Viste la foto de una persona con la foto de una prenda usando FASHN VTON v1.5 (Apache-2.0, código y pesos:
https://github.com/fashn-AI/fashn-vton-1.5). Solo lo llama el backend: escucha en 127.0.0.1 y no tiene
autenticación propia.

También quita el fondo a las fotos de las prendas (/cutout) con ISNet (rembg, MIT; modelo isnet-general-use,
Apache-2.0). Va por la GPU si onnxruntime-gpu encuentra CUDA y si no, por CPU (en el portátil, 1-3 s por foto).

onnxruntime-gpu debe ser una versión para CUDA 12 (p. ej. 1.23.2), la misma que trae PyTorch cu128: así la detección
de postura de FASHN (DWPose) y el recorte van por la GPU. Con la 1.24 o posterior (CUDA 13) van por CPU y cada
prenda tarda ~15 s más.

Las personas son modelos ficticios generados por IA (carpeta MODELS_DIR, ver gen_models.py): todavía no se usan
fotos de usuarios.

Arranque (con el entorno donde está instalado fashn_vton):
    python server.py --weights C:/ruta/fashn-vton-1.5/weights --models ./models [--cutout-models C:/ruta/rembg]
"""
import argparse
import io
import json
import os
import threading
import time

import numpy as np
import uvicorn
from fastapi import FastAPI, File, Form, HTTPException, UploadFile
from fastapi.responses import FileResponse, Response
from PIL import Image

parser = argparse.ArgumentParser()
parser.add_argument('--weights', required=True, help='carpeta de pesos de FASHN VTON')
parser.add_argument('--models', default=os.path.join(os.path.dirname(__file__), 'models'), help='fotos de los modelos')
parser.add_argument('--port', type=int, default=8090)
parser.add_argument('--cutout-models', help='carpeta donde rembg guarda sus modelos (por defecto ~/.u2net)')
args = parser.parse_args()
if args.cutout_models:
    os.environ['U2NET_HOME'] = args.cutout_models

import fashn_vton.pipeline as fashn_pipeline  # noqa: E402  (tarda: se importa tras validar los argumentos)
from fashn_vton import TryOnPipeline  # noqa: E402
from rembg import new_session, remove  # noqa: E402
from cutout_utils import clean_cutout  # noqa: E402

pipe = TryOnPipeline(weights_dir=args.weights)
gpu = threading.Lock()  # una sola generación a la vez: la GPU no da para más
cutout_session = new_session('isnet-general-use', providers=['CUDAExecutionProvider', 'CPUExecutionProvider'])
cutout_lock = threading.Lock()
CUTOUT_MARGIN = 0.04  # margen alrededor de la prenda recortada (fracción del lado mayor)

# Progreso de la generación en curso (solo hay una a la vez: la GPU está bajo el candado). FASHN no tiene
# callback de progreso, pero recorre los pasos de difusión con tqdm: se envuelve para contarlos.
progress = {'busy': False, 'step': 0, 'total': 0}
_tqdm = fashn_pipeline.tqdm


def _tracked_tqdm(iterable=None, *a, **kw):
    progress.update(step=0, total=kw.get('total') or 0)
    for item in _tqdm(iterable, *a, **kw):
        yield item
        progress['step'] += 1


fashn_pipeline.tqdm = _tracked_tqdm
app = FastAPI(title='Outfitario try-on (prototipo)')

CATEGORIES = {'tops', 'bottoms', 'one-pieces'}
PHOTO_TYPES = {'model', 'flat-lay', 'auto'}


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


def detect_photo_type(img: Image.Image) -> str:
    """
    'model' si en la foto de la prenda la lleva puesta una persona, 'flat-lay' si es la prenda sola (en plano,
    colgada o recortada). Usa el mismo detector de postura de FASHN (DWPose): con una persona ve la cara y casi todo
    el cuerpo; con una prenda sola, como mucho unos pocos puntos sueltos (la silueta de una camiseta engaña al
    detector de personas, por eso no basta con él).

    Importa acertar: en modo 'model' FASHN busca la prenda sobre un cuerpo y, si no lo hay, se la inventa (p. ej. un
    polo de manga corta salía como chaqueta de manga larga). Medido el 14/12/2026: personas, cara >= 0.94 y 17-18
    puntos; prendas, cara <= 0.33 y <= 9 puntos.
    """
    small = img.copy()
    small.thumbnail((1024, 1024))
    _, scores = pipe.pose_model.pose_estimation(np.array(small)[..., ::-1].copy())
    if len(scores) == 0:
        return 'flat-lay'
    body = scores[:, :18].max(axis=0)  # puntos del cuerpo (formato OpenPose); 0 nariz, 14-15 ojos
    face = max(body[0], body[14], body[15])
    return 'model' if face > 0.6 and (body > 0.5).sum() >= 12 else 'flat-lay'


@app.get('/health')
def health():
    return {'status': 'ok'}


@app.get('/progress')
def get_progress():
    """Paso de difusión de la generación en curso (para la barra de progreso del probador)."""
    return dict(progress)


@app.get('/models')
def models():
    return [{k: m[k] for k in ('id', 'name', 'description')} for m in load_models()]


@app.get('/models/{model_id}/image')
def model_image(model_id: str):
    return FileResponse(model_file(model_id), media_type='image/png')


@app.post('/tryon')
def tryon(garment: UploadFile = File(...), category: str = Form(...), photo_type: str = Form('auto'),
          model_id: str | None = Form(None), person: UploadFile | None = File(None), seed: int = Form(42),
          steps: int = Form(20), guidance: float = Form(1.5)):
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
        if photo_type == 'auto':
            photo_type = detect_photo_type(garment_img)
        progress.update(busy=True, step=0, total=0)
        try:
            result = pipe(person_image=person_img, garment_image=garment_img, category=category,
                          garment_photo_type=photo_type, seed=seed, num_timesteps=max(10, min(steps, 50)),
                          guidance_scale=max(1.0, min(guidance, 5.0)))
        finally:
            progress['busy'] = False
        took = time.time() - t0
    out = io.BytesIO()
    result.images[0].save(out, format='PNG')
    return Response(out.getvalue(), media_type='image/png',
                    headers={'X-Generation-Seconds': f'{took:.1f}', 'X-Photo-Type': photo_type})


@app.post('/cutout')
def cutout(image: UploadFile = File(...)):
    """Quita el fondo a la foto de una prenda. Devuelve un PNG con transparencia, recortado a la prenda."""
    try:
        img = Image.open(io.BytesIO(image.file.read())).convert('RGB')
    except Exception:
        raise HTTPException(400, 'Imagen no válida')
    with cutout_lock:
        t0 = time.time()
        # Solo la máscara: el color del borde se calcula aparte (clean_cutout) para que no queden restos del fondo
        mask = remove(img, session=cutout_session, only_mask=True)
    box = mask.point(lambda a: 255 if a > 16 else 0).getbbox()
    if box is None or (box[2] - box[0]) * (box[3] - box[1]) < 0.02 * img.width * img.height:
        raise HTTPException(422, 'No se distingue ninguna prenda')
    m = int(max(box[2] - box[0], box[3] - box[1]) * CUTOUT_MARGIN)
    box = (max(0, box[0] - m), max(0, box[1] - m), min(img.width, box[2] + m), min(img.height, box[3] + m))
    result = clean_cutout(img, mask, box)
    took = time.time() - t0
    out = io.BytesIO()
    result.save(out, format='PNG', optimize=True)
    return Response(out.getvalue(), media_type='image/png', headers={'X-Generation-Seconds': f'{took:.1f}'})


if __name__ == '__main__':
    uvicorn.run(app, host='127.0.0.1', port=args.port)
