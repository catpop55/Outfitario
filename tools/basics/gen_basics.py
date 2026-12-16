"""Genera la foto de producto de cada básico de «¿Qué me falta?» (essential_items de V2__seed_catalogs.sql).

Son fotos fotorrealistas generadas con SDXL base 1.0 (licencia CreativeML Open RAIL++-M: permite uso comercial), no
fotos de prendas reales de ninguna marca. Después se les quita el fondo (rembg + ISNet) y se colocan centradas sobre el
mismo gris claro que las prendas recortadas del armario (#F3F2F5), en JPG de 400x400.

Uso (con el venv del probador, que ya tiene diffusers, torch y rembg):
  python gen_basics.py <carpeta_borradores> <carpeta_final> [variantes] [--only CODE,CODE]
  1) genera <variantes> versiones de cada básico en <carpeta_borradores> (no repite las que ya existan);
  2) se eligen a ojo con la hoja de contactos (contact.jpg) y se anotan en elegidas.txt («CODE n» por línea;
     sin anotar se usa la 0);
  3) python gen_basics.py <borradores> <final> --finish  recorta y guarda frontend/public/basics/<CODE>.jpg
Necesita la GPU libre (para el servicio del probador antes: ocupa ~6 GB).
"""
import os
import sys

BG = (243, 242, 245)

# Qué es cada básico, en inglés para SDXL. «ghost» = foto de producto tipo maniquí invisible; «pair» = calzado.
BASICS = {
    'WHITE_TSHIRT': 'a plain white crew neck short sleeve cotton t-shirt',
    'BLACK_TSHIRT': 'a plain black crew neck short sleeve cotton t-shirt',
    'BRETON_TOP': 'a white long sleeve breton top with thin navy horizontal stripes, boat neck',
    'WHITE_SHIRT': 'a crisp white long sleeve button-down dress shirt with collar',
    'LIGHT_BLUE_SHIRT': 'a light blue long sleeve oxford button-down shirt with collar',
    'NAVY_POLO': 'a navy blue short sleeve pique polo shirt with collar and three buttons',
    'SILK_BLOUSE': 'an off-white silk blouse with long sleeves',
    'GREY_SWEATER': 'a heather grey crew neck knit wool sweater',
    'NAVY_SWEATER': 'a navy blue crew neck knit wool sweater',
    'NEUTRAL_CARDIGAN': 'a beige button-up knit cardigan with long sleeves',
    'DARK_JEANS': 'a pair of dark indigo blue straight leg denim jeans',
    'BEIGE_CHINOS': 'a pair of beige cotton chino trousers',
    'BLACK_TROUSERS': 'a pair of black tailored dress trousers',
    'GREY_TROUSERS': 'a pair of grey tailored wool dress trousers',
    'BLACK_MIDI_SKIRT': 'a black midi a-line skirt',
    'LITTLE_BLACK_DRESS': 'a little black cocktail dress, sleeveless, knee length',
    'NAVY_BLAZER': 'a navy blue single breasted blazer jacket',
    'DENIM_JACKET': 'a classic mid blue denim trucker jacket',
    'BLACK_LEATHER_JACKET': 'a black leather biker jacket with zips',
    'BEIGE_TRENCH': 'a beige double breasted trench coat with belt',
    'CAMEL_COAT': 'a camel colored long wool overcoat',
    'WHITE_SNEAKERS': 'a pair of minimalist white leather low-top sneakers',
    'BROWN_CHELSEA_BOOTS': 'a pair of brown suede chelsea boots',
    'BLACK_ANKLE_BOOTS': 'a pair of black leather ankle boots with a low block heel',
    'BLACK_LOAFERS': 'a pair of black leather penny loafers',
    'BROWN_OXFORDS': 'a pair of brown leather oxford dress shoes',
    'NUDE_HEELS': 'a pair of nude beige pointed toe high heel pumps',
    'BLACK_BALLET_FLATS': 'a pair of black leather ballet flats',
    'NEUTRAL_HANDBAG': 'a camel brown structured leather handbag with top handles',
    'BROWN_BELT': 'a brown leather belt with a silver buckle, coiled',
    'BLACK_BELT': 'a black leather belt with a silver buckle, coiled',
}

# Pantalones y faldas: sin esto SDXL tiende a hacer un primer plano de la tela.
FULL_LENGTH = ('DARK_JEANS', 'BEIGE_CHINOS', 'BLACK_TROUSERS', 'GREY_TROUSERS', 'BLACK_MIDI_SKIRT')
FULL_LENGTH_HINT = ', full length laid flat, front view, entire garment from waistband to hem, zoomed out'

# Los que con la plantilla general salían en primer plano, con persona o grises: foto cenital (flat lay) o color forzado.
FLAT_LAY = ('professional e-commerce flat lay photo taken from directly above of {what}, laid flat on a plain light grey '
            'surface, the whole garment fully inside the frame with empty space around it, zoomed out, soft even '
            'studio lighting, photorealistic')
