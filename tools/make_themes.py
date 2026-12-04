"""Builds docs/themes.png: the same screens in the light and dark themes, side by side.

Inputs: docs/screens/themes/{light,dark}-{home,security}.png, captured from the debug build
(`--es fortin.showcase true`) after picking "Claro" / "Oscuro" in Settings > Apariencia.
Run: python tools/make_themes.py
"""
from PIL import Image, ImageDraw

from make_showcase import ROOT, font, phone, shadow

W, H = 2400, 1460
LIGHT_BG, DARK_BG = (244, 245, 250), (14, 15, 22)
LIGHT_INK, DARK_INK = (14, 15, 26), (242, 243, 248)


def main():
    shots = ROOT / "docs" / "screens" / "themes"
    canvas = Image.new("RGB", (W, H), LIGHT_BG)
    d = ImageDraw.Draw(canvas)
    d.rectangle((W // 2, 0, W, H), fill=DARK_BG)
    title = font(["segoeuib.ttf", "arialbd.ttf"], 64)
    sub = font(["segoeui.ttf", "arial.ttf"], 30)
    for half, (label, ink) in enumerate([("Light", LIGHT_INK), ("Dark", DARK_INK)]):
        x0 = half * W // 2
        d.text((x0 + 110, 80), label, font=title, fill=ink)
        d.text((x0 + 110, 165), "Settings > Apariencia: Sistema · Claro · Oscuro", font=sub, fill=(124, 128, 150))
        for i, screen in enumerate(["home", "security"]):
            shot = Image.open(shots / f"{label.lower()}-{screen}.png").convert("RGB")
            ph = phone(shot, 470)
            x, y = x0 + 110 + i * 560, 260
            sh, (ox, oy) = shadow(ph.size)
            canvas.paste(sh, (x + ox, y + oy), sh)
            canvas.paste(ph, (x, y), ph)
    out = ROOT / "docs" / "themes.png"
    canvas.save(out, optimize=True)
    print(out)


if __name__ == "__main__":
    main()
