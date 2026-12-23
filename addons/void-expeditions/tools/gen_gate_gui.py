"""
Draws the void gate's screens (the terminal's ring and the pieces shared with the perk choice) out of Thaumcraft's own
obsidian tile, void metal and research sky. Two texture pixels for each pixel of the screen.

Run from the project root (needs Pillow):  python addons/void-expeditions/tools/gen_gate_gui.py
"""
import math, os
from PIL import Image, ImageDraw, ImageFilter

TC = 'src/main/resources/assets/thaumcraft/textures/'
OUT = 'addons/void-expeditions/src/main/resources/assets/voidexpeditions/textures/gui/'
S = 2        # texture pixels per screen pixel
AA = 4       # drawn this much larger, then scaled down
SEGMENTS = 16
OUTER, INNER, ICONS = 124, 88, 107   # radii: ring, horizon, middle of the segments' icons

RIM = (91, 63, 134, 255)
BRASS = (201, 150, 47, 255)
LIT = (255, 208, 112, 255)
DISC = (28, 18, 36, 255)


def tiled(path, size, bright):
    t = Image.open(TC + path).convert('RGBA').crop((0, 0, 16, 16)).resize((32, 32), Image.NEAREST)
    r, g, b, a = t.split()
    t = Image.merge('RGBA', [c.point(lambda v: min(255, int(v * bright))) for c in (r, g, b)] + [a])
    out = Image.new('RGBA', size)
    for x in range(0, size[0], 32):
        for y in range(0, size[1], 32):
            out.paste(t, (x, y))
    return out


def overlay(size, draw_fn):
    """Draws shapes at AA times the size and scales them down, for smooth edges."""
    big = Image.new('RGBA', (size[0] * AA, size[1] * AA))
    draw_fn(ImageDraw.Draw(big), S * AA)
    return big.resize(size, Image.LANCZOS)


def circle(d, k, x, y, r, fill=None, outline=None, w=1.0):
    d.ellipse(((x - r) * k, (y - r) * k, (x + r) * k, (y + r) * k), fill=fill, outline=outline, width=int(w * k))