OVERRIDES = {
    'DARK_JEANS': FLAT_LAY.format(what='a pair of dark indigo blue straight leg denim jeans, both legs fully visible'),
    'BEIGE_CHINOS': FLAT_LAY.format(what='a pair of beige cotton chino trousers, both legs fully visible'),
    'GREY_TROUSERS': FLAT_LAY.format(what='a pair of mid grey tailored wool dress trousers, both legs fully visible'),
    'WHITE_SHIRT': FLAT_LAY.format(what='a crisp white long sleeve button-down dress shirt, buttoned, neatly folded'),
    'BEIGE_TRENCH': FLAT_LAY.format(what='a beige double breasted trench coat with belt, sleeves spread out'),
    'BLACK_TSHIRT': FLAT_LAY.format(what='a plain jet black crew neck short sleeve cotton t-shirt, deep black fabric'),
    'LITTLE_BLACK_DRESS': FLAT_LAY.format(what='a jet black sleeveless knee length cocktail dress, deep black fabric'),
}

PROMPT = ('professional e-commerce product photo of {what}, single item, centered, whole item visible with generous '
          'empty margin around it, '
          'invisible ghost mannequin style, plain light grey seamless background, soft even studio lighting, '
          'sharp focus, high detail fabric texture, photorealistic')
NEGATIVE = ('close-up, macro, detail shot, person, model, face, hands, body, mannequin head, multiple items, cropped, cut off, text, logo, brand, '
            'watermark, label, tag, hanger, busy background, blurry, deformed, cartoon, illustration, 3d render')


def generate(drafts, variants, only):
    import torch
    from diffusers import StableDiffusionXLPipeline
    pipe = StableDiffusionXLPipeline.from_pretrained(
        'stabilityai/stable-diffusion-xl-base-1.0', dtype=torch.float16, variant='fp16', use_safetensors=True)
    pipe.enable_model_cpu_offload()  # cabe en 8 GB de VRAM
    os.makedirs(drafts, exist_ok=True)
    for code, what in BASICS.items():
        if only and code not in only:
            continue
        for v in range(variants):
            path = os.path.join(drafts, f'{code}_{v}.png')
            if os.path.exists(path):
                continue
            g = torch.Generator('cpu').manual_seed(4000 + v * 31 + sum(map(ord, code)) % 997)
            prompt = OVERRIDES.get(code) if v >= 2 else None  # las variantes 0 y 1 se hicieron con la plantilla general
            prompt = prompt or PROMPT.format(what=what + (FULL_LENGTH_HINT if code in FULL_LENGTH else ''))
            img = pipe(prompt, negative_prompt=NEGATIVE, width=1024, height=1024,
                       num_inference_steps=30, guidance_scale=6.5, generator=g).images[0]
            img.save(path)
            print('ok', path, flush=True)


def contact(drafts, variants):
    from PIL import Image, ImageDraw
    codes = list(BASICS)
    cell = 200
    sheet = Image.new('RGB', (cell * variants + 220, cell * len(codes)), 'white')
    d = ImageDraw.Draw(sheet)
    for r, code in enumerate(codes):
        d.text((6, r * cell + cell // 2), code, fill='black')
        for v in range(variants):
            p = os.path.join(drafts, f'{code}_{v}.png')
            if os.path.exists(p):
                sheet.paste(Image.open(p).convert('RGB').resize((cell, cell)), (220 + v * cell, r * cell))
                d.text((224 + v * cell, r * cell + 4), str(v), fill='red')
    sheet.save(os.path.join(drafts, 'contact.jpg'), quality=80)


def finish(drafts, final):
    from PIL import Image
    from rembg import new_session, remove
    chosen = {}
    picks = os.path.join(drafts, 'elegidas.txt')
    if os.path.exists(picks):
        for line in open(picks, encoding='utf-8'):
            parts = line.split()
            if len(parts) == 2:
                chosen[parts[0]] = parts[1]
    session = new_session('isnet-general-use')
    os.makedirs(final, exist_ok=True)
    for code in BASICS:
        src = os.path.join(drafts, f'{code}_{chosen.get(code, "0")}.png')
        cut = remove(Image.open(src).convert('RGB'), session=session)
        alpha = cut.getchannel('A').point(lambda a: 255 if a > 16 else 0)
        cut = cut.crop(alpha.getbbox())
        side = int(max(cut.size) / 0.86)  # la prenda ocupa el 86 % del cuadro, como en el armario
        canvas = Image.new('RGB', (side, side), BG)
        canvas.paste(cut, ((side - cut.width) // 2, (side - cut.height) // 2), cut)
        canvas.resize((400, 400), Image.LANCZOS).save(os.path.join(final, f'{code}.jpg'), quality=85, optimize=True)
        print('ok', code, flush=True)


if __name__ == '__main__':
    argv = sys.argv[1:]
    only = None
    if '--only' in argv:
        i = argv.index('--only')
        only = set(argv[i + 1].split(','))
        del argv[i:i + 2]
    args = [a for a in argv if not a.startswith('--')]
    drafts, final = args[0], args[1]
    variants = int(args[2]) if len(args) > 2 else 2
    if '--finish' in sys.argv:
        finish(drafts, final)
    else:
        generate(drafts, variants, only)
        contact(drafts, variants)
