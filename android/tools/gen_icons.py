# -*- coding: utf-8 -*-
"""生成竹小苗计算出题机安卓图标（沿用网页版「竹」字绿底形象）。

用法: python android/tools/gen_icons.py
输出:
  - mipmap-*/ic_launcher.png          传统方图标（圆角绿底 + 白竹字）
  - mipmap-*/ic_launcher_fg.png       自适应图标前景（透明底 + 白竹字）
"""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "app" / "src" / "main" / "res"
FONT_PATH = "C:/Windows/Fonts/msyhbd.ttc"

GREEN_TOP = (66, 176, 86)
GREEN_BOTTOM = (38, 140, 60)
WHITE = (255, 255, 255, 255)

LEGACY = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
ADAPTIVE = {"mdpi": 108, "hdpi": 162, "xhdpi": 216, "xxhdpi": 324, "xxxhdpi": 432}


def glyph_layer(size, font_ratio, out_path):
    """透明画布上居中绘制白色「竹」字。"""
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    draw = ImageDraw.Draw(img)
    font = ImageFont.truetype(FONT_PATH, int(size * font_ratio))
    box = draw.textbbox((0, 0), "竹", font=font)
    w, h = box[2] - box[0], box[3] - box[1]
    x = (size - w) / 2 - box[0]
    y = (size - h) / 2 - box[1]
    draw.text((x, y), "竹", font=font, fill=WHITE)
    out_path.parent.mkdir(parents=True, exist_ok=True)
    img.save(out_path)


def legacy_icon(size, out_path):
    scale = 4
    big = size * scale
    grad = Image.new("RGBA", (big, big), (0, 0, 0, 0))
    px = grad.load()
    for y in range(big):
        t = y / max(1, big - 1)
        c = tuple(int(GREEN_TOP[i] + (GREEN_BOTTOM[i] - GREEN_TOP[i]) * t) for i in range(3))
        for x in range(big):
            px[x, y] = c + (255,)
    mask = Image.new("L", (big, big), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, big - 1, big - 1], radius=int(big * 0.22), fill=255)
    grad.putalpha(mask)
    font = ImageFont.truetype(FONT_PATH, int(big * 0.60))
    draw = ImageDraw.Draw(grad)
    box = draw.textbbox((0, 0), "竹", font=font)
    w, h = box[2] - box[0], box[3] - box[1]
    draw.text(((big - w) / 2 - box[0], (big - h) / 2 - box[1]), "竹", font=font, fill=WHITE)
    grad.resize((size, size), Image.LANCZOS).save(out_path)


def main():
    for dpi, size in LEGACY.items():
        legacy_icon(size, RES / f"mipmap-{dpi}" / "ic_launcher.png")
        # 自适应前景：画布 108dp，字形控制在中间约 44% 安全区内
        glyph_layer(size, 0.40, RES / f"mipmap-{dpi}" / "ic_launcher_fg.png")
    print("icons ok")


if __name__ == "__main__":
    main()
