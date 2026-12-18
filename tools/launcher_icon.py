"""Usage: python3 tools/launcher_icon.py app/src/main/res  (needs Pillow; writes a preview sheet to build/)

Daily Yoga launcher icon: a seated meditator in front of a rising sun, on a lotus.

Shapes are built once as absolute M/L/C/Z paths on the 108x108 adaptive-icon grid, then
written as VectorDrawables and rasterised with PIL for previews and the Play Store PNG.
"""
import math, sys
from PIL import Image, ImageDraw, ImageChops

OUT_RES = sys.argv[1] if len(sys.argv) > 1 else None  # e.g. app/src/main/res
PREVIEW = "build/launcher-icon-preview"

# ---------------------------------------------------------------- palette
BG_TOP, BG_BOTTOM = "#3F6E57", "#1E3B2E"
SUN_IN, SUN_OUT = "#FFE3A3", "#F4A85E"
FIGURE = "#1F3D2E"
PETAL_BACK, PETAL_FRONT = "#F29C86", "#FFF3E6"
PETAL_LINE = "#E9A792"


# ---------------------------------------------------------------- path helpers
def fmt(v):
    s = f"{v:.2f}".rstrip("0").rstrip(".")
    return "0" if s in ("-0", "") else s


class Path:
    def __init__(self, tf=None):
        self.tf = tf or (lambda x, y: (x, y))
        self.d = []      # path data tokens
        self.subs = []   # flattened polygons for rasterising
        self.cur = None

    def M(self, x, y):
        x, y = self.tf(x, y)
        self.d.append(f"M{fmt(x)},{fmt(y)}"); self.subs.append([(x, y)]); self.cur = (x, y); return self

    def L(self, x, y):
        x, y = self.tf(x, y)
        self.d.append(f"L{fmt(x)},{fmt(y)}"); self.subs[-1].append((x, y)); self.cur = (x, y); return self

    def C(self, x1, y1, x2, y2, x, y):
        (x1, y1), (x2, y2), (x, y) = self.tf(x1, y1), self.tf(x2, y2), self.tf(x, y)
        self.d.append(f"C{fmt(x1)},{fmt(y1)} {fmt(x2)},{fmt(y2)} {fmt(x)},{fmt(y)}")
        x0, y0 = self.cur
        for i in range(1, 25):
            t = i / 24; u = 1 - t
            self.subs[-1].append((u**3*x0 + 3*u*u*t*x1 + 3*u*t*t*x2 + t**3*x,
                                  u**3*y0 + 3*u*u*t*y1 + 3*u*t*t*y2 + t**3*y))
        self.cur = (x, y); return self

    def Z(self):
        self.d.append("Z"); return self

    def circle(self, cx, cy, r):
        k = 0.5523 * r
        tf, self.tf = self.tf, (lambda x, y: (x, y))
        cx, cy = tf(cx, cy); r *= FIG_K if tf is fig_tf else 1; k = 0.5523 * r
        self.M(cx, cy - r)
        self.C(cx + k, cy - r, cx + r, cy - k, cx + r, cy)
        self.C(cx + r, cy + k, cx + k, cy + r, cx, cy + r)
        self.C(cx - k, cy + r, cx - r, cy + k, cx - r, cy)
        self.C(cx - r, cy - k, cx - k, cy - r, cx, cy - r)
        self.tf = tf
        return self.Z()

    def data(self):
        return "".join(self.d)


def mirror_pts(pts, cx=54):
    return [(2 * cx - x, y) for x, y in pts]


def petal(p, base, tip, width, bulge=0.55):
    """Pointed almond petal from base to tip."""
    (bx, by), (tx, ty) = base, tip
    dx, dy = tx - bx, ty - by
    ln = math.hypot(dx, dy); nx, ny = -dy / ln * width, dx / ln * width
    p.M(bx, by)
    p.C(bx + nx + dx * 0.15, by + ny + dy * 0.15, tx + nx * bulge - dx * 0.25, ty + ny * bulge - dy * 0.25, tx, ty)
    p.C(tx - nx * bulge - dx * 0.25, ty - ny * bulge - dy * 0.25, bx - nx + dx * 0.15, by - ny + dy * 0.15, bx, by)
    return p.Z()


