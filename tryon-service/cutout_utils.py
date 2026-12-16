"""Recorte de prendas con bordes limpios, sea cual sea el fondo de la foto.

rembg, por defecto, mezcla los píxeles semitransparentes del borde con negro (Image.composite contra un fondo vacío),
y además esos píxeles conservan parte del color del fondo original. Sobre el gris del armario se veía como un aro oscuro
(o claro, si el fondo era blanco) alrededor de la prenda. Aquí se pide a rembg solo la máscara y el color de la prenda
en el borde se estima a partir de la foto original con pymatting (estimate_foreground_ml), que separa lo que es prenda de
lo que es fondo en cada píxel: funciona igual con fondo blanco, gris, de color o con una sábana arrugada.
"""
import numpy as np
from PIL import Image
from pymatting import estimate_foreground_ml

# Por debajo de esto la máscara se considera fondo puro (quita el «polvo» semitransparente lejos de la prenda).
ALPHA_FLOOR = 8


def clean_cutout(img: Image.Image, mask: Image.Image, box: tuple[int, int, int, int]) -> Image.Image:
    """Devuelve la prenda recortada a `box` en RGBA, con el color del borde sin restos del fondo."""
    rgb = np.asarray(img.crop(box).convert('RGB'), dtype=np.float64) / 255.0
    alpha = np.asarray(mask.crop(box).convert('L'), dtype=np.float64)
    alpha[alpha < ALPHA_FLOOR] = 0
    alpha /= 255.0
    fg = estimate_foreground_ml(rgb, alpha)
    out = np.dstack([np.clip(fg, 0, 1), alpha])
    return Image.fromarray(np.round(out * 255).astype(np.uint8), 'RGBA')
