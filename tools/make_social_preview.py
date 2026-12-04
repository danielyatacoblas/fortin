"""Builds docs/social-preview.png (1280x640), the image GitHub shows when the repo link is shared.

Upload it by hand: repository Settings > General > Social preview.
Run: python tools/make_social_preview.py
"""
from PIL import Image, ImageDraw, ImageFilter

from make_showcase import ROOT, font, phone, shadow

W, H = 1280, 640


def background():
    base = Image.new("RGB", (W, H), (244, 245, 250))
    blobs = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(blobs)
    for (x, y, r, color) in [
        (1050, 120, 380, (112, 80, 245, 170)),
        (1200, 600, 330, (255, 111, 177, 150)),
        (820, 650, 300, (76, 141, 255, 130)),
    ]:
        d.ellipse((x - r, y - r, x + r, y + r), fill=color)
    blobs = blobs.filter(ImageFilter.GaussianBlur(120))
    base.paste(blobs, (0, 0), blobs)
    return base


def main():
    canvas = background()
    d = ImageDraw.Draw(canvas)
    ink, soft = (14, 15, 26), (78, 82, 102)
    d.text((70, 120), "Fortín", font=font(["segoeuib.ttf", "arialbd.ttf"], 96), fill=ink)
    d.text((74, 250), "Your money, your key, your phone.", font=font(["seguisb.ttf", "segoeuib.ttf"], 38), fill=ink)
    body = font(["segoeui.ttf", "arial.ttf"], 27)
    for i, line in enumerate([
        "Android expense tracker whose key is born",
        "in StrongBox/TEE and never leaves the chip.",
        "No INTERNET permission · Gemini Nano on-device.",
    ]):
        d.text((74, 320 + i * 40), line, font=body, fill=soft)
    chips = ["Kotlin", "Jetpack Compose", "StrongBox", "Key attestation"]
    x = 74
    small = font(["seguisb.ttf", "segoeuib.ttf"], 22)
    for chip in chips:
        w = d.textlength(chip, font=small) + 36
        d.rounded_rectangle((x, 470, x + w, 512), radius=21, fill=(14, 15, 26))
        d.text((x + 18, 478), chip, font=small, fill=(255, 255, 255))
        x += w + 12
    shot = Image.open(ROOT / "docs" / "screens" / "02-home.png").convert("RGB")
    ph = phone(shot, 300)
    sh, (ox, oy) = shadow(ph.size, blur=30)
    px, py = 900, 60
    canvas.paste(sh, (px + ox, py + oy), sh)
    canvas.paste(ph, (px, py), ph)
    out = ROOT / "docs" / "social-preview.png"
    canvas.save(out, optimize=True)
    print(out)


if __name__ == "__main__":
    main()
