import math
import os
from PIL import Image, ImageDraw, ImageFilter

BASE = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS_DIR = os.path.join(BASE, "assets")
RES_DIR = os.path.join(BASE, "app", "src", "main", "res")

SIZE = 1024  # supersample 2x for crisp antialiasing
OUT_SIZE = 512

BG_DARK = (15, 23, 42, 255)      # #0F172A
BG_INNER = (20, 32, 58, 255)
CHIP_BODY = (30, 41, 59, 255)    # #1E293B
CHIP_EDGE = (71, 85, 105, 255)   # #475569
CHIP_CORE = (15, 23, 42, 255)
CYAN = (34, 211, 238)            # #22D3EE
ORANGE = (249, 115, 22)          # #F97316
MID_COLOR = (250, 204, 21)       # #FACC15 warm transition
SLATE_TRACK = (38, 52, 74, 255)

def lerp_color(c1, c2, t):
    return (
        int(c1[0] + (c2[0] - c1[0]) * t),
        int(c1[1] + (c2[1] - c1[1]) * t),
        int(c1[2] + (c2[2] - c1[2]) * t),
        255,
    )

def gradient_color(t):
    if t < 0.55:
        return lerp_color(CYAN, MID_COLOR, t / 0.55)
    return lerp_color(MID_COLOR, ORANGE, (t - 0.55) / 0.45)

def draw_rounded_bg(img):
    draw = ImageDraw.Draw(img)
    pad = 24
    radius = 210
    draw.rounded_rectangle(
        [pad, pad, SIZE - pad, SIZE - pad],
        radius=radius,
        fill=BG_DARK,
        outline=(51, 65, 85, 255),
        width=10,
    )
    # Subtle radial glow inside
    glow = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gd.ellipse([180, 180, SIZE - 180, SIZE - 180], fill=(34, 211, 238, 22))
    gd.ellipse([480, 220, SIZE - 120, SIZE - 260], fill=(249, 115, 22, 20))
    glow = glow.filter(ImageFilter.GaussianBlur(70))
    mask = Image.new("L", (SIZE, SIZE), 0)
    ImageDraw.Draw(mask).rounded_rectangle([pad, pad, SIZE - pad, SIZE - pad], radius=radius, fill=255)
    img.paste(Image.alpha_composite(img, glow), (0, 0), mask)

def draw_thermal_gauge(img):
    cx, cy = SIZE // 2, SIZE // 2
    r_outer = 390
    thickness = 46
    start_deg = 135   # bottom-left
    sweep_deg = 270   # to bottom-right

    # Background track
    track = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    td = ImageDraw.Draw(track)
    bbox = [cx - r_outer, cy - r_outer, cx + r_outer, cy + r_outer]
    td.arc(bbox, start=start_deg, end=start_deg + sweep_deg, fill=SLATE_TRACK, width=thickness)

    # Rounded caps on track
    for deg in (start_deg, start_deg + sweep_deg):
        rad = math.radians(deg)
        r_mid = r_outer - thickness / 2
        px = cx + r_mid * math.cos(rad)
        py = cy + r_mid * math.sin(rad)
        td.ellipse([px - thickness/2, py - thickness/2, px + thickness/2, py + thickness/2], fill=SLATE_TRACK)
    img.alpha_composite(track)

    # Active gradient arc + glow
    arc_layer = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    ad = ImageDraw.Draw(arc_layer)
    steps = 180
    r_mid = r_outer - thickness / 2
    active_sweep = sweep_deg * 0.88  # lively high-performance gauge fill

    for i in range(steps + 1):
        t = i / steps
        deg = start_deg + t * active_sweep
        rad = math.radians(deg)
        px = cx + r_mid * math.cos(rad)
        py = cy + r_mid * math.sin(rad)
        col = gradient_color(t)
        rad_dot = thickness / 2
        ad.ellipse([px - rad_dot, py - rad_dot, px + rad_dot, py + rad_dot], fill=col)

    # Soft glow behind active arc
    glow = arc_layer.filter(ImageFilter.GaussianBlur(24))
    img.alpha_composite(glow)
    img.alpha_composite(arc_layer)

    # Tick marks around inner edge
    ticks = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    tkd = ImageDraw.Draw(ticks)
    for i in range(11):
        t = i / 10.0
        deg = start_deg + t * sweep_deg
        rad = math.radians(deg)
        r1 = r_outer - thickness - 22
        r2 = r1 - (26 if i % 5 == 0 else 14)
        x1, y1 = cx + r1 * math.cos(rad), cy + r1 * math.sin(rad)
        x2, y2 = cx + r2 * math.cos(rad), cy + r2 * math.sin(rad)
        col = gradient_color(t) if t <= 0.88 else (71, 85, 105, 220)
        tkd.line([(x1, y1), (x2, y2)], fill=col, width=8 if i % 5 == 0 else 5)
    img.alpha_composite(ticks)

    # Indicator dot at end of active arc
    end_deg = start_deg + active_sweep
    rad = math.radians(end_deg)
    px = cx + r_mid * math.cos(rad)
    py = cy + r_mid * math.sin(rad)
    dot = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    dd = ImageDraw.Draw(dot)
    dd.ellipse([px - 16, py - 16, px + 16, py + 16], fill=(255, 255, 255, 240))
    img.alpha_composite(dot)

