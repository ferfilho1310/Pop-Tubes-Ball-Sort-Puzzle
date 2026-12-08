"""Converte a logo para recursos Android: VectorDrawables do ícone adaptativo, marca do app e bitmaps."""
import subprocess
from pathlib import Path

import build_logo as L

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "app/src/main/res"
STORE = ROOT / "store"
NS = 'xmlns:android="http://schemas.android.com/apk/res/android" xmlns:aapt="http://schemas.android.com/aapt"'


def circle_d(cx, cy, r):
    return f"M{cx - r:.2f},{cy:.2f}a{r:.2f},{r:.2f} 0 1,0 {2 * r:.2f},0a{r:.2f},{r:.2f} 0 1,0 {-2 * r:.2f},0Z"


def ellipse_d(cx, cy, rx, ry):
    return f"M{cx - rx:.2f},{cy:.2f}a{rx:.2f},{ry:.2f} 0 1,0 {2 * rx:.2f},0a{rx:.2f},{ry:.2f} 0 1,0 {-2 * rx:.2f},0Z"


def argb(hex_rgb, alpha=1.0):
    return f"#{int(round(alpha * 255)):02X}{hex_rgb.lstrip('#').upper()}"


def radial(cx, cy, radius, stops):
    items = "".join(f'<item android:offset="{o}" android:color="{c}"/>' for o, c in stops)
    return (f'<aapt:attr name="android:fillColor"><gradient android:type="radial" android:centerX="{cx:.2f}" '
            f'android:centerY="{cy:.2f}" android:gradientRadius="{radius:.2f}">{items}</gradient></aapt:attr>')


def linear(x1, y1, x2, y2, stops):
    items = "".join(f'<item android:offset="{o}" android:color="{c}"/>' for o, c in stops)
    return (f'<aapt:attr name="android:fillColor"><gradient android:type="linear" android:startX="{x1}" android:startY="{y1}" '
            f'android:endX="{x2}" android:endY="{y2}">{items}</gradient></aapt:attr>')


def ball_xml(cx, cy, colors, r=L.BALL_R, mono=False):
    if mono:
        # menores que no ícone colorido, para não grudarem no contorno do tubo
        return f'<path android:fillColor="#FFFFFFFF" android:pathData="{circle_d(cx, cy, r * 0.8)}"/>'
    light, mid, dark = colors
    gx, gy = cx - r + 0.70 * r, cy - r + 0.64 * r
    return (f'<path android:pathData="{circle_d(cx, cy, r)}">'
            + radial(gx, gy, 1.5 * r, [(0, argb(light)), (0.55, argb(mid)), (1, argb(dark))]) + "</path>"
            f'<path android:fillColor="#FFFFFFFF" android:fillAlpha="0.75" '
            f'android:pathData="{ellipse_d(cx - r * 0.33, cy - r * 0.40, r * 0.30, r * 0.20)}"/>')


def sparkle_xml(cx, cy, s, opacity=1.0):
    k = s * 0.22
    d = (f"M{cx},{cy - s}L{cx + k:.2f},{cy - k:.2f}L{cx + s},{cy}L{cx + k:.2f},{cy + k:.2f}L{cx},{cy + s}"
         f"L{cx - k:.2f},{cy + k:.2f}L{cx - s},{cy}L{cx - k:.2f},{cy - k:.2f}Z")
    return f'<path android:fillColor="#FFFFFFFF" android:fillAlpha="{opacity}" android:pathData="{d}"/>'


COLORS = {"p": L.PINK, "c": L.CYAN, "y": L.YELLOW}
TUBES = {0: ["p", "c", "p"], 1: ["y", "y", "y"], 2: ["c", "p", "c"]}


def mark_body(mono=False):
    parts = []
    if not mono:
        parts.append(f'<path android:pathData="{circle_d(54, 31, 15)}">'
                     + radial(54, 31, 15, [(0, argb("#FFE57F", 0.55)), (1, argb("#FFE57F", 0))]) + "</path>")
    for t, cx in enumerate(L.CENTERS):
        if not mono:
            parts.append(f'<path android:fillColor="#FFFFFFFF" android:fillAlpha="0.13" android:pathData="{L.tube_path(cx)} Z"/>')
        for i, g in enumerate(TUBES[t]):
            parts.append(ball_xml(cx, L.slot_y(i), COLORS[g], mono=mono))
        parts.append(f'<path android:strokeColor="#FFFFFFFF" android:strokeAlpha="{1.0 if mono else 0.95}" '
                     f'android:strokeWidth="2.3" android:strokeLineCap="round" android:strokeLineJoin="round" '
                     f'android:pathData="{L.tube_path(cx)}"/>')
    parts.append(ball_xml(54, 32.5, COLORS["y"], r=L.BALL_R * 1.05, mono=mono))
    parts.append(sparkle_xml(40.5, 29, 3.6))
    parts.append(sparkle_xml(68, 26, 4.4))
    parts.append(sparkle_xml(64.5, 38, 2.2, 0.85))
    parts.append(sparkle_xml(44, 39, 1.8, 0.7))
    return "\n    ".join(parts)