def portal(r):
    """A round piece of the violet sky with a faint swirl, r in screen pixels."""
    n = 2 * r * S
    sky = Image.open(TC + 'gui/gui_research_back_2.png').convert('RGB').resize((n * 4 // 3,) * 2, Image.LANCZOS).crop((20, 20, 20 + n, 20 + n))
    sky = Image.blend(sky, Image.new('RGB', sky.size, (52, 14, 92)), .45).convert('RGBA')

    def swirl(d, k):
        for a in range(0, 360, 45):
            pts = [(r * k * (1 + math.cos(math.radians(a + t * 3)) * t / 40), r * k * (1 + math.sin(math.radians(a + t * 3)) * t / 40))
                   for t in range(12, 40)]
            d.line(pts, fill=(190, 120, 255, 60), width=2 * k)
    sky.alpha_composite(overlay((n, n), swirl).filter(ImageFilter.GaussianBlur(3)))
    mask = overlay((n, n), lambda d, k: circle(d, k, r, r, r, fill=(255,) * 4)).getchannel('A')
    sky.putalpha(mask)
    return sky


def wedge(k, c, i, outer=OUTER, inner=INNER):
    """The outline of segment i, centred on its angle (segment 0 on top)."""
    a0 = -90 + i * 360 / SEGMENTS
    at = lambda r, a: ((c + r * math.cos(math.radians(a0 + a))) * k, (c + r * math.sin(math.radians(a0 + a))) * k)
    return [at(outer, a) for a in range(-11, 12)] + [at(inner, a) for a in range(11, -12, -1)], [at(inner - 1, -5), at(inner + 5, 0), at(inner - 1, 5)]


def ring():
    c, size = 128, (256 * S, 256 * S)
    out = Image.new('RGBA', size)
    out.alpha_composite(overlay(size, lambda d, k: circle(d, k, c, c, OUTER, fill=(120, 40, 200, 170))).filter(ImageFilter.GaussianBlur(7)))
    out.alpha_composite(portal(INNER + 2), ((c - INNER - 2) * S,) * 2)
    tiles = (tiled('blocks/obsidiantile.png', size, 1.7), tiled('blocks/metal_void.png', size, 1.9))
    for i in range(SEGMENTS):
        mask = overlay(size, lambda d, k: d.polygon(wedge(k, c, i)[0], fill=(255,) * 4)).getchannel('A')
        out.paste(tiles[i % 2], (0, 0), mask)

    def lines(d, k):
        for i in range(SEGMENTS):
            edge, chevron = wedge(k, c, i)
            d.line(edge + edge[:1], fill=RIM, width=k)
            d.polygon(chevron, fill=(122, 63, 181, 255))
            a = math.radians(-90 + i * 360 / SEGMENTS)
            circle(d, k, c + ICONS * math.cos(a), c + ICONS * math.sin(a), 11, DISC, RIM)
        circle(d, k, c, c, INNER, outline=BRASS, w=1.5)
    out.alpha_composite(overlay(size, lines))
    return out


def lit_segment():
    """Segment 0 alight, to be turned to any other: the 64 x 48 at the top middle of the ring's 256 x 256."""
    size = (256 * S, 256 * S)

    def draw(d, k):
        edge, chevron = wedge(k, 128, 0)
        d.polygon(edge, fill=(150, 60, 230, 130))
        d.line(edge + edge[:1], fill=LIT, width=2 * k, joint='curve')
        d.polygon(chevron, fill=(230, 176, 255, 255))
        circle(d, k, 128, 128 - ICONS, 11, DISC, LIT)
    return overlay(size, draw).crop((96 * S, 0, 160 * S, 48 * S))


def plate(w, h):
    out = tiled('blocks/obsidiantile.png', (w * S, h * S), 1.7)
    shade = Image.new('RGBA', out.size)
    d = ImageDraw.Draw(shade)
    d.rectangle((0, 0, w * S - 1, h * S - 1), fill=(10, 4, 18, 150), outline=(18, 10, 26, 255), width=S)
    d.rectangle((S, S, w * S - 1 - S, h * S - 1 - S), outline=RIM, width=S)
    for x in (2, w - 5):
        for y in (2, h - 5):
            d.rectangle((x * S, y * S, (x + 3) * S - 1, (y + 3) * S - 1), fill=BRASS)
    out.alpha_composite(shade)
    return out


def shop_ring():
    """The shop's window: the same gate with a thin ring and lights instead of icons."""
    c, size, outer, inner = 128, (256 * S, 256 * S), 106, 91
    out = Image.new('RGBA', size)
    out.alpha_composite(overlay(size, lambda d, k: circle(d, k, c, c, outer, fill=(120, 40, 200, 170))).filter(ImageFilter.GaussianBlur(7)))
    mask = overlay(size, lambda d, k: circle(d, k, c, c, outer, fill=(255,) * 4)).getchannel('A')
    out.paste(tiled('blocks/obsidiantile.png', size, 1.7), (0, 0), mask)
    out.alpha_composite(portal(inner), ((c - inner) * S,) * 2)

    def lines(d, k):
        for i in range(SEGMENTS):
            edge = wedge(k, c, i, outer, inner)[0]
            d.line(edge + edge[:1], fill=RIM, width=k)
            a = math.radians(-90 + i * 360 / SEGMENTS)
            r = (outer + inner) / 2
            circle(d, k, c + r * math.cos(a), c + r * math.sin(a), 2.5, (122, 63, 181, 255))
        circle(d, k, c, c, inner, outline=BRASS, w=1.5)
    out.alpha_composite(overlay(size, lines))
    return out


def parts():
    """Where each piece is, in screen pixels (half of these), is repeated in GateScreen.java."""
    out = Image.new('RGBA', (1024, 512))
    out.paste(plate(102, 238), (0, 0))
    out.paste(plate(190, 214), (204, 0))
    out.paste(plate(136, 74), (584, 0))
    out.paste(lit_segment(), (584, 148))
    out.paste(portal(42), (712, 148))
    out.paste(overlay((64, 64), lambda d, k: circle(d, k, 16, 16, 15.5, DISC, BRASS)), (584, 244))
    glow = overlay((128, 128), lambda d, k: circle(d, k, 32, 32, 20, (180, 85, 255, 255))).filter(ImageFilter.GaussianBlur(11))
    out.paste(glow, (584, 316))
    return out


if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    ring().save(OUT + 'gate_ring.png')
    shop_ring().save(OUT + 'shop_ring.png')
    parts().save(OUT + 'gate_parts.png')
