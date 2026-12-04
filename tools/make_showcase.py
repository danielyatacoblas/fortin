"""Builds docs/showcase.png: three real screenshots in phone frames over a brand mesh background.

Inputs: docs/screens/02-home.png, 03-security.png, 04-insights.png (captured from the debug build
with `--es fortin.showcase true`, which is the only way to lift FLAG_SECURE, and only in debug).
Run: python tools/make_showcase.py
"""
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parents[1]
SCREENS = ["02-home.png", "03-security.png", "04-insights.png"]
CAPTIONS = ["Spending at a glance", "Proof of where your key lives", "On-device insights"]
W, H = 2400, 1500
FONT_DIR = Path("C:/Windows/Fonts")


def font(names, size):
    for name in names:
        path = FONT_DIR / name
        if path.exists():
            return ImageFont.truetype(str(path), size)
    return ImageFont.load_default(size)


def wrap(draw, text, fnt, width):
    lines, current = [], ""
    for word in text.split():
        candidate = f"{current} {word}".strip()
        if draw.textlength(candidate, font=fnt) <= width:
            current = candidate
        else:
            lines.append(current)
            current = word
    return lines + [current]


def mesh_background():
    base = Image.new("RGB", (W, H), (244, 245, 250))
    blobs = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(blobs)
    for (x, y, r, color) in [
        (300, 1250, 700, (124, 92, 255, 150)),
        (2150, 250, 650, (76, 141, 255, 140)),
        (1900, 1400, 600, (255, 111, 177, 130)),
        (150, 150, 420, (255, 179, 107, 90)),
    ]:
        d.ellipse((x - r, y - r, x + r, y + r), fill=color)
    blobs = blobs.filter(ImageFilter.GaussianBlur(220))
    base.paste(blobs, (0, 0), blobs)
    return base


def phone(shot: Image.Image, width: int) -> Image.Image:
    ratio = shot.height / shot.width
    screen_w = width - 36
    screen_h = int(screen_w * ratio)
    shot = shot.resize((screen_w, screen_h), Image.LANCZOS)
    frame_h = screen_h + 36
    frame = Image.new("RGBA", (width, frame_h), (0, 0, 0, 0))
    d = ImageDraw.Draw(frame)
    d.rounded_rectangle((0, 0, width - 1, frame_h - 1), radius=70, fill=(14, 15, 26, 255))
    mask = Image.new("L", (screen_w, screen_h), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, screen_w - 1, screen_h - 1), radius=54, fill=255)
    frame.paste(shot, (18, 18), mask)
    return frame


def shadow(size, radius=70, blur=40, offset=(0, 30)):
    w, h = size
    s = Image.new("RGBA", (w + blur * 4, h + blur * 4), (0, 0, 0, 0))
    ImageDraw.Draw(s).rounded_rectangle((blur * 2, blur * 2, blur * 2 + w, blur * 2 + h), radius=radius, fill=(20, 20, 60, 90))
    return s.filter(ImageFilter.GaussianBlur(blur)), (offset[0] - blur * 2, offset[1] - blur * 2)


def main():
    canvas = mesh_background().convert("RGBA")
    d = ImageDraw.Draw(canvas)
    title = font(["segoeuib.ttf", "arialbd.ttf"], 76)
    sub = font(["segoeui.ttf", "arial.ttf"], 33)
    small = font(["seguisb.ttf", "segoeuib.ttf", "arialbd.ttf"], 30)
    column = 820

    d.text((140, 150), "Fortín", font=small, fill=(124, 92, 255))
    d.text((140, 200), "Your money, your key,", font=title, fill=(14, 15, 26))
    d.text((140, 290), "your phone.", font=title, fill=(14, 15, 26))
    pitch = (
        "A private expense tracker for people and freelancers. The encryption key lives in the "
        "phone's secure chip (StrongBox/TEE) and never leaves it. No cloud, no internet permission, "
        "and Gemini Nano runs on the device."
    )
    for i, line in enumerate(wrap(d, pitch, sub, column)):
        d.text((140, 420 + i * 48), line, font=sub, fill=(91, 95, 115))
    chips = ["Kotlin · Jetpack Compose", "Android Keystore + attestation", "Room + SQLCipher", "Gemini Nano on-device"]
    x, y = 140, 690
    for chip in chips:
        w = d.textlength(chip, font=small) + 56
        if x + w > 140 + column:
            x, y = 140, y + 84
        d.rounded_rectangle((x, y, x + w, y + 62), radius=31, fill=(255, 255, 255, 235))
        d.text((x + 28, y + 12), chip, font=small, fill=(14, 15, 26))
        x += w + 16

    phone_w = 420
    xs = [1060, 1500, 1940]
    ys = [230, 130, 230]
    for i, name in enumerate(SCREENS):
        shot = Image.open(ROOT / "docs" / "screens" / name).convert("RGB")
        p = phone(shot, phone_w)
        sh, (ox, oy) = shadow(p.size)
        canvas.alpha_composite(sh, (xs[i] + ox, ys[i] + oy))
        canvas.alpha_composite(p, (xs[i], ys[i]))
        cap_w = d.textlength(CAPTIONS[i], font=small)
        d.text((xs[i] + (phone_w - cap_w) / 2, ys[i] + p.height + 28), CAPTIONS[i], font=small, fill=(14, 15, 26))

    d.text((140, H - 90), "Screens captured on an Android 17 emulator in demo mode (software keystore, reported honestly).", font=font(["segoeui.ttf"], 28), fill=(91, 95, 115))
    out = ROOT / "docs" / "showcase.png"
    canvas.convert("RGB").save(out, optimize=True)
    print(out, canvas.size)


if __name__ == "__main__":
    main()
