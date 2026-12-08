"""Desenha a logo do Pop Tubes em SVG (viewBox 108, padrão do ícone adaptativo) e renderiza prévias."""
import subprocess
from pathlib import Path

OUT = Path(__file__).resolve().parent / "build"
OUT.mkdir(exist_ok=True)

PINK = ("#FF8CC6", "#FF4FA3", "#C2186F")
CYAN = ("#9EF3FF", "#26C6DA", "#00838F")
YELLOW = ("#FFF59D", "#FDD835", "#E0A800")
GREEN = ("#C5F58A", "#7CD33B", "#3E8E12")

BALL_R = 6.1
TUBE_W = 15.6
CENTERS = [32.6, 54.0, 75.4]
TUBE_TOP = 45.0
TUBE_BOTTOM = 86.0


def ball_gradient(gid, colors):
    light, mid, dark = colors
    return f'''<radialGradient id="{gid}" cx="0.35" cy="0.32" r="0.75">
      <stop offset="0" stop-color="{light}"/><stop offset="0.55" stop-color="{mid}"/><stop offset="1" stop-color="{dark}"/>
    </radialGradient>'''


def ball(cx, cy, gid, r=BALL_R):
    return (f'<circle cx="{cx:.2f}" cy="{cy:.2f}" r="{r:.2f}" fill="url(#{gid})"/>'
            f'<ellipse cx="{cx - r * 0.33:.2f}" cy="{cy - r * 0.40:.2f}" rx="{r * 0.30:.2f}" ry="{r * 0.20:.2f}" fill="#FFFFFF" fill-opacity="0.75"/>')


def tube_path(cx):
    l, r = cx - TUBE_W / 2, cx + TUBE_W / 2
    rad = TUBE_W / 2
    return (f"M{l:.2f},{TUBE_TOP} L{l:.2f},{TUBE_BOTTOM - rad:.2f} "
            f"A{rad:.2f},{rad:.2f} 0 0 0 {r:.2f},{TUBE_BOTTOM - rad:.2f} L{r:.2f},{TUBE_TOP}")


def sparkle(cx, cy, s, opacity=1.0):
    k = s * 0.22
    return (f'<path d="M{cx},{cy - s} L{cx + k},{cy - k} L{cx + s},{cy} L{cx + k},{cy + k} '
            f'L{cx},{cy + s} L{cx - k},{cy + k} L{cx - s},{cy} L{cx - k},{cy - k} Z" fill="#FFFFFF" fill-opacity="{opacity}"/>')


def slot_y(i):
    return TUBE_BOTTOM - 2.4 - BALL_R - i * (BALL_R * 2 + 0.9)


SCALE = 0.84  # mantém tudo dentro da área segura do ícone adaptativo (círculo de raio ~33)


def foreground(with_glow=True):
    return f'<g transform="translate(54 54.4) scale({SCALE}) translate(-54 -54.4)">\n  ' + _foreground(with_glow) + '\n  </g>'


def _foreground(with_glow=True):
    parts = []
    if with_glow:
        parts.append('<circle cx="54" cy="31" r="15" fill="url(#glow)"/>')
    tubes = {0: ["p", "c", "p"], 1: ["y", "y", "y"], 2: ["c", "p", "c"]}
    for t, cx in enumerate(CENTERS):
        parts.append(f'<path d="{tube_path(cx)} Z" fill="#FFFFFF" fill-opacity="0.13"/>')
        for i, g in enumerate(tubes[t]):
            parts.append(ball(cx, slot_y(i), g))
        parts.append(f'<path d="{tube_path(cx)}" fill="none" stroke="#FFFFFF" stroke-width="2.3" '
                     f'stroke-linecap="round" stroke-linejoin="round" stroke-opacity="0.95"/>')
    # a 4ª bola amarela "pulando" para completar o tubo do meio
    parts.append(ball(54, 32.5, "y", r=BALL_R * 1.05))
    parts.append(sparkle(40.5, 29, 3.6))
    parts.append(sparkle(68, 26, 4.4))
    parts.append(sparkle(64.5, 38, 2.2, 0.85))
    parts.append(sparkle(44, 39, 1.8, 0.7))
    return "\n  ".join(parts)