# ---------------------------------------------------------------- shapes
SUN_C, SUN_R = (54, 47.5), 23.5
FIG_K = 0.8


def fig_tf(x, y):
    """Figure is drawn at a larger design size, then scaled to sit inside the sun."""
    return 54 + (x - 54) * FIG_K, 31.6 + (y - 28) * FIG_K


def sun():
    return Path().circle(*SUN_C, SUN_R)


def figure():
    """Seated figure, hands resting on knees. One closed outline, mirrored, plus the head."""
    right = [  # (cmd, points...) going clockwise from the neck down the right side
        ("L", (56.6, 40.6)),
        ("C", (59.5, 41.0), (62.2, 41.9), (63.4, 44.0)),          # shoulder
        ("C", (65.4, 47.6), (66.9, 53.5), (68.6, 58.4)),          # upper arm to elbow
        ("C", (69.8, 61.6), (71.7, 63.8), (73.6, 65.0)),          # forearm to hand
        ("C", (76.6, 66.6), (78.6, 68.6), (77.6, 70.8)),          # knee
        ("C", (76.6, 73.0), (70.0, 73.8), (62.0, 73.6)),          # shin underside
        ("C", (58.6, 73.5), (56.0, 73.8), (54.0, 74.4)),
    ]
    p = Path(fig_tf).M(54, 40.2)
    for cmd, *pts in right:
        flat = [c for pt in pts for c in pt]
        getattr(p, cmd)(*flat)
    # left side: mirror, reversed order
    left = []
    pts_chain = [(54, 40.2)]
    for cmd, *pts in right:
        pts_chain.append(pts)
    # Walk the right chain backwards to build the mirrored left side.
    segs = right[::-1]
    ends = [(54, 40.2)] + [s[-1] for s in right]
    ends = ends[::-1]  # from bottom end back to neck
    for i, (cmd, *pts) in enumerate(segs):
        target = ends[i + 1]
        if cmd == "L":
            p.L(*mirror_pts([target])[0])
        else:
            c1, c2, _ = pts
            m = mirror_pts([c2, c1, target])
            p.C(m[0][0], m[0][1], m[1][0], m[1][1], m[2][0], m[2][1])
    p.Z()
    # gaps between arms and torso, cut out with evenOdd
    hole = [(60.8, 48.0), (62.6, 51.0, 64.0, 55.5, 65.4, 59.8), (66.0, 61.4, 66.6, 62.4, 67.0, 63.0),
            (64.5, 63.3, 62.3, 63.1, 60.6, 62.6), (59.6, 60.0, 58.9, 57.0, 59.0, 54.0), (59.1, 51.5, 59.8, 49.5, 60.8, 48.0)]
    for flip in (False, True):
        f = (lambda x: 108 - x) if flip else (lambda x: x)
        p.M(f(hole[0][0]), hole[0][1])
        for c in hole[1:]:
            p.C(f(c[0]), c[1], f(c[2]), c[3], f(c[4]), c[5])
        p.Z()
    head = Path(fig_tf).circle(54, 33.4, 5.4)
    return p, head


def lotus(dy=0.0):
    tf = lambda x, y: (x, y + dy)
    back, front, lines = Path(tf), Path(tf), Path(tf)
    for base, tip, w in [((50, 84), (24.5, 65.5), 5.2), ((58, 84), (83.5, 65.5), 5.2),
                         ((52, 84), (33.5, 60.5), 6.0), ((56, 84), (74.5, 60.5), 6.0)]:
        petal(back, base, tip, w)
    # front: the bowl the figure sits in, plus two low side petals
    front.M(37.5, 67.8)
    front.C(44.0, 71.6, 64.0, 71.6, 70.5, 67.8)
    front.C(68.8, 77.6, 61.5, 84.6, 54.0, 84.6)
    front.C(46.5, 84.6, 39.2, 77.6, 37.5, 67.8).Z()
    for base, tip, w in [((50.5, 84.2), (29.0, 71.5), 4.6), ((57.5, 84.2), (79.0, 71.5), 4.6)]:
        petal(front, base, tip, w)
    lines.M(54, 71.6).C(52.9, 75.5, 52.9, 80.0, 54, 84.0).C(55.1, 80.0, 55.1, 75.5, 54, 71.6).Z()
    return back, front, lines


