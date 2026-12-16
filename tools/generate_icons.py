#!/usr/bin/env python3
"""Draw Metro Keyboard app icons (no external assets needed besides Pillow)."""
from __future__ import annotations

from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parent.parent
SIZE = 1024


def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


def gradient_background(size: int) -> Image.Image:
    img = Image.new("RGB", (size, size))
    draw = ImageDraw.Draw(img)
    c1, c2 = (8, 12, 32), (14, 44, 70)
    for y in range(size):
        t = y / (size - 1)
        left = lerp(c1, c2, t)
        right = lerp((20, 12, 48), (6, 58, 80), t)
        # Draw a smooth diagonal gradient in short segments.
        segments = 32
        for s in range(segments):
            x0 = int(size * s / segments)
            x1 = int(size * (s + 1) / segments) + 1
            c = lerp(left, right, s / (segments - 1))
            draw.rectangle([x0, y, x1, y + 1], fill=c)
    return img


def soft_blob(base: Image.Image, center, radius, color, alpha, blur):
    layer = Image.new("RGBA", base.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    cx, cy = center
    d.ellipse([cx - radius, cy - radius, cx + radius, cy + radius], fill=color + (alpha,))
    layer = layer.filter(ImageFilter.GaussianBlur(blur))
    base.alpha_composite(layer)


def rounded_mask(size: int, radius: int) -> Image.Image:
    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, size - 1, size - 1], radius=radius, fill=255)
    return mask


def circle_mask(size: int) -> Image.Image:
    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).ellipse([0, 0, size - 1, size - 1], fill=255)
    return mask


