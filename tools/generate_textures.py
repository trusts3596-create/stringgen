"""
生成「高速自动刷线机」所需的贴图（仅依赖 Pillow）。

运行：
    python tools/generate_textures.py

输出：
    src/main/resources/assets/stringgen/textures/block/string_cross.png  16x16 透明底线团
    src/main/resources/assets/stringgen/textures/gui/string_generator.png 176x166 容器界面

注意：方块贴图只使用 alpha 0 / 255，26.x 会据此自动把模型归入 CUTOUT 渲染层。
"""

from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
BLOCK_OUT = ROOT / "src/main/resources/assets/stringgen/textures/block/string_cross.png"
GUI_OUT = ROOT / "src/main/resources/assets/stringgen/textures/gui/string_generator.png"
ACCESSORY_GUI_OUT = ROOT / "src/main/resources/assets/stringgen/textures/gui/accessory.png"
ACCESSORY_SLOT_OUT = ROOT / "src/main/resources/assets/stringgen/textures/gui/accessory_slot.png"
SPEED_TEX_OUT = ROOT / "src/main/resources/assets/stringgen/textures/item/test_speed_charm.png"
REGEN_TEX_OUT = ROOT / "src/main/resources/assets/stringgen/textures/item/test_regen_charm.png"

TRANSPARENT = (0, 0, 0, 0)
OUTLINE = (176, 176, 176, 255)
BODY = (232, 232, 232, 255)
SHADE = (200, 200, 200, 255)
WHITE = (255, 255, 255, 255)


def generate_string_cross() -> Image.Image:
    """16x16 白色线团：圆形轮廓 + 交叉绕线，其余像素完全透明。"""
    image = Image.new("RGBA", (16, 16), TRANSPARENT)
    pixels = image.load()

    center_x, center_y = 7.5, 7.5
    radius = 5.6

    for y in range(16):
        for x in range(16):
            distance = ((x - center_x) ** 2 + (y - center_y) ** 2) ** 0.5

            if distance <= radius - 0.9:
                pixels[x, y] = BODY
            elif distance <= radius:
                pixels[x, y] = OUTLINE

    # 两道横向缠绕
    for x in range(4, 12):
        if pixels[x, 6][3] != 0:
            pixels[x, 6] = SHADE
        if pixels[x, 9][3] != 0:
            pixels[x, 9] = SHADE

    # 交叉的白线
    for step in range(3, 13):
        if pixels[step, step][3] != 0:
            pixels[step, step] = WHITE
        if pixels[15 - step, step][3] != 0:
            pixels[15 - step, step] = WHITE

    return image


def draw_slot(draw: ImageDraw.ImageDraw, x: int, y: int) -> None:
    draw.rectangle([x, y, x + 17, y + 17], fill=(139, 139, 139, 255))
    draw.line([(x, y), (x + 17, y)], fill=(55, 55, 55, 255))
    draw.line([(x, y), (x, y + 17)], fill=(55, 55, 55, 255))
    draw.line([(x, y + 17), (x + 17, y + 17)], fill=(255, 255, 255, 255))
    draw.line([(x + 17, y), (x + 17, y + 17)], fill=(255, 255, 255, 255))


def generate_gui() -> Image.Image:
    """176x166 的 2x5 机器界面 + 玩家背包槽位，尺寸与 Screen 常量保持一致。"""
    image = Image.new("RGBA", (176, 166), (198, 198, 198, 255))
    draw = ImageDraw.Draw(image)

    draw.rectangle([0, 0, 175, 165], outline=(0, 0, 0, 255))
    draw.line([(1, 1), (174, 1)], fill=(255, 255, 255, 255))
    draw.line([(1, 1), (1, 164)], fill=(255, 255, 255, 255))
    draw.line([(1, 165), (174, 165)], fill=(85, 85, 85, 255))
    draw.line([(175, 1), (175, 165)], fill=(85, 85, 85, 255))

    # 机器 5 列 x 2 行
    for row in range(2):
        for column in range(5):
            draw_slot(draw, 43 + column * 18, 20 + row * 18)

    # 玩家背包 9 x 3
    for row in range(3):
        for column in range(9):
            draw_slot(draw, 8 + column * 18, 84 + row * 18)

    # 快捷栏 9 x 1
    for column in range(9):
        draw_slot(draw, 8 + column * 18, 142)

    return image


