"""Comprueba que clean_cutout deja el borde de la prenda con su color, sea cual sea el fondo de la foto.

Sin dependencias de test: python test_cutout_utils.py (con el venv del servicio). Termina con error si algo falla.
"""
import numpy as np
from PIL import Image

from cutout_utils import clean_cutout

SIZE = 120


def synthetic(garment_rgb, background_rgb):
    """Un círculo de «prenda» con el borde suave (como la máscara de rembg) sobre un fondo liso."""
    yy, xx = np.mgrid[0:SIZE, 0:SIZE]
    dist = np.hypot(xx - SIZE / 2, yy - SIZE / 2)
    alpha = np.clip((40 - dist) / 8 + 0.5, 0, 1)            # rampa de 8 px en el borde
    fg = np.array(garment_rgb, dtype=np.float64)
    bg = np.array(background_rgb, dtype=np.float64)
    photo = alpha[..., None] * fg + (1 - alpha[..., None]) * bg
    img = Image.fromarray(np.round(photo).astype(np.uint8), 'RGB')
    mask = Image.fromarray(np.round(alpha * 255).astype(np.uint8), 'L')
    return img, mask, alpha


def check(garment_rgb, background_rgb):
    img, mask, alpha = synthetic(garment_rgb, background_rgb)
    out = np.asarray(clean_cutout(img, mask, (0, 0, SIZE, SIZE))).astype(np.float64)
    edge = (alpha > 0.15) & (alpha < 0.85)
    error = np.abs(out[edge][:, :3] - np.array(garment_rgb)).mean()
    # Antes (rembg mezclando con negro) el borde se desviaba entre 29 y 149 niveles según prenda y fondo
    assert error < 12, f'prenda {garment_rgb} sobre fondo {background_rgb}: el borde se desvía {error:.1f} niveles'
    assert np.allclose(out[..., 3], np.round(np.where(alpha * 255 < 8, 0, alpha * 255))), 'la transparencia cambia'
    print(f'ok  prenda {garment_rgb} sobre {background_rgb}: desviación media del borde {error:.1f}')


if __name__ == '__main__':
    for garment in [(250, 250, 250), (20, 30, 60), (200, 40, 40)]:
        for background in [(255, 255, 255), (150, 145, 140), (0, 0, 0), (40, 160, 60)]:
            check(garment, background)
