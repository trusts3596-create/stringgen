"""生成主动道具图标 + 刷线机方块贴图（基于原版工作台贴图改像素）。"""

import io
import zipfile
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "src/main/resources/assets/stringgen"
VANILLA = Path("D:/mc/.minecraft/versions/26.3-Fabric 0.20.1/26.3-Fabric 0.20.1.jar")

TRANSPARENT = (0, 0, 0, 0)


def _glyph_plus(pixels):
    white = (250, 255, 248, 255)
    for y in range(6, 10):
        pixels[8, y] = white
    for x in range(6, 10):
        pixels[x, 8] = white


def _glyph_sparkle(pixels):
    white = (252, 248, 255, 255)
    for x, y in ((8, 4), (8, 5), (8, 6), (8, 7), (8, 8), (8, 9), (8, 10)):
        pixels[x, y] = white
    for x, y in ((4, 8), (5, 8), (6, 8), (7, 8), (9, 8), (10, 8), (11, 8)):
        pixels[x, y] = white
    for x, y in ((6, 6), (6, 7), (7, 6)):
        pixels[x, y] = (255, 255, 255, 200)


def _glyph_arrow(pixels):
    white = (245, 250, 255, 255)
    for y in range(5, 11):
        pixels[8, y] = white
    for i in range(3):
        pixels[8 - i, 5 + i] = white
        pixels[8 + i, 5 + i] = white


def _glyph_ring(pixels):
    white = (240, 255, 252, 255)
    cx, cy = 7.5, 7.5
    for y in range(4, 12):
        for x in range(4, 12):
            d = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5
            if 2.0 <= d <= 3.0:
                pixels[x, y] = white


def charm_icon(core, dark, glyph):
    image = Image.new("RGBA", (16, 16), TRANSPARENT)
    pixels = image.load()
    gold_light = (255, 224, 130, 255)
    gold = (230, 176, 60, 255)
    gold_dark = (150, 104, 24, 255)

    cx, cy = 7.5, 7.5
    for y in range(16):
        for x in range(16):
            d = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5
            if d <= 3.6:
                pixels[x, y] = core
            elif d <= 4.4:
                pixels[x, y] = dark
            elif d <= 5.6:
                pixels[x, y] = gold_light if (x - y) % 4 == 0 else gold
            elif d <= 6.6:
                pixels[x, y] = gold_dark if (x + y) % 3 == 0 else gold

    for x, y in ((2, 3), (13, 4), (12, 12), (3, 11)):
        pixels[x, y] = (255, 255, 255, 235)

    glyph(pixels)
    return image


def _glyph_flame(pixels):
    white = (255, 240, 210, 255)
    yellow = (255, 214, 90, 255)
    for y in range(4, 12):
        for x in range(5, 11):
            pixels[x, y] = yellow
    for y in range(5, 12):
        for x in range(6, 10):
            pixels[x, y] = white
    pixels[8, 3] = yellow
    pixels[8, 4] = yellow
    pixels[7, 12] = yellow


def _glyph_snowflake(pixels):
    white = (240, 252, 255, 255)
    for y in range(4, 12):
        pixels[8, y] = white
    for x in range(4, 12):
        pixels[x, 8] = white
    for x, y in ((5, 5), (6, 6), (10, 5), (9, 6), (5, 10), (6, 9), (10, 10), (9, 9)):
        pixels[x, y] = white


def _glyph_hammer(pixels):
    white = (255, 250, 240, 255)
    for x in range(5, 11):
        for y in range(4, 6):
            pixels[x, y] = white
    for y in range(6, 12):
        pixels[8, y] = white
    pixels[7, 9] = white


def _glyph_shield(pixels):
    white = (246, 250, 255, 255)
    rows = {5: (6, 7, 9, 10), 6: (5, 10), 7: (5, 10), 8: (6, 9), 9: (7, 8)}
    for y, spec in rows.items():
        if len(spec) == 4:
            for x in list(range(spec[0], spec[1] + 1)) + list(range(spec[2], spec[3] + 1)):
                pixels[x, y] = white
        else:
            for x in range(spec[0], spec[1] + 1):
                pixels[x, y] = white
    pixels[8, 10] = white


ACTIVE_ITEMS = {
    "healing_charm": ((92, 196, 108, 255), (34, 108, 56, 255), _glyph_plus),
    "purge_charm": ((150, 108, 208, 255), (72, 44, 120, 255), _glyph_sparkle),
    "recall_charm": ((86, 140, 214, 255), (36, 70, 130, 255), _glyph_arrow),
    "resonance_charm": ((72, 188, 178, 255), (26, 96, 96, 255), _glyph_ring),
    "ember_charm": ((226, 112, 52, 255), (128, 48, 18, 255), _glyph_flame),
    "frost_charm": ((120, 190, 232, 255), (44, 96, 140, 255), _glyph_snowflake),
    "might_gauntlet": ((226, 170, 72, 255), (128, 84, 24, 255), _glyph_hammer),
    "bulwark_gauntlet": ((150, 160, 178, 255), (70, 78, 96, 255), _glyph_shield),
}


def vanilla_texture(name):
    with zipfile.ZipFile(VANILLA) as jar:
        data = jar.read(f"assets/minecraft/textures/block/{name}")
    return Image.open(io.BytesIO(data)).convert("RGBA")


def string_generator_textures():
    top = vanilla_texture("crafting_table_top.png")
    side = vanilla_texture("crafting_table_side.png")
    front = vanilla_texture("crafting_table_front.png")

    draw = ImageDraw.Draw(top)
    # 白色线团：外圈 + 交叉绕线
    draw.ellipse([5, 5, 10, 10], outline=(245, 245, 245, 255), width=1)
    draw.line([(5, 8), (10, 8)], fill=(232, 232, 232, 255))
    draw.line([(8, 5), (8, 10)], fill=(232, 232, 232, 255))
    draw.line([(2, 2), (4, 4)], fill=(240, 240, 240, 200))
    draw.line([(11, 11), (13, 13)], fill=(240, 240, 240, 200))

    draw = ImageDraw.Draw(front)
    # 正面：一根垂下的线 + 线团小标记
    draw.line([(8, 3), (8, 9)], fill=(244, 244, 244, 255))
    draw.ellipse([6, 9, 9, 12], outline=(240, 240, 240, 255), width=1)

    draw = ImageDraw.Draw(side)
    draw.line([(3, 12), (6, 12)], fill=(238, 238, 238, 220))
    draw.line([(10, 3), (13, 3)], fill=(238, 238, 238, 220))

    out = ASSETS / "textures/block"
    out.mkdir(parents=True, exist_ok=True)
    top.save(out / "string_generator_top.png")
    side.save(out / "string_generator_side.png")
    front.save(out / "string_generator_front.png")


def main():
    out = ASSETS / "textures/item"
    out.mkdir(parents=True, exist_ok=True)
    for name, (core, dark, glyph) in ACTIVE_ITEMS.items():
        path = out / f"{name}.png"
        charm_icon(core, dark, glyph).save(path)
        print(f"written: {path}")

    string_generator_textures()
    print("written: block textures")


if __name__ == "__main__":
    main()