# ---------------------------------------------------------------- writers
def vector(paths, extra_ns=False):
    ns = ' xmlns:aapt="http://schemas.android.com/aapt"' if extra_ns else ""
    body = "\n".join(paths)
    return f'''<?xml version="1.0" encoding="utf-8"?>
<!-- Daily Yoga launcher icon: generated by tools/launcher_icon.py, edit that instead. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"{ns}
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
{body}
</vector>
'''


def solid(path, color, even_odd=False, alpha=None):
    ft = '\n        android:fillType="evenOdd"' if even_odd else ""
    al = f'\n        android:fillAlpha="{alpha}"' if alpha is not None else ""
    return f'''    <path
        android:fillColor="{color}"{ft}{al}
        android:pathData="{path.data()}" />'''


def gradient(path, kind, stops, **geo):
    g = " ".join(f'android:{k}="{fmt(v)}"' for k, v in geo.items())
    items = "\n".join(f'                <item android:color="{c}" android:offset="{o}" />' for o, c in stops)
    return f'''    <path android:pathData="{path.data()}">
        <aapt:attr name="android:fillColor">
            <gradient android:type="{kind}" {g}>
{items}
            </gradient>
        </aapt:attr>
    </path>'''


# ---------------------------------------------------------------- raster preview
S = 8  # supersampling


def mask(path, size, even_odd=False):
    m = Image.new("L", (size * S, size * S), 0)
    k = size * S / 108
    for sub in path.subs:
        one = Image.new("L", m.size, 0)
        ImageDraw.Draw(one).polygon([(x * k, y * k) for x, y in sub], fill=255)
        m = ImageChops.logical_xor(m.convert("1"), one.convert("1")).convert("L") if even_odd else ImageChops.lighter(m, one)
    return m


def hex2rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


def lerp_img(size, c0, c1, radial=False, center=(54, 54), radius=54, y0=0, y1=108):
    w = size * S
    if radial:
        g = Image.radial_gradient("L")  # 0 at centre, 255 at r=128 of 256
        k = w / 108
        scale = radius * k * 2 / 256 * 2
        g = g.resize((int(256 * scale / 2), int(256 * scale / 2)))
        full = Image.new("L", (w, w), 255)
        full.paste(g, (int(center[0] * k - g.width / 2), int(center[1] * k - g.height / 2)))
        g = full
    else:
        g = Image.linear_gradient("L").resize((w, int(w * (y1 - y0) / 108)))
        full = Image.new("L", (w, w), 0)
        full.paste(g, (0, int(y0 * w / 108)))
        full.paste(255, (0, int(y1 * w / 108), w, w))
        g = full
    a, b = Image.new("RGB", (w, w), hex2rgb(c0)), Image.new("RGB", (w, w), hex2rgb(c1))
    return Image.composite(b, a, g)


def render(layers, size):
    img = Image.new("RGB", (size * S, size * S))
    for fill, path, eo in layers:
        src = fill if isinstance(fill, Image.Image) else Image.new("RGB", img.size, hex2rgb(fill))
        img = Image.composite(src, img, mask(path, size, eo))
    return img.resize((size, size), Image.LANCZOS)