DEFS = f'''<defs>
    <linearGradient id="bg" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0" stop-color="#8A3FFC"/><stop offset="0.55" stop-color="#4A1FA8"/><stop offset="1" stop-color="#1E0F45"/>
    </linearGradient>
    <radialGradient id="glow" cx="0.5" cy="0.5" r="0.5">
      <stop offset="0" stop-color="#FFE57F" stop-opacity="0.55"/><stop offset="1" stop-color="#FFE57F" stop-opacity="0"/>
    </radialGradient>
    <radialGradient id="halo" cx="0.5" cy="0.42" r="0.6">
      <stop offset="0" stop-color="#FF4FA3" stop-opacity="0.45"/><stop offset="1" stop-color="#FF4FA3" stop-opacity="0"/>
    </radialGradient>
    {ball_gradient("p", PINK)}
    {ball_gradient("c", CYAN)}
    {ball_gradient("y", YELLOW)}
  </defs>'''

BACKGROUND = '<rect width="108" height="108" fill="url(#bg)"/>\n  <rect width="108" height="108" fill="url(#halo)"/>'


def svg(body, clip=None):
    clip_open = clip_close = ""
    box = "0 0 108 108"
    if clip == "circle":  # como um launcher com máscara redonda mostra o ícone
        box = "18 18 72 72"
        clip_open, clip_close = '<clipPath id="m"><circle cx="54" cy="54" r="36"/></clipPath><g clip-path="url(#m)">', "</g>"
    if clip == "squircle":
        box = "18 18 72 72"
        clip_open, clip_close = '<clipPath id="m"><rect x="18" y="18" width="72" height="72" rx="16"/></clipPath><g clip-path="url(#m)">', "</g>"
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="{box}" width="108" height="108">\n  {DEFS}\n  {clip_open}{body}{clip_close}\n</svg>\n'


full = BACKGROUND + "\n  " + foreground()
(OUT / "icon_full.svg").write_text(svg(full))
(OUT / "icon_circle.svg").write_text(svg(full, "circle"))
(OUT / "icon_squircle.svg").write_text(svg(full, "squircle"))
(OUT / "foreground.svg").write_text(svg(foreground()))
# marca para usar dentro do app (sem fundo), recortada só na área útil
mark = foreground()
(OUT / "mark.svg").write_text(
    f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="20 14 68 76" width="68" height="76">\n  {DEFS}\n  {mark}\n</svg>\n')

for name, size in [("icon_circle", 512), ("icon_squircle", 512), ("icon_full", 512), ("mark", 400)]:
    subprocess.run(["rsvg-convert", "-w", str(size), str(OUT / f"{name}.svg"), "-o", str(OUT / f"{name}.png")], check=True)

# folha de prévia: ícone em tamanhos reais de launcher (48, 72, 96 px) e grande
subprocess.run(["convert", "-size", "860x300", "xc:#1b1b1f",
                "(", str(OUT / "icon_circle.png"), "-resize", "256x256", ")", "-geometry", "+20+22", "-composite",
                "(", str(OUT / "icon_squircle.png"), "-resize", "256x256", ")", "-geometry", "+296+22", "-composite",
                "(", str(OUT / "icon_circle.png"), "-resize", "144x144", ")", "-geometry", "+572+78", "-composite",
                "(", str(OUT / "icon_circle.png"), "-resize", "96x96", ")", "-geometry", "+732+102", "-composite",
                "(", str(OUT / "icon_circle.png"), "-resize", "48x48", ")", "-geometry", "+800+250", "-composite",
                str(OUT / "preview.png")], check=True)
print("ok")