def build_icon() -> Image.Image:
    base = gradient_background(SIZE).convert("RGBA")

    # Atmospheric glows.
    soft_blob(base, (850, 150), 290, (124, 58, 237), 190, 160)
    soft_blob(base, (130, 900), 300, (34, 211, 238), 160, 170)
    soft_blob(base, (820, 800), 220, (236, 72, 153), 110, 150)
    soft_blob(base, (512, 500), 430, (91, 231, 224), 60, 190)

    # Thin decorative orbit rings.
    rings = Image.new("RGBA", base.size, (0, 0, 0, 0))
    rd = ImageDraw.Draw(rings)
    rd.ellipse([610, -90, 1130, 430], outline=(255, 255, 255, 40), width=3)
    rd.ellipse([670, -30, 1070, 370], outline=(91, 231, 224, 55), width=2)
    rd.ellipse([-180, 640, 330, 1150], outline=(255, 255, 255, 28), width=3)
    base.alpha_composite(rings)

    # Keyboard shadow / glow behind keycaps.
    glow = Image.new("RGBA", base.size, (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gd.rounded_rectangle([70, 300, 954, 740], radius=70, fill=(5, 8, 24, 150))
    glow = glow.filter(ImageFilter.GaussianBlur(38))
    base.alpha_composite(glow)

    rows = [7, 6, 5]
    key_w, key_h, gap = 102, 92, 17
    total_h = len(rows) * key_h + (len(rows) - 1) * gap
    y0 = (SIZE - total_h) // 2 + 6

    shadow = Image.new("RGBA", base.size, (0, 0, 0, 0))
    sd = ImageDraw.Draw(shadow)
    keys_layer = Image.new("RGBA", base.size, (0, 0, 0, 0))
    kd = ImageDraw.Draw(keys_layer)

    for r, count in enumerate(rows):
        row_w = count * key_w + (count - 1) * gap
        x0 = (SIZE - row_w) // 2
        y = y0 + r * (key_h + gap)
        for i in range(count):
            x = x0 + i * (key_w + gap)
            box = [x, y, x + key_w, y + key_h]
            # Drop shadow
            sd.rounded_rectangle([x + 4, y + 12, x + key_w + 4, y + key_h + 12], radius=24, fill=(0, 0, 0, 120))
            is_accent = (r == len(rows) - 1 and i == count - 1)
            is_side = (r == 0 and i == 0) or (r == 1 and i == count - 1)
            if is_accent:
                fill = (91, 231, 224, 255)
                top = (190, 255, 250, 255)
            elif is_side:
                fill = (139, 92, 246, 255) if (r == 0) else (255, 138, 226, 255)
                top = (210, 190, 255, 255) if (r == 0) else (255, 205, 245, 255)
            else:
                fill = (243, 247, 255, 246)
                top = (255, 255, 255, 255)
            kd.rounded_rectangle(box, radius=24, fill=fill)
            # Top gloss
            gloss = [x + 7, y + 6, x + key_w - 7, y + key_h // 2 - 2]
            kd.rounded_rectangle(gloss, radius=18, fill=(255, 255, 255, 78))
            # Inner highlight line
            kd.rounded_rectangle(box, radius=24, outline=(255, 255, 255, 150), width=3)
            # Small dark dot at the bottom like a recessed key label area
            kd.rounded_rectangle([x + key_w // 2 - 18, y + key_h - 28, x + key_w // 2 + 18, y + key_h - 18], radius=5, fill=(20, 26, 56, 60))
            if is_accent:
                # Enter arrow hint on the accent key.
                kd.rounded_rectangle([x + 30, y + key_h // 2 - 22, x + 36, y + key_h // 2 + 16], radius=3, fill=(6, 40, 48, 200))
                kd.rounded_rectangle([x + 30, y + key_h // 2 + 10, x + 70, y + key_h // 2 + 16], radius=3, fill=(6, 40, 48, 200))
            elif is_side:
                # Two-line spark on violet/pink keys.
                kd.ellipse([x + key_w // 2 - 10, y + key_h // 2 - 18, x + key_w // 2 + 10, y + key_h // 2 + 2], fill=(255, 255, 255, 130))
                kd.ellipse([x + key_w // 2 - 8, y + key_h // 2 + 8, x + key_w // 2 + 8, y + key_h // 2 + 24], fill=(255, 255, 255, 85))

    shadow = shadow.filter(ImageFilter.GaussianBlur(18))
    base.alpha_composite(shadow)
    base.alpha_composite(keys_layer)

    # Subtle vignette on the edges.
    vignette = Image.new("L", base.size, 0)
    vd = ImageDraw.Draw(vignette)
    vd.rectangle([0, 0, SIZE - 1, SIZE - 1], outline=255, width=140)
    vignette = vignette.filter(ImageFilter.GaussianBlur(90))
    dark = Image.new("RGBA", base.size, (2, 4, 14, 255))
    dark.putalpha(vignette.point(lambda v: int(v * 0.42)))
    base.alpha_composite(dark)

    return base.convert("RGB")


def save_with_mask(icon: Image.Image, mask: Image.Image, path: Path, size: int):
    rgba = icon.convert("RGBA")
    rgba.putalpha(mask)
    rgba = rgba.resize((size, size), Image.LANCZOS)
    path.parent.mkdir(parents=True, exist_ok=True)
    rgba.save(path, "PNG", optimize=True)


def main():
    icon = build_icon()

    # iOS app icon: full-bleed, opaque, 1024x1024, no alpha channel.
    ios_icon = ROOT / "ios/MetroKeyboard/Resources/Assets.xcassets/AppIcon.appiconset/AppIcon-1024.png"
    ios_icon.parent.mkdir(parents=True, exist_ok=True)
    icon.save(ios_icon, "PNG", optimize=True)
    print("wrote", ios_icon.relative_to(ROOT))

    # Preview for README.
    preview = ROOT / "docs/icon.png"
    preview.parent.mkdir(parents=True, exist_ok=True)
    icon.resize((512, 512), Image.LANCZOS).save(preview, "PNG", optimize=True)
    print("wrote", preview.relative_to(ROOT))

    # Android legacy launcher icons.
    densities = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
    res = ROOT / "android/app/src/main/res"
    rounded = rounded_mask(SIZE, 220)
    circle = circle_mask(SIZE)
    for name, px in densities.items():
        save_with_mask(icon, rounded, res / f"mipmap-{name}/ic_launcher.png", px)
        save_with_mask(icon, circle, res / f"mipmap-{name}/ic_launcher_round.png", px)
    print("wrote Android mipmaps")


if __name__ == "__main__":
    main()