def generate_accessory_gui() -> Image.Image:
    """176x166 的 2 格饰品界面 + 玩家背包槽位，槽位坐标与 AccessoryScreenHandler 一致。"""
    image = Image.new("RGBA", (176, 166), (198, 198, 198, 255))
    draw = ImageDraw.Draw(image)

    draw.rectangle([0, 0, 175, 165], outline=(0, 0, 0, 255))
    draw.line([(1, 1), (174, 1)], fill=(255, 255, 255, 255))
    draw.line([(1, 1), (1, 164)], fill=(255, 255, 255, 255))
    draw.line([(1, 165), (174, 165)], fill=(85, 85, 85, 255))
    draw.line([(175, 1), (175, 165)], fill=(85, 85, 85, 255))

    # 饰品槽由 AccessoryScreen 按数量动态绘制，这里只画底板。

    # 玩家背包 9 x 3
    for row in range(3):
        for column in range(9):
            draw_slot(draw, 8 + column * 18, 84 + row * 18)

    # 快捷栏 9 x 1
    for column in range(9):
        draw_slot(draw, 8 + column * 18, 142)

    return image


def generate_accessory_slot() -> Image.Image:
    """18x18 单个饰品槽边框，供界面按槽位数量动态绘制。"""
    image = Image.new("RGBA", (18, 18), (0, 0, 0, 0))
    draw_slot(ImageDraw.Draw(image), 0, 0)
    return image


def generate_speed_charm() -> Image.Image:
    """16x16 速度护符：金色圆环 + 两道向右的速度纹。"""
    image = Image.new("RGBA", (16, 16), TRANSPARENT)
    pixels = image.load()
    gold = (242, 196, 64, 255)
    dark = (150, 108, 24, 255)
    white = (255, 246, 200, 255)

    cx, cy, radius = 7.5, 7.5, 6.0
    for y in range(16):
        for x in range(16):
            d = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5
            if d <= radius - 1.0:
                pixels[x, y] = gold
            elif d <= radius:
                pixels[x, y] = dark

    for x in (4, 6, 8):
        for y in range(5, 11):
            if pixels[x, y][3] != 0:
                pixels[x, y] = white
    for x in (5, 7, 9):
        for y in (4, 11):
            if pixels[x, y][3] != 0:
                pixels[x, y] = white

    return image


def generate_regen_charm() -> Image.Image:
    """16x16 再生护符：绿色圆环 + 白色十字。"""
    image = Image.new("RGBA", (16, 16), TRANSPARENT)
    pixels = image.load()
    green = (86, 200, 96, 255)
    dark = (32, 120, 48, 255)
    white = (240, 255, 240, 255)

    cx, cy, radius = 7.5, 7.5, 6.0
    for y in range(16):
        for x in range(16):
            d = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5
            if d <= radius - 1.0:
                pixels[x, y] = green
            elif d <= radius:
                pixels[x, y] = dark

    for y in range(5, 11):
        if pixels[7, y][3] != 0:
            pixels[7, y] = white
    for x in range(5, 11):
        if pixels[x, 7][3] != 0:
            pixels[x, 7] = white

    return image




# ---- 可爱护符系列：金色圆环 + 彩色内芯 + 白色图案，统一 16x16 ----

def _charm_icon(core, dark, glyph):
    image = Image.new("RGBA", (16, 16), TRANSPARENT)
    pixels = image.load()
    gold_light = (255, 224, 130, 255)
    gold = (230, 176, 60, 255)
    gold_dark = (150, 104, 24, 255)

    cx, cy, radius = 7.5, 7.5, 7.0
    for y in range(16):
        for x in range(16):
            d = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5
            if d <= 3.6:
                pixels[x, y] = core
            elif d <= 4.4:
                pixels[x, y] = dark
            elif d <= 5.6:
                pixels[x, y] = gold
            elif d <= 6.6:
                pixels[x, y] = gold_dark if (x + y) % 3 == 0 else gold
            elif d <= 7.1:
                pixels[x, y] = TRANSPARENT

    for x, y in ((2, 3), (13, 4), (12, 12), (3, 11)):
        pixels[x, y] = (255, 255, 255, 235)

    glyph(pixels)
    return image


def _glyph_night(pixels):
    white = (248, 246, 255, 255)
    for x, y in ((7, 4), (7, 5), (6, 5), (8, 5), (5, 6), (6, 6), (7, 6), (8, 6), (9, 6),
                 (7, 7), (7, 8), (6, 7), (8, 7), (9, 8), (5, 9), (10, 9)):
        pixels[x, y] = white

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

def _glyph_bubble(pixels):
    white = (238, 255, 255, 255)
    cx, cy = 7.5, 7.5
    for y in range(4, 12):
        for x in range(4, 12):
            d = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5
            if 2.2 <= d <= 3.1:
                pixels[x, y] = white
    pixels[6, 6] = white
    pixels[10, 4] = white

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