# ---------------------------------------------------------------- build
def build():
    bg = Path().M(0, 0).L(108, 0).L(108, 108).L(0, 108).Z()
    halo = Path().circle(SUN_C[0], SUN_C[1], SUN_R + 5.5)
    s = sun()
    body, head = figure()
    back, front, lines = lotus()

    background_xml = vector([gradient(bg, "linear", [(0, BG_TOP), (1, BG_BOTTOM)], startX=54, startY=0, endX=54, endY=108)], True)
    foreground_xml = vector([
        solid(halo, SUN_IN, alpha="0.14"),
        gradient(s, "radial", [(0, SUN_IN), (1, SUN_OUT)], centerX=54, centerY=38, gradientRadius=32),
        solid(back, PETAL_BACK),
        solid(body, FIGURE, even_odd=True),
        solid(head, FIGURE),
        solid(front, PETAL_FRONT),
        solid(lines, PETAL_LINE),
    ], True)
    # Themed (monochrome) icon: the system tints it, so only shape matters. Sun ring + figure + lotus.
    ring = Path().circle(*SUN_C, SUN_R)
    ring_inner = Path().circle(*SUN_C, SUN_R - 2.6)
    sun_ring = Path(); sun_ring.d = ring.d + ring_inner.d; sun_ring.subs = ring.subs + ring_inner.subs
    # Lotus drops a little so the tinted silhouette keeps a gap between figure and flower.
    _, mono_front, _ = lotus(dy=2.6)
    mono_xml = vector([
        solid(sun_ring, "#FFFFFFFF", even_odd=True),
        solid(body, "#FFFFFFFF", even_odd=True),
        solid(head, "#FFFFFFFF"),
        solid(mono_front, "#FFFFFFFF"),
    ])

    def layers(size):
        return [
            (lerp_img(size, BG_TOP, BG_BOTTOM), bg, False),
            (Image.blend(lerp_img(size, BG_TOP, BG_BOTTOM), Image.new("RGB", (size * S,) * 2, hex2rgb(SUN_IN)), 0.14), halo, False),
            (lerp_img(size, SUN_IN, SUN_OUT, radial=True, center=(54, 38), radius=32), s, False),
            (PETAL_BACK, back, False), (FIGURE, body, True), (FIGURE, head, False),
            (PETAL_FRONT, front, False), (PETAL_LINE, lines, False),
        ]

    return background_xml, foreground_xml, mono_xml, layers, (sun_ring, mono_front, body, head)


if __name__ == "__main__":
    import os
    bgx, fgx, monox, layers, mono_shapes = build()
    os.makedirs(PREVIEW, exist_ok=True)
    full = render(layers(432), 432)
    # Launcher masks: circle and squircle-ish rounded square, cropped to the 72dp visible area.
    vis = full.crop((72, 72, 360, 360))
    circ = Image.new("L", vis.size, 0); ImageDraw.Draw(circ).ellipse((0, 0) + vis.size, fill=255)
    sq = Image.new("L", vis.size, 0); d = ImageDraw.Draw(sq); W = vis.size[0]; r = 70
    d.rectangle((r, 0, W - r, W), fill=255); d.rectangle((0, r, W, W - r), fill=255)
    for cx, cy in ((0, 0), (W - 2 * r, 0), (0, W - 2 * r), (W - 2 * r, W - 2 * r)): d.ellipse((cx, cy, cx + 2 * r, cy + 2 * r), fill=255)
    sheet = Image.new("RGB", (288 * 3 + 80 + 96 + 48, 300), "#EEEEEE")
    sheet.paste(vis, (10, 6), circ); sheet.paste(vis, (308, 6), sq)
    # monochrome preview, tinted like a themed icon
    mono = Image.new("RGB", (432 * S // 4,) * 2, "#D9E7D6")
    mm = Image.new("L", (432 * S,) * 2, 0)
    for i, shp in enumerate(mono_shapes):
        mm = ImageChops.lighter(mm, mask(shp, 432, even_odd=i in (0, 2)))
    mm = mm.resize(mono.size)
    mono = Image.composite(Image.new("RGB", mono.size, "#2E4A33"), mono, mm).resize((432, 432), Image.LANCZOS).crop((72, 72, 360, 360))
    sheet.paste(mono, (606, 6), circ)
    small = vis.resize((48, 48), Image.LANCZOS)
    cm = circ.resize((48, 48), Image.LANCZOS)
    sheet.paste(small, (606 + 300, 20), cm)
    sheet.paste(vis.resize((96, 96), Image.LANCZOS), (606 + 300, 90), circ.resize((96, 96), Image.LANCZOS))
    sheet.save(f"{PREVIEW}/logo_sheet.png")
    if OUT_RES:
        open(f"{OUT_RES}/drawable/ic_launcher_background.xml", "w").write(bgx)
        open(f"{OUT_RES}/drawable/ic_launcher_foreground.xml", "w").write(fgx)
        open(f"{OUT_RES}/drawable/ic_launcher_monochrome.xml", "w").write(monox)
        # Play Store icon: 512x512, full bleed (Play applies its own mask).
        play = render(layers(512 * 108 // 72), 512 * 108 // 72)
        o = (play.width - 512) // 2
        play.crop((o, o, o + 512, o + 512)).save(f"{OUT_RES}/../ic_launcher-playstore.png")
    print("ok")
