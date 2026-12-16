# tryon-service · probador virtual (prototipo)

Servicio local que viste la foto de una persona con la foto de una prenda. Lo usa el backend
(`/api/v1/tryon`) y la pantalla **Probador** de la app. Es un **prototipo de desarrollo**: escucha solo en
`127.0.0.1` y no tiene autenticación propia.

## Piezas y licencias

| Pieza | Licencia | Uso comercial |
|---|---|---|
| [FASHN VTON v1.5](https://github.com/fashn-AI/fashn-vton-1.5) (código y pesos) | Apache-2.0 | Sí |
| DWPose / YOLOX (detección de la postura, los descarga FASHN) | Apache-2.0 | Sí |
| FASHN Human Parser (los descarga FASHN) | **pendiente de revisar** | ? |
| [rembg](https://github.com/danielgatis/rembg) + modelo `isnet-general-use` (quitar el fondo a las prendas) | MIT + Apache-2.0 | Sí |
| [pymatting](https://github.com/pymatting/pymatting) (limpiar el color del borde del recorte; viene con rembg) | MIT | Sí |
| [SDXL base 1.0](https://huggingface.co/stabilityai/stable-diffusion-xl-base-1.0) (genera los modelos) | CreativeML Open RAIL++-M | Sí, con sus restricciones de uso |

Los modelos de `models/` son **personas ficticias** generadas por IA con `gen_models.py`: no son fotos de nadie.

## Arranque

Necesita una GPU NVIDIA (unos 3 GB de VRAM; en un portátil con RTX 4060 tarda ~35 s por prenda con 20 pasos).
Quitar el fondo tarda 1-3 s por foto; su modelo (~170 MB) se descarga solo la primera vez.

**Importante:** instala `onnxruntime-gpu` en una versión para CUDA 12 (la 1.23.2), la misma CUDA que trae PyTorch
cu128. Con la 1.24 o posterior (CUDA 13) la detección de postura y el recorte van por CPU y cada prenda tarda
~15 s más.

```bash
git clone https://github.com/fashn-AI/fashn-vton-1.5.git fashn-vton
cd fashn-vton
python -m venv .venv
.venv/Scripts/python -m pip install torch torchvision --index-url https://download.pytorch.org/whl/cu128
.venv/Scripts/python -m pip install -e . fastapi uvicorn python-multipart rembg "onnxruntime-gpu==1.23.2"
.venv/Scripts/python scripts/download_weights.py --weights-dir ./weights

# desde la carpeta tryon-service de Outfitario:
<ruta>/fashn-vton/.venv/Scripts/python server.py --weights <ruta>/fashn-vton/weights --models ./models \
    --cutout-models <ruta>/fashn-vton/weights/rembg
```

El backend lo busca en `TRYON_URL` (por defecto `http://127.0.0.1:8090`).

## Endpoints

- `GET /models`: modelos disponibles (`models/models.json`).
- `GET /models/{id}/image`: foto del modelo.
- `GET /progress`: paso de difusión de la generación en curso (`busy`, `step`, `total`), para la barra de progreso.
- `POST /tryon` (multipart): `garment`, `category` (`tops` | `bottoms` | `one-pieces`), `photo_type`
  (`auto`, por defecto: mira si la prenda la lleva puesta una persona | `model` | `flat-lay`), `steps` (20),
  `guidance` (1.5; más alto no copia mejor la prenda y oscurece los colores), `seed` y la persona: `model_id` o `person` (imagen, para encadenar prendas).
  Devuelve un PNG.
- `POST /cutout` (multipart): `image`. Devuelve la prenda sin fondo (PNG transparente, recortado a la prenda);
  422 si no distingue ninguna prenda. El backend lo usa al subir cada foto (`CUTOUT_ENABLED`, por defecto `true`).
  El color del borde se limpia con pymatting (`cutout_utils.py`) para que no queden restos del fondo de la foto;
  se comprueba con `python test_cutout_utils.py` (prendas claras, oscuras y de color sobre fondos blanco, gris, negro
  y de color).

## Generar más modelos

```bash
<venv con diffusers>/python gen_models.py salida 3   # 3 variantes por modelo; se eligen a mano las buenas
```
