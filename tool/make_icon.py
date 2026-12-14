# أيقونة CAPro: عدسة كاميرا بحلقة زرقاء، والنص محوّل لمسارات حتى يطلع نفسه بكل مكان
import os, subprocess, sys, math
from fontTools.ttLib import TTFont
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
from fontTools.pens.boundsPen import BoundsPen

FONT = "/usr/share/fonts/truetype/google-fonts/Poppins-Bold.ttf"
BG = "#0F1115"
RIM = "#1E242E"
BLUE = "#38BDF8"
BLUE_DEEP = "#0EA5E9"
C = 256
RING = 183


# النص كمسار، بعرض محدد ومتمركز
def text_paths(width=232, cy=256):
    font = TTFont(FONT)
    gs = font.getGlyphSet()
    cmap = font.getBestCmap()
    upm = font["head"].unitsPerEm
    parts, x = [], 0
    for word in ("CA", "Pro"):
        glyphs = []
        for ch in word:
            g = cmap[ord(ch)]
            glyphs.append((g, x))
            x += gs[g].width - 8  # تقارب بسيط بين الحروف
        parts.append(glyphs)
    total = x
    s = width / total
    # الارتفاع حسب حرف كبير
    bp = BoundsPen(gs)
    gs[cmap[ord("C")]].draw(bp)
    cap = bp.bounds[3] - bp.bounds[1]
    ox = C - width / 2
    oy = cy + cap * s / 2
    out = []
    for glyphs in parts:
        pen = SVGPathPen(gs)
        for g, gx in glyphs:
            tp = TransformPen(pen, (s, 0, 0, -s, ox + gx * s, oy))
            gs[g].draw(tp)
        out.append(pen.getCommands())
    return out


def squircle(size=512, n=4.2, steps=240):
    r = size / 2
    pts = []
    for i in range(steps):
        t = 2 * math.pi * i / steps
        c, s = math.cos(t), math.sin(t)
        x = r + r * math.copysign(abs(c) ** (2 / n), c)
        y = r + r * math.copysign(abs(s) ** (2 / n), s)
        pts.append(f"{x:.2f},{y:.2f}")
    return "M" + " L".join(pts) + " Z"


