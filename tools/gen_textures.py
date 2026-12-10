"""Draws the pogo stick item texture (16x16) and the mod icon. Needs Pillow.

    python3 tools/gen_textures.py
"""
import os

from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(__file__), "..", "src", "shared", "resources", "assets", "goofypogo")

OUT = (40, 40, 48, 255)
STEEL = (196, 204, 214, 255)
STEEL_D = (120, 128, 140, 255)
SPRING = (255, 214, 64, 255)
SPRING_D = (200, 140, 20, 255)
GRIP = (230, 50, 60, 255)
GRIP_D = (150, 25, 35, 255)
FOOT = (30, 30, 30, 255)
PEG = (90, 200, 255, 255)

# 16x16, drawn as a diagonal from the bottom-left foot to the top-right handlebar.
art = [
    "........gG......",
    "........GGo.....",
    ".........o#o....",
    "........o#o#o...",
    ".......o#o.o#o..",
    "......o#o...oGG.",
    "......SsS....Gg.",
    ".....sSsS.......",
    "....PSsSsP......",
    "....PsSsS.......",
    "....o#o.........",
    "...o#o..........",
    "..o#o...........",
    ".o#o............",
    ".FF.............",
    "FF..............",
]
palette = {
    "o": OUT, "#": STEEL, "d": STEEL_D, "S": SPRING, "s": SPRING_D,
    "G": GRIP, "g": GRIP_D, "F": FOOT, "P": PEG, ".": (0, 0, 0, 0),
}

img = Image.new("RGBA", (16, 16))
for y, row in enumerate(art):
    for x, ch in enumerate(row):
        img.putpixel((x, y), palette[ch])
os.makedirs(os.path.join(ROOT, "textures", "item"), exist_ok=True)
img.save(os.path.join(ROOT, "textures", "item", "pogo_stick.png"))

icon = Image.new("RGBA", (128, 128), (255, 120, 200, 255))
d = ImageDraw.Draw(icon)
for i in range(0, 128, 16):
    d.rectangle([i, 0, i + 7, 127], fill=(255, 150, 215, 255))
d.ellipse([8, 100, 120, 124], fill=(0, 0, 0, 60))
icon.alpha_composite(img.resize((112, 112), Image.NEAREST), (8, 4))
icon.save(os.path.join(ROOT, "icon.png"))
print("textures written")