def _glyph_jump(pixels):
    white = (245, 255, 240, 255)
    for y in range(4, 8):
        pixels[6, y] = white
        pixels[9, y] = white
    for y in range(8, 11):
        pixels[6, y] = white
        pixels[7, y] = white
        pixels[8, y] = white
        pixels[9, y] = white
    pixels[7, 8] = white


def _glyph_haste(pixels):
    white = (255, 252, 235, 255)
    for x in range(5, 11):
        pixels[x, 4] = white
        pixels[x, 11] = white
    for y in range(4, 12):
        pixels[5, y] = white
        pixels[10, y] = white
    for y in range(5, 8):
        pixels[8, y] = white
    for x in range(8, 10):
        pixels[x, 8] = white
    pixels[8, 9] = (150, 110, 40, 0)


def _glyph_speed2(pixels):
    white = (255, 250, 220, 255)
    for x in range(5, 11):
        pixels[x, 6] = white
        pixels[x, 9] = white
    pixels[4, 5] = white
    pixels[4, 10] = white


CHARMS = {
    "night_vision_charm": ((92, 66, 168, 255), (44, 28, 90, 255), _glyph_night),
    "resistance_charm": ((78, 128, 196, 255), (36, 68, 118, 255), _glyph_shield),
    "water_breathing_charm": ((66, 190, 210, 255), (24, 100, 122, 255), _glyph_bubble),
    "fire_resistance_charm": ((226, 112, 52, 255), (128, 48, 18, 255), _glyph_flame),
    "jump_boost_charm": ((132, 200, 96, 255), (56, 104, 40, 255), _glyph_jump),
    "haste_charm": ((228, 176, 64, 255), (126, 88, 20, 255), _glyph_haste),
}


def main() -> None:
    BLOCK_OUT.parent.mkdir(parents=True, exist_ok=True)
    GUI_OUT.parent.mkdir(parents=True, exist_ok=True)
    ACCESSORY_GUI_OUT.parent.mkdir(parents=True, exist_ok=True)
    ACCESSORY_SLOT_OUT.parent.mkdir(parents=True, exist_ok=True)
    SPEED_TEX_OUT.parent.mkdir(parents=True, exist_ok=True)

    generate_string_cross().save(BLOCK_OUT)
    generate_gui().save(GUI_OUT)
    generate_accessory_gui().save(ACCESSORY_GUI_OUT)
    generate_accessory_slot().save(ACCESSORY_SLOT_OUT)
    generate_speed_charm().save(SPEED_TEX_OUT)
    generate_regen_charm().save(REGEN_TEX_OUT)

    print(f"written: {BLOCK_OUT}")
    print(f"written: {GUI_OUT}")
    print(f"written: {ACCESSORY_GUI_OUT}")
    print(f"written: {ACCESSORY_SLOT_OUT}")
    print(f"written: {SPEED_TEX_OUT}")
    print(f"written: {REGEN_TEX_OUT}")
    out = ROOT / "src/main/resources/assets/stringgen/textures/item/night_vision_charm.png"
    out.parent.mkdir(parents=True, exist_ok=True)
    _charm_icon(*CHARMS["night_vision_charm"]).save(out)
    print(f"written: {out}")
    out = ROOT / "src/main/resources/assets/stringgen/textures/item/resistance_charm.png"
    out.parent.mkdir(parents=True, exist_ok=True)
    _charm_icon(*CHARMS["resistance_charm"]).save(out)
    print(f"written: {out}")
    out = ROOT / "src/main/resources/assets/stringgen/textures/item/water_breathing_charm.png"
    out.parent.mkdir(parents=True, exist_ok=True)
    _charm_icon(*CHARMS["water_breathing_charm"]).save(out)
    print(f"written: {out}")
    out = ROOT / "src/main/resources/assets/stringgen/textures/item/fire_resistance_charm.png"
    out.parent.mkdir(parents=True, exist_ok=True)
    _charm_icon(*CHARMS["fire_resistance_charm"]).save(out)
    print(f"written: {out}")
    out = ROOT / "src/main/resources/assets/stringgen/textures/item/jump_boost_charm.png"
    out.parent.mkdir(parents=True, exist_ok=True)
    _charm_icon(*CHARMS["jump_boost_charm"]).save(out)
    print(f"written: {out}")
    out = ROOT / "src/main/resources/assets/stringgen/textures/item/haste_charm.png"
    out.parent.mkdir(parents=True, exist_ok=True)
    _charm_icon(*CHARMS["haste_charm"]).save(out)
    print(f"written: {out}")


if __name__ == "__main__":
    main()