def svg(bg=True, barrel=True, ring=True, text=True, flare=True, mono=False, view=None):
    ca, pro = text_paths()
    fx = C + RING * math.cos(math.radians(-45))
    fy = C + RING * math.sin(math.radians(-45))
    vb = view or "0 0 512 512"
    vw, vh = vb.split()[2:]
    o = [f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="{vb}" width="{vw}" height="{vh}">']
    o.append(f"""<defs>
  <radialGradient id="bg" cx="50%" cy="38%" r="70%">
    <stop offset="0" stop-color="#1A1E26"/><stop offset="1" stop-color="{BG}"/>
  </radialGradient>
  <linearGradient id="rim" x1="0.15" y1="0.1" x2="0.85" y2="0.9">
    <stop offset="0" stop-color="#2E3644"/><stop offset="0.5" stop-color="{RIM}"/><stop offset="1" stop-color="#12161C"/>
  </linearGradient>
  <radialGradient id="glass" cx="44%" cy="38%" r="65%">
    <stop offset="0" stop-color="#151B27"/><stop offset="0.7" stop-color="#080A0F"/><stop offset="1" stop-color="#040508"/>
  </radialGradient>
  <linearGradient id="blue" x1="0" y1="0" x2="1" y2="1">
    <stop offset="0" stop-color="{BLUE}"/><stop offset="1" stop-color="{BLUE_DEEP}"/>
  </linearGradient>
  <radialGradient id="flare" cx="50%" cy="50%" r="50%">
    <stop offset="0" stop-color="#FFFFFF" stop-opacity="0.95"/>
    <stop offset="0.25" stop-color="#BFE9FF" stop-opacity="0.55"/>
    <stop offset="1" stop-color="{BLUE}" stop-opacity="0"/>
  </radialGradient>
  <filter id="glow" x="-30%" y="-30%" width="160%" height="160%"><feGaussianBlur stdDeviation="6"/></filter>
  <filter id="soft" x="-30%" y="-30%" width="160%" height="160%"><feGaussianBlur stdDeviation="4"/></filter>
  <clipPath id="sq"><path d="{squircle()}"/></clipPath>
</defs>""")
    if mono:
        # أحادي اللون لأيقونات أندرويد الملونة حسب الخلفية
        o.append(f'<circle cx="{C}" cy="{C}" r="{RING}" fill="none" stroke="#fff" stroke-width="12"/>')
        o.append(f'<path d="{ca}" fill="#fff"/><path d="{pro}" fill="#fff"/>')
        o.append("</svg>")
        return "\n".join(o)
    if bg:
        o.append(f'<path d="{squircle()}" fill="url(#bg)"/>')
        # لمعة خفيفة على حافة الخلفية العلوية
        o.append(f'<g clip-path="url(#sq)"><ellipse cx="256" cy="-40" rx="420" ry="150" fill="#FFFFFF" opacity="0.035"/></g>')
    if barrel:
        o.append(f'<circle cx="{C}" cy="{C + 6}" r="200" fill="#000" opacity="0.45" filter="url(#glow)"/>')
        o.append(f'<circle cx="{C}" cy="{C}" r="196" fill="url(#rim)"/>')
        o.append(f'<circle cx="{C}" cy="{C}" r="196" fill="none" stroke="#3A4352" stroke-opacity="0.6" stroke-width="1.5"/>')
        o.append(f'<circle cx="{C}" cy="{C}" r="172" fill="#0A0C10"/>')
        for r, a in ((168, 0.9), (161, 0.7), (154, 0.5)):
            o.append(f'<circle cx="{C}" cy="{C}" r="{r}" fill="none" stroke="#262E3A" stroke-opacity="{a}" stroke-width="2"/>')
        o.append(f'<circle cx="{C}" cy="{C}" r="148" fill="url(#glass)"/>')
        # انعكاس الزجاج
        o.append(f'<path d="M150,190 A120,120 0 0 1 290,118" fill="none" stroke="#FFFFFF" stroke-opacity="0.07" stroke-width="14" stroke-linecap="round"/>')
        o.append(f'<circle cx="330" cy="330" r="34" fill="{BLUE}" opacity="0.05" filter="url(#glow)"/>')
    if ring:
        o.append(f'<circle cx="{C}" cy="{C}" r="{RING}" fill="none" stroke="{BLUE}" stroke-width="10" opacity="0.55" filter="url(#glow)"/>')
        o.append(f'<circle cx="{C}" cy="{C}" r="{RING}" fill="none" stroke="url(#blue)" stroke-width="5"/>')
    if text:
        o.append(f'<path d="{pro}" fill="{BLUE}" opacity="0.6" filter="url(#soft)"/>')
        o.append(f'<path d="{ca}" fill="#FFFFFF"/>')
        o.append(f'<path d="{pro}" fill="{BLUE}"/>')
    if flare:
        o.append(f'<g transform="translate({fx:.1f},{fy:.1f})">')
        o.append('<circle r="46" fill="url(#flare)"/>')
        # أشعة متقاطعة رفيعة
        for ang, ln, w in ((0, 52, 2.6), (90, 52, 2.6), (45, 26, 1.6), (135, 26, 1.6)):
            o.append(f'<path d="M{-ln},0 L0,{-w} L{ln},0 L0,{w} Z" fill="#FFFFFF" opacity="0.95" transform="rotate({ang})"/>')
        o.append('<circle r="5.5" fill="#FFFFFF"/>')
        o.append("</g>")
    o.append("</svg>")
    return "\n".join(o)


def png(svg_text, path, size):
    tmp = path + ".svg"
    open(tmp, "w").write(svg_text)
    subprocess.run(["rsvg-convert", "-w", str(size), "--keep-aspect-ratio", tmp, "-o", path], check=True)
    os.remove(tmp)


if __name__ == "__main__":
    root = sys.argv[1]
    design = os.path.join(root, "design")
    res = os.path.join(root, "android/app/src/main/res")
    os.makedirs(design, exist_ok=True)
    full = svg()
    open(os.path.join(design, "capro-icon.svg"), "w").write(full)
    png(full, os.path.join(design, "capro-icon-1024.png"), 1024)

    # أندرويد: الأيقونة القديمة، والمتكيفة بمقدمة على مساحة 108
    for d, s in {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}.items():
        folder = os.path.join(res, f"mipmap-{d}")
        png(full, os.path.join(folder, "ic_launcher.png"), s)
        round_svg = full.replace(f'd="{squircle()}" fill="url(#bg)"', 'd="M0,256 A256,256 0 1 0 512,256 A256,256 0 1 0 0,256 Z" fill="url(#bg)"')
        png(round_svg, os.path.join(folder, "ic_launcher_round.png"), s)
        # المقدمة: العدسة كاملة داخل المنطقة الآمنة
        fg = svg(bg=False, view="-115 -115 742 742")
        png(fg, os.path.join(folder, "ic_launcher_foreground.png"), s * 9 // 4)
        png(svg(mono=True, view="-115 -115 742 742"), os.path.join(folder, "ic_launcher_mono.png"), s * 9 // 4)

    # داخل التطبيق وشاشة البداية
    nodpi = os.path.join(res, "drawable-nodpi")
    os.makedirs(nodpi, exist_ok=True)
    png(full, os.path.join(nodpi, "capro_icon.png"), 384)
    png(svg(bg=False, ring=False, text=False, flare=False, view="40 40 432 432"), os.path.join(nodpi, "capro_lens.png"), 720)
    png(svg(bg=False, barrel=False, ring=False, flare=False, view="120 200 272 112"), os.path.join(nodpi, "capro_text.png"), 816)

    # آيفون وآيباد
    png(full.replace(f'<path d="{squircle()}" fill="url(#bg)"/>', '<rect width="512" height="512" fill="url(#bg)"/>'),
        os.path.join(root, "ios/CAPro/Assets.xcassets/AppIcon.appiconset/AppIcon.png"), 1024)
    print("done")
