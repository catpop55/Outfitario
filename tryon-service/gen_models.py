"""Genera fotos de modelos ficticios (personas que no existen) para el probador de pruebas de Outfitario.

SDXL base 1.0 (licencia CreativeML Open RAIL++-M: permite uso comercial). Fondo de estudio liso, de pie, de frente,
cuerpo entero y ropa básica ajustada (camiseta blanca y vaqueros), que es lo que mejor sustituye el probador.
Uso: python gen_models.py [carpeta_salida] [variantes_por_modelo]
"""
import os
import sys

import torch
from diffusers import StableDiffusionXLPipeline

OUT = sys.argv[1] if len(sys.argv) > 1 else 'models_out'
VARIANTS = int(sys.argv[2]) if len(sys.argv) > 2 else 3
os.makedirs(OUT, exist_ok=True)

MODELS = {
    'lucia': 'a slim young woman in her twenties, light skin, long straight brown hair',
    'amara': 'a curvy woman in her thirties, dark brown skin, short natural curly black hair',
    'mei': 'a petite young woman, east asian, black hair in a low bun',
    'carlos': 'an average build man in his thirties, olive skin, short dark hair, light stubble',
    'david': 'a tall athletic man in his twenties, black skin, short buzz cut hair',
    'jorge': 'a heavyset man in his forties, light skin, short grey hair',
}

PROMPT = ('full body studio photo of {who}, standing straight facing the camera, arms relaxed at the sides, '
          'wearing a plain fitted white crew neck t-shirt, slim blue jeans and white sneakers, neutral expression, '
          'plain light grey seamless studio background, soft even lighting, sharp focus, photorealistic, 85mm, '
          'entire body visible from head to feet')
NEGATIVE = ('cropped, cut off feet, cut off head, close-up, sitting, crossed arms, hands in pockets, jacket, '
            'pattern, logo, text, watermark, blurry, deformed, extra limbs, bad hands, cartoon, illustration, nsfw')

pipe = StableDiffusionXLPipeline.from_pretrained(
    'stabilityai/stable-diffusion-xl-base-1.0', dtype=torch.float16, variant='fp16', use_safetensors=True)
pipe.enable_model_cpu_offload()  # cabe en 8 GB de VRAM
pipe.vae.enable_tiling()

for name, who in MODELS.items():
    for v in range(VARIANTS):
        path = os.path.join(OUT, f'{name}_{v}.png')
        if os.path.exists(path):
            continue
        g = torch.Generator('cpu').manual_seed(1000 + v * 17 + sum(map(ord, name)) % 997)
        img = pipe(PROMPT.format(who=who), negative_prompt=NEGATIVE, width=768, height=1344,
                   num_inference_steps=35, guidance_scale=6.0, generator=g).images[0]
        img.save(path)
        print('ok', path, flush=True)