def scaled_group(body):
    return (f'<group android:pivotX="54" android:pivotY="54.4" android:scaleX="{L.SCALE}" android:scaleY="{L.SCALE}">\n'
            f'    {body}\n  </group>')


def vector(width_dp, height_dp, vw, vh, body, translate=None):
    inner = body
    if translate:
        tx, ty = translate
        inner = f'<group android:translateX="{tx}" android:translateY="{ty}">\n  {body}\n  </group>'
    return (f'<?xml version="1.0" encoding="utf-8"?>\n<!-- Logo do Pop Tubes. Gerado por tools/logo/to_android.py: edite o script, não este arquivo. -->\n'
            f'<vector {NS}\n    android:width="{width_dp}dp" android:height="{height_dp}dp"\n'
            f'    android:viewportWidth="{vw}" android:viewportHeight="{vh}">\n  {inner}\n</vector>\n')


background = (
    '<path android:pathData="M0,0h108v108h-108z">'
    + linear(0, 0, 108, 108, [(0, argb("#8A3FFC")), (0.55, argb("#4A1FA8")), (1, argb("#1E0F45"))]) + "</path>\n  "
    + '<path android:pathData="M0,0h108v108h-108z">'
    + radial(54, 45.36, 64.8, [(0, argb("#FF4FA3", 0.45)), (1, argb("#FF4FA3", 0))]) + "</path>"
)

(RES / "drawable").mkdir(parents=True, exist_ok=True)
(RES / "drawable/ic_launcher_background.xml").write_text(vector(108, 108, 108, 108, background))
(RES / "drawable/ic_launcher_foreground.xml").write_text(vector(108, 108, 108, 108, scaled_group(mark_body())))
(RES / "drawable/ic_launcher_monochrome.xml").write_text(vector(108, 108, 108, 108, scaled_group(mark_body(mono=True))))
# marca para a tela inicial: sem fundo e sem a escala da área segura, recortada no desenho
(RES / "drawable/logo_mark.xml").write_text(vector(136, 152, 68, 76, mark_body(), translate=(-20, -14)))

adaptive = '''<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/ic_launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
    <monochrome android:drawable="@drawable/ic_launcher_monochrome" />
</adaptive-icon>
'''
(RES / "mipmap-anydpi-v26").mkdir(parents=True, exist_ok=True)
(RES / "mipmap-anydpi-v26/ic_launcher.xml").write_text(adaptive)
(RES / "mipmap-anydpi-v26/ic_launcher_round.xml").write_text(adaptive)

# ícones antigos (Android 7 e 7.1), em webp
for density, px in {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}.items():
    folder = RES / f"mipmap-{density}"
    folder.mkdir(parents=True, exist_ok=True)
    for name, src in [("ic_launcher", "icon_squircle.svg"), ("ic_launcher_round", "icon_circle.svg")]:
        png = L.OUT / f"{name}_{px}.png"
        subprocess.run(["rsvg-convert", "-w", str(px), "-h", str(px), str(L.OUT / src), "-o", str(png)], check=True)
        subprocess.run(["convert", str(png), "-define", "webp:lossless=true", str(folder / f"{name}.webp")], check=True)

# ícone da Play Store: 512x512, quadrado cheio (a loja aplica o arredondamento)
STORE.mkdir(parents=True, exist_ok=True)
store_svg = L.OUT / "store.svg"
store_svg.write_text(L.svg(L.BACKGROUND + "\n  " + L.foreground()).replace('viewBox="0 0 108 108"', 'viewBox="18 18 72 72"'))
subprocess.run(["rsvg-convert", "-w", "512", "-h", "512", str(store_svg), "-o", str(STORE / "play_icon_512.png")], check=True)
subprocess.run(["rsvg-convert", "-w", "512", str(L.OUT / "mark.svg"), "-o", str(STORE / "logo_mark.png")], check=True)
print("ok")