def draw_microchip(img):
    draw = ImageDraw.Draw(img)
    cx, cy = SIZE // 2, SIZE // 2
    half = 148
    pin_len = 52
    pin_w = 18
    pin_offsets = [-90, -30, 30, 90]

    # CPU pins (metallic gradient tint: cyan on left/bottom, orange on right/top)
    for off in pin_offsets:
        t_h = (off + 90) / 180.0
        # Top pins
        c_top = gradient_color(0.35 + 0.5 * t_h)
        draw.rounded_rectangle([cx + off - pin_w//2, cy - half - pin_len, cx + off + pin_w//2, cy - half + 8], radius=6, fill=c_top)
        # Bottom pins
        c_bot = gradient_color(0.10 + 0.45 * t_h)
        draw.rounded_rectangle([cx + off - pin_w//2, cy + half - 8, cx + off + pin_w//2, cy + half + pin_len], radius=6, fill=c_bot)
        # Left pins
        c_left = gradient_color(0.05 + 0.30 * (1 - t_h))
        draw.rounded_rectangle([cx - half - pin_len, cy + off - pin_w//2, cx - half + 8, cy + off + pin_w//2], radius=6, fill=c_left)
        # Right pins
        c_right = gradient_color(0.60 + 0.38 * (1 - t_h))
        draw.rounded_rectangle([cx + half - 8, cy + off - pin_w//2, cx + half + pin_len, cy + off + pin_w//2], radius=6, fill=c_right)

    # Outer chip package
    draw.rounded_rectangle(
        [cx - half, cy - half, cx + half, cy + half],
        radius=36,
        fill=CHIP_BODY,
        outline=CHIP_EDGE,
        width=8,
    )

    # Inner silicon die bezel
    d = 98
    draw.rounded_rectangle(
        [cx - d, cy - d, cx + d, cy + d],
        radius=22,
        fill=CHIP_CORE,
        outline=(34, 211, 238, 170),
        width=6,
    )

    # Subtle circuit traces inside die
    trace_layer = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    td = ImageDraw.Draw(trace_layer)
    td.line([(cx - 60, cy - 34), (cx - 20, cy - 34), (cx, cy - 54), (cx + 52, cy - 54)], fill=(34, 211, 238, 220), width=8)
    td.line([(cx - 56, cy), (cx + 56, cy)], fill=(250, 204, 21, 230), width=8)
    td.line([(cx - 52, cy + 54), (cx, cy + 54), (cx + 20, cy + 34), (cx + 60, cy + 34)], fill=(249, 115, 22, 235), width=8)
    # Central stylized thermal diamond / node
    td.polygon([(cx, cy - 34), (cx + 34, cy), (cx, cy + 34), (cx - 34, cy)], fill=(249, 115, 22, 255), outline=(255, 255, 255, 230))
    td.ellipse([cx - 12, cy - 12, cx + 12, cy + 12], fill=(255, 255, 255, 245))
    # Glow on die
    img.alpha_composite(trace_layer.filter(ImageFilter.GaussianBlur(10)))
    img.alpha_composite(trace_layer)

def main():
    os.makedirs(ASSETS_DIR, exist_ok=True)
    img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    draw_rounded_bg(img)
    draw_thermal_gauge(img)
    draw_microchip(img)

    master = img.resize((OUT_SIZE, OUT_SIZE), Image.Resampling.LANCZOS)
    master_path = os.path.join(ASSETS_DIR, "icon_source.png")
    master.save(master_path, "PNG")
    print(f"Saved {master_path} ({master.size})")

    densities = {
        "mipmap-mdpi": 48,
        "mipmap-hdpi": 72,
        "mipmap-xhdpi": 96,
        "mipmap-xxhdpi": 144,
    }
    for folder, px in densities.items():
        out_dir = os.path.join(RES_DIR, folder)
        os.makedirs(out_dir, exist_ok=True)
        out_path = os.path.join(out_dir, "ic_launcher.png")
        master.resize((px, px), Image.Resampling.LANCZOS).save(out_path, "PNG")
        print(f"Saved {out_path} ({px}x{px})")

if __name__ == "__main__":
    main()
