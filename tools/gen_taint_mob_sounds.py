"""Synthesises the voices and attacks of the tainted hosts, with the same tools as the dungeon sounds: no samples.

Usage: python3 tools/gen_taint_mob_sounds.py [host...]   (needs numpy, scipy and ffmpeg)

All are mono, so the game fades them with distance. The warnings last as long as the WARN phase of each mob and swell
towards its end, so that the blow can be timed by ear.
"""

import sys

import numpy as np

import gen_dungeon_sounds as g
from gen_dungeon_sounds import (N, ad, bp, crackle, curve, gcurve, grains, hp, lp, mix, nb, noise, norm, osc, put, ribs, rock, sat,
                                slap, squelch, suck, tear, tok, verb, voice, wet)

THROAT = [(430, 90, 1), (820, 130, 0.7), (2100, 260, 0.22)]
GAPE = [(680, 130, 1), (1180, 190, 0.8), (2600, 320, 0.35)]


def growl(d, f, formants, rough=0.5, breath=0.3, drive=1.8, env=None):
    """A dead throat: a voice whose pitch shakes, torn by a slow flutter of loose flesh."""
    n = N(d)
    f0 = gcurve(n, f) * (1 + 0.035 * noise(n, 3, 28))
    flap = 1 - rough + rough * np.abs(noise(n, 14, 48))
    y = voice(f0, n, formants, 40, False, breath) * flap
    return sat(norm(y * curve(n, env or [(0, 0), (d * 0.12, 1), (d * 0.6, 0.8), (d, 0)])), drive)


def two(d, f, formants, **k):
    """Both halves of the split throat at once, a sour interval apart."""
    return growl(d, f, formants, **k) + 0.6 * growl(d, [(t, q * 1.43) for t, q in f], [(a * 1.18, b, c) for a, b, c in formants], **k)


def hiss(d, a, b, env, rasp=0.6):
    n = N(d)
    y = noise(n, a, b, -2) * (1 - rasp + rasp * np.abs(noise(n, 25, 90)))
    return y / y.std() * 0.3 * curve(n, env)


def chitter(d, f, rate, env=None):
    """Many small hard legs, or finger nails, tapping out of step."""
    y = np.zeros(N(d + 0.1))
    e = curve(N(d), env or [(0, 0.5), (d * 0.3, 1), (d, 0.3)])
    t = 0.0
    while t < d:
        put(y, tok([f, f * 1.7, f * 2.9], 0.004, 0.8, rng_u(0.8, 1.35)), t, e[min(int(t * g.SR), N(d) - 1)] * rng_u(0.35, 1))
        t += rng_u(0.4, 1.7) / rate
    return y


def rng_u(a, b):
    return g.rng.uniform(a, b)


def joints(d, m):
    """Joints giving way, closer and closer together."""
    return mix(d + 0.5, *((ribs(3, 0.005), d * (1 - (1 - i / m) ** 1.5), 0.5 + 0.5 * i / m) for i in range(m)))


def earth(d, env, f=160):
    """Soil pushed from below: a low body, clods and grit."""
    n = N(d)
    e = curve(n, env)
    y = noise(n, 35, f, -3) * 0.5 * e * (0.6 + 0.4 * np.abs(noise(n, 6, 22))) + crackle(n, 130, 400, 3800, e) * 0.55
    for _ in range(int(d * 14)):
        t = rng_u(0, d * 0.95)
        put(y, lp(rock(0.03, rng_u(180, 420), 0.7), 1600), t, 0.35 * e[int(t * g.SR)])
    return y


# ---- The split zombie: 28 ticks of warning, bites every 8 ticks ----


def zombie_idle():
    d = rng_u(1.0, 1.4)
    p = rng_u(62, 80)
    return mix(d + 0.2, (two(d, [(0, p), (d * 0.35, p * 1.25), (d, p * 0.78)], THROAT), 0, 0.8), (squelch(0.3, 420), rng_u(0.1, 0.5), 0.12))


def zombie_hurt():
    p = rng_u(105, 125)
    return mix(0.6, (two(0.45, [(0, p), (0.08, p * 1.5), (0.45, p * 0.7)], GAPE, env=[(0, 0), (0.02, 1), (0.2, 0.7), (0.45, 0)]), 0, 0.8),
               (squelch(0.18, 520), 0, 0.3))


def zombie_death():
    return mix(1.9, (two(1.4, [(0, 120), (0.2, 135), (1.4, 42)], GAPE, rough=0.7, env=[(0, 0), (0.04, 1), (0.5, 0.8), (1.4, 0)]), 0, 0.8),
               (tear(0.35, 300), 0.35, 0.4), (slap(70, 0.08), 1.05, 1.0), (grains(0.45, [(0, 420), (0.45, 170)], 260), 1.08, 0.4))


def zombie_warn():
    d = 1.4
    roar = two(d, [(0, 58), (0.35, 74), (1.15, 150), (d, 172)], GAPE, rough=0.55, drive=2.6, env=[(0, 0), (0.3, 0.25), (1.05, 0.9), (1.33, 1), (d, 0)])
    return mix(d + 0.35, (tear(0.4, 340), 0, 0.75), (joints(0.55, 7), 0.05, 0.8), (slap(75, 0.06), 0.02, 0.6), (verb(roar, 0.5, 0.25), 0, 0.85))


def zombie_charge():
    y = two(0.65, [(0, 165), (0.2, 185), (0.65, 120)], GAPE, rough=0.7, drive=2.8, env=[(0, 0), (0.03, 1), (0.45, 0.9), (0.65, 0)])
    return mix(0.8, (y, 0, 0.8), *((slap(85, 0.035), t, 0.7) for t in (0.0, 0.17, 0.34, 0.5)))


def zombie_chew():
    return mix(0.42, (slap(92, 0.05), 0, 0.9), (ribs(5, 0.005), 0.006, 0.8), (grains(0.2, [(0, 620), (0.2, 300)], 420), 0.015, 0.7),
               (suck(0.13, 240, 760), 0.17, 0.5))


def zombie_spit():
    n = N(0.5)
    belch = growl(0.4, [(0, 70), (0.12, 95), (0.4, 60)], THROAT, rough=0.85, drive=3, env=[(0, 0), (0.02, 1), (0.25, 0.8), (0.4, 0)])
    return mix(0.75, (suck(0.1, 200, 900), 0, 0.6), (belch, 0.07, 0.9), (slap(110, 0.05, 1.2), 0.09, 1),
               (hp(noise(n, 500, 5000, -4), 400) * ad(n, 0.01, 0.07), 0.09, 0.3), (grains(0.35, [(0, 900), (0.35, 420)], 300), 0.12, 0.5))


# ---- The centipede silverfish: digs for 10 ticks, shakes the ground for 28 ----


def silverfish_idle():
    d = rng_u(0.5, 0.8)
    return mix(d + 0.2, (chitter(d, 1500, 34), 0, 0.7), (hiss(d, 2400, 7000, [(0, 0), (d * 0.4, 0.6), (d, 0)]), 0, 0.35),
               (squelch(0.12, 900, 0.6), d * 0.5, 0.15))


def squeal(d, p):
    n = N(d)
    f = gcurve(n, [(0, p), (d * 0.2, p * 1.45), (d, p * 0.6)]) * (1 + 0.05 * noise(n, 20, 70))
    return sat(norm((osc(f, n) + 0.6 * osc(f * 1.51, n) + 0.5 * nb(f * 2, 500, n)) * curve(n, [(0, 0), (0.015, 1), (d * 0.6, 0.6), (d, 0)])), 2)


def silverfish_hurt():
    return mix(0.4, (squeal(0.24, rng_u(820, 960)), 0, 0.5), (chitter(0.15, 1700, 60), 0.03, 0.6), (squelch(0.1, 800), 0, 0.35))


def silverfish_death():
    return mix(1.1, (squeal(0.55, 900), 0, 0.5), (chitter(0.7, 1300, 30, [(0, 1), (0.7, 0.15)]), 0.15, 0.7), (slap(130, 0.04), 0.5, 0.7),
               (grains(0.3, [(0, 700), (0.3, 300)], 260), 0.5, 0.4))


def silverfish_dig():
    d = 0.55
    return mix(d + 0.15, (earth(d, [(0, 0.2), (0.12, 1), (0.4, 0.8), (d, 0)], 220), 0, 0.9), (chitter(0.4, 1200, 45), 0, 0.35))


def silverfish_tunnel():
    d = 0.6
    return mix(d + 0.1, (earth(d, [(0, 0), (0.18, 1), (0.4, 0.8), (d, 0)], 150), 0, 0.9), (lp(chitter(0.5, 700, 26), 900), 0.03, 0.35))


def silverfish_warn():
    d = 1.4
    n = N(d)
    up = [(0, 0.15), (0.5, 0.35), (1.3, 1), (d, 0.9)]
    rumble = osc(gcurve(n, [(0, 42), (d, 74)]), n) * curve(n, up) * (0.7 + 0.3 * np.abs(noise(n, 8, 24)))
    return mix(d + 0.12, (earth(d, up, 240), 0, 0.8), (rumble, 0, 0.45), (lp(chitter(d, 1000, 42, up), 2600), 0, 0.8))


def silverfish_burst():
    n = N(0.6)
    boom = np.sin(g.phase(gcurve(n, [(0, 150), (0.06, 70), (0.6, 38)]), n)) * ad(n, 0.002, 0.11)
    return mix(1.1, (sat(boom, 2.5), 0, 1), (noise(n, 150, 4500, -4) * ad(n, 0.002, 0.09), 0, 0.6), (earth(0.8, [(0, 1), (0.25, 0.6), (0.8, 0)], 260), 0.02, 0.7),
               (tear(0.18, 600), 0.03, 0.4), (squeal(0.35, 760), 0.04, 0.4))


# ---- The spider with arms: 22 ticks of warning, 10 in the air, a blow every 7 ----


def spider_idle():
    d = rng_u(0.8, 1.1)
    sigh = growl(d, [(0, 135), (d * 0.4, 170), (d, 115)], THROAT, rough=0.4, breath=1.2, drive=1.2)
    return mix(d + 0.15, (hiss(d, 1300, 5200, [(0, 0), (d * 0.3, 1), (d * 0.7, 0.6), (d, 0)]), 0, 0.6), (sigh, 0, 0.3), (chitter(0.3, 900, 26), rng_u(0.1, 0.5), 0.4))


def spider_hurt():
    p = rng_u(230, 270)
    return mix(0.5, (hiss(0.3, 1500, 7000, [(0, 0), (0.015, 1), (0.3, 0)]), 0, 0.8), (squelch(0.16, 620), 0, 0.35),
               (growl(0.3, [(0, p), (0.06, p * 1.4), (0.3, p * 0.7)], GAPE, env=[(0, 0), (0.02, 1), (0.3, 0)]), 0, 0.5))


def spider_death():
    return mix(1.6, (hiss(1.1, 900, 6000, [(0, 0), (0.05, 1), (0.5, 0.6), (1.1, 0)]), 0, 0.7),
               (growl(1.0, [(0, 260), (0.15, 300), (1.0, 80)], GAPE, rough=0.7, env=[(0, 0), (0.04, 1), (0.4, 0.7), (1.0, 0)]), 0.02, 0.5),
               (joints(0.6, 9), 0.35, 0.8), (slap(75, 0.07), 0.95, 0.9))


def spider_warn():
    d = 1.1
    return mix(d + 0.3, (suck(0.22, 180, 620), 0, 0.8), (hiss(d, 1100, 6500, [(0, 0), (0.25, 0.35), (1.0, 1), (d, 0)], 0.75), 0, 0.85),
               (joints(0.85, 10), 0.08, 0.6),
               (growl(d, [(0, 95), (d, 205)], THROAT, rough=0.6, breath=0.8, env=[(0, 0), (0.4, 0.3), (1.02, 1), (d, 0)]), 0, 0.5))


def spider_leap():
    n = N(0.5)
    whoosh = nb(gcurve(n, [(0, 380), (0.2, 1100), (0.5, 520)]), 500, n) * curve(n, [(0, 0), (0.14, 1), (0.5, 0)])
    return mix(0.6, (slap(105, 0.04, 0.5), 0, 0.7), (whoosh, 0, 0.45),
               (growl(0.45, [(0, 290), (0.12, 390), (0.45, 260)], GAPE, rough=0.6, drive=2.4, env=[(0, 0), (0.03, 1), (0.3, 0.7), (0.45, 0)]), 0, 0.6),
               (hiss(0.45, 1800, 8000, [(0, 0), (0.04, 1), (0.45, 0)]), 0, 0.5))


def spider_land():
    return mix(0.7, (slap(62, 0.1, 0.7, 3), 0, 1.1), (earth(0.3, [(0, 1), (0.3, 0)], 220), 0.005, 0.5), (chitter(0.12, 700, 70), 0.004, 0.6),
               (grains(0.2, [(0, 420), (0.2, 220)], 260), 0.02, 0.4))


def spider_beat():
    return mix(0.35, (slap(rng_u(100, 125), 0.045, 1.4, 2.6), 0, 1.1), (tok([420, 700, 1300], 0.006, 0.6), 0, 0.5),
               (grains(0.1, [(0, 560), (0.1, 320)], 260), 0.01, 0.4))


# ---- The rib cage husk: 30 ticks breathing in, 36 breathing out ----


DRY = [(520, 200, 1), (1050, 280, 0.8), (2700, 500, 0.5)]


def husk_idle():
    d = rng_u(1.0, 1.4)
    p = rng_u(70, 85)
    return mix(d + 0.2, (growl(d, [(0, p), (d * 0.4, p * 1.15), (d, p * 0.8)], DRY, rough=0.75, breath=1.6, drive=1.4), 0, 0.7),
               (hiss(d, 700, 3200, [(0, 0), (d * 0.4, 0.7), (d, 0)]), 0, 0.4), (joints(0.25, 3), rng_u(0.2, 0.6), 0.35))


def husk_hurt():
    p = rng_u(125, 145)
    return mix(0.6, (growl(0.42, [(0, p), (0.07, p * 1.4), (0.42, p * 0.7)], DRY, rough=0.7, breath=1.2, env=[(0, 0), (0.02, 1), (0.42, 0)]), 0, 0.8),
               (ribs(4, 0.006), 0.01, 0.6), (crackle(N(0.2), 200, 1200, 6000, curve(N(0.2), [(0, 1), (0.2, 0)])), 0, 0.3))


def husk_death():
    return mix(1.9, (growl(1.3, [(0, 140), (0.2, 150), (1.3, 48)], DRY, rough=0.8, breath=1.6, env=[(0, 0), (0.04, 1), (0.6, 0.7), (1.3, 0)]), 0, 0.8),
               (joints(0.7, 9), 0.4, 0.8), (slap(70, 0.07), 1.1, 0.9), (sand(0.6, [(0, 1), (0.6, 0)]), 1.1, 0.5))


def sand(d, env):
    """Grains running: a high dry hiss made of separate ticks."""
    n = N(d)
    e = curve(n, env)
    y = crackle(n, 900, 1800, 9000, e) * 0.6 + noise(n, 1500, 8000, -3) * e * 0.25 * (0.5 + 0.5 * np.abs(noise(n, 18, 60)))
    return norm(y)


def husk_warn():
    d = 1.5
    n = N(d)
    up = [(0, 0.1), (0.4, 0.4), (1.35, 1), (d, 0)]
    # Air drawn in through a narrow dry throat: the pitch of the wind rises as the chest fills.
    f = gcurve(n, [(0, 380), (1.35, 1500), (d, 1650)])
    air = (nb(f, 260, n) + 0.6 * nb(f * 2.1, 500, n)) * curve(n, up)
    rasp = growl(d, [(0, 60), (d, 118)], DRY, rough=0.85, breath=1.6, env=up)
    return mix(d + 0.2, (norm(air), 0, 0.8), (rasp, 0, 0.5), (joints(1.25, 12), 0.1, 0.75), (sand(d, up), 0, 0.3))


def husk_breath():
    d = 1.9
    n = N(d)
    env = [(0, 0), (0.03, 1), (1.5, 0.75), (d, 0)]
    wind = noise(n, 90, 2400, -3) * curve(n, env) * (0.65 + 0.35 * np.abs(noise(n, 5, 16)))
    roar = growl(d, [(0, 120), (0.3, 105), (d, 62)], DRY, rough=0.8, breath=2, drive=2.4, env=env)
    return mix(d + 0.2, (tear(0.25, 420), 0, 0.6), (ribs(6, 0.008), 0, 0.8), (norm(wind), 0, 0.8), (roar, 0, 0.6), (sand(d, env), 0, 0.6))


# ---- The spider-headed skeleton: 28 ticks of chatter, 8 in the air, a bite every 8 ----


def teeth(f=1.0):
    """Two rows of teeth meeting."""
    return mix(0.09, (tok([1250 * f, 2150 * f, 3400 * f], 0.007, 0.9), 0, 1), (tok([980 * f, 1800 * f, 2900 * f], 0.006, 0.8), 0.008, 0.6))


def bones(d, m, f=1.0):
    return mix(d + 0.15, *((tok([q * f, q * f * 2.3, q * f * 3.9], 0.014, 0.6), rng_u(0, d), rng_u(0.4, 1)) for q in g.rng.uniform(380, 760, m)))


def skeleton_idle():
    d = rng_u(0.7, 1.0)
    return mix(d + 0.25, (bones(d, 9), 0, 0.8), *((teeth(rng_u(0.9, 1.1)), 0.1 + i * rng_u(0.08, 0.11), 0.45) for i in range(4)), (squelch(0.2, 480), d * 0.6, 0.12))


def skeleton_hurt():
    return mix(0.5, (bones(0.14, 8, 1.2), 0, 1), (tear(0.14, 700), 0, 0.25), (squeal(0.2, rng_u(420, 500)), 0.01, 0.25))


def skeleton_death():
    return mix(1.7, (squeal(0.6, 520), 0, 0.35), (bones(0.9, 26, 0.9), 0.3, 1), (slap(110, 0.05), 0.75, 0.6), (bones(0.3, 6, 0.7), 1.1, 0.6),
               (tear(0.3, 380), 0.05, 0.4))


def skeleton_warn():
    d = 1.4
    parts = []
    t, gap = 0.15, 0.17
    while t < d - 0.04:
        parts.append((teeth(0.9 + 0.25 * t / d), t, 0.4 + 0.6 * t / d))
        t += gap
        gap = max(0.038, gap * 0.87)
    return mix(d + 0.15, (tear(0.35, 420), 0, 0.55), (suck(0.2, 220, 700), 0.05, 0.4), *parts,
               (squeal(1.1, 300) * curve(N(1.1), [(0, 0), (0.5, 0.2), (1.1, 1)]), d - 1.1, 0.25))


def skeleton_leap():
    n = N(0.45)
    whoosh = nb(gcurve(n, [(0, 500), (0.18, 1500), (0.45, 700)]), 600, n) * curve(n, [(0, 0), (0.1, 1), (0.45, 0)])
    return mix(0.6, (slap(150, 0.03, 0.8), 0, 0.6), (norm(whoosh), 0, 0.5), (squeal(0.4, 640), 0, 0.6), (tear(0.3, 520), 0, 0.4))


def skeleton_bite():
    return mix(0.35, (teeth(0.8), 0, 1), (slap(150, 0.035), 0.004, 0.7), (grains(0.16, [(0, 800), (0.16, 420)], 420), 0.01, 0.55), (suck(0.1, 300, 800), 0.16, 0.3))


def skeleton_return():
    n = N(0.45)
    # A wet string let go: its pitch jumps up as it shortens.
    snap = osc(gcurve(n, [(0, 95), (0.4, 330), (0.45, 340)]), n) * curve(n, [(0, 0), (0.01, 1), (0.4, 0.4), (0.45, 0)])
    return mix(0.8, (suck(0.35, 200, 900), 0, 0.7), (lp(sat(snap, 2), 1800), 0, 0.35), (bones(0.08, 5), 0.47, 0.9), (squelch(0.2, 420), 0.46, 0.5))


# ---- The endermite cluster: 26 ticks swelling; the larvae bite on their own ----


def bubble(p):
    n = N(0.09)
    return osc(gcurve(n, [(0, p), (0.09, p * 2.4)]), n) * curve(n, [(0, 0), (0.01, 1), (0.09, 0)])


def bubbles(d, rate, env, lo=170, hi=620):
    y = np.zeros(N(d + 0.15))
    e = curve(N(d), env)
    t = 0.0
    while t < d - 0.01:
        put(y, bubble(rng_u(lo, hi)), t, e[int(t * g.SR)] * rng_u(0.4, 1))
        t += rng_u(0.4, 1.6) / (rate * (0.4 + e[int(t * g.SR)] if t < d else 1))
    return y


def endermite_idle():
    d = rng_u(0.5, 0.8)
    return mix(d + 0.2, (chitter(d, 2100, 30), 0, 0.6), (bubbles(d, 10, [(0, 0.5), (d, 0.5)], 300, 800), 0, 0.35), (squeal(0.18, rng_u(1100, 1300)), rng_u(0.1, 0.4), 0.2))


def endermite_hurt():
    return mix(0.4, (squeal(0.2, rng_u(1050, 1250)), 0, 0.45), (squeal(0.16, rng_u(1500, 1700)), 0.03, 0.25), (squelch(0.12, 900), 0, 0.5))


def endermite_death():
    return mix(1.1, (squeal(0.5, 1100), 0, 0.4), (squeal(0.4, 1500), 0.1, 0.25), (slap(140, 0.05, 1.4), 0.4, 0.8),
               (grains(0.4, [(0, 800), (0.4, 260)], 300), 0.4, 0.5), (bubbles(0.4, 18, [(0, 1), (0.4, 0.2)]), 0.45, 0.4))


def endermite_warn():
    d = 1.3
    n = N(d)
    up = [(0, 0.15), (0.5, 0.4), (1.2, 1), (d, 0.9)]
    gut = osc(gcurve(n, [(0, 55), (d, 130)]), n) * curve(n, up) * (0.5 + 0.5 * np.abs(noise(n, 9, 26)))
    return mix(d + 0.15, (bubbles(d, 26, up), 0, 0.9), (sat(gut, 2), 0, 0.4), (squeal(0.9, 700) * curve(N(0.9), [(0, 0), (0.9, 1)]), d - 0.9, 0.3),
               (chitter(d, 1700, 34, up), 0, 0.4))


def endermite_burst():
    return mix(0.9, (slap(95, 0.07, 1.6, 2.6), 0, 1.1), (tear(0.25, 520), 0, 0.6), (grains(0.4, [(0, 900), (0.4, 300)], 380), 0.02, 0.6),
               *((squeal(0.22, rng_u(1000, 1700)), 0.04 + i * 0.05, 0.22) for i in range(5)), (chitter(0.5, 2000, 50), 0.15, 0.5))


def endermite_bite():
    return mix(0.25, (teeth(1.35), 0, 0.8), (squelch(0.1, 1000), 0.004, 0.6), (grains(0.08, [(0, 1000), (0.08, 600)], 420), 0.01, 0.4))


def endermite_gather():
    return mix(0.8, (suck(0.4, 180, 800), 0, 0.9), (bubbles(0.45, 22, [(0, 1), (0.45, 0.3)]), 0.05, 0.6), (slap(100, 0.05, 1.3), 0.42, 0.7), (squelch(0.2, 500), 0.42, 0.5))


# ---- The two-faced villager: 28 ticks drawing breath, first one face and then the other, 36 screaming ----


NASAL = [(330, 80, 1), (980, 140, 0.8), (2300, 260, 0.35)]


def villager_idle():
    """A villager's hum, twice, the second face late and out of tune."""
    d = rng_u(0.7, 0.95)
    p = rng_u(120, 140)
    hum = [(0, p), (d * 0.3, p * 1.25), (d * 0.6, p * 1.05), (d, p * 0.8)]
    return mix(d + 0.55, (growl(d, hum, NASAL, rough=0.45, breath=0.5, drive=1.5), 0, 0.7),
               (growl(d, [(t, q * 1.41) for t, q in hum], NASAL, rough=0.55, breath=0.6, drive=1.5), rng_u(0.12, 0.3), 0.45), (squelch(0.2, 480), 0.4, 0.1))


def villager_hurt():
    p = rng_u(190, 215)
    f = [(0, p), (0.07, p * 1.45), (0.4, p * 0.75)]
    return mix(0.65, (growl(0.4, f, NASAL, env=[(0, 0), (0.02, 1), (0.4, 0)]), 0, 0.8),
               (growl(0.4, [(t, q * 1.43) for t, q in f], NASAL, env=[(0, 0), (0.02, 1), (0.4, 0)]), 0.05, 0.5), (squelch(0.16, 520), 0, 0.3))


def villager_death():
    return mix(1.9, (growl(1.2, [(0, 210), (0.2, 240), (1.2, 70)], NASAL, rough=0.65, env=[(0, 0), (0.04, 1), (0.5, 0.8), (1.2, 0)]), 0, 0.8),
               (growl(1.3, [(0, 300), (0.3, 330), (1.3, 95)], NASAL, rough=0.7, env=[(0, 0), (0.05, 1), (0.6, 0.7), (1.3, 0)]), 0.12, 0.5),
               (tear(0.35, 320), 0.5, 0.4), (slap(72, 0.08), 1.2, 0.9))


def breath_in(d, a, b, k=1.0):
    n = N(d)
    f = gcurve(n, [(0, a), (d, b)])
    env = curve(n, [(0, 0), (d * 0.2, 0.4), (d * 0.85, 1), (d, 0)])
    return norm((nb(f, 240, n) + 0.6 * nb(f * 2.3, 420, n)) * env) + 0.5 * k * growl(d, [(0, a * 0.2), (d, b * 0.2)], NASAL, rough=0.7, breath=1.4,
                                                                                  env=[(0, 0), (d * 0.85, 1), (d, 0)])


def villager_warn():
    return mix(1.55, (tear(0.3, 420), 0, 0.5), (joints(0.3, 5), 0.02, 0.5), (breath_in(0.68, 480, 1050), 0.05, 0.75), (breath_in(0.75, 700, 1600), 0.63, 0.85))


def villager_scream():
    d = 1.8
    env = [(0, 0), (0.03, 1), (1.5, 0.85), (d, 0)]
    n = N(d)
    low = growl(d, [(0, 330), (0.12, 440), (1.2, 415), (d, 300)], GAPE, rough=0.45, breath=0.6, drive=3, env=env)
    high = growl(d, [(0, 470), (0.15, 655), (1.2, 620), (d, 420)], GAPE, rough=0.5, breath=0.6, drive=3, env=env)
    # A wave every three ticks, as many as the rings.
    beat = 0.7 + 0.3 * np.cos(2 * np.pi * np.arange(n) / g.SR / 0.15)
    return mix(d + 0.5, (verb((low + 0.8 * high)[:n] * beat, 0.7, 0.3), 0, 0.9), (tear(0.2, 520), 0, 0.4))


# ---- The digesting slime: 28 ticks trembling, 11 in the air, a bite every 11 while somebody is inside ----


def slosh(d, f, m):
    return mix(d + 0.3, *((squelch(rng_u(0.12, 0.25), f * rng_u(0.7, 1.4)), rng_u(0, d), rng_u(0.4, 1)) for _ in range(m)))


def slime_idle():
    d = rng_u(0.7, 1.0)
    return mix(d + 0.3, (bubbles(d, 12, [(0, 0.4), (d * 0.5, 0.9), (d, 0.3)], 90, 330), 0, 0.8), (slosh(d, 300, 4), 0, 0.4),
               (lp(growl(d, [(0, 60), (d, 48)], THROAT, rough=0.8), 700), 0, 0.3))


def slime_hurt():
    return mix(0.5, (slap(rng_u(120, 145), 0.06, 1.6, 2.2), 0, 0.9), (slosh(0.15, 420, 3), 0, 0.7), (bubbles(0.2, 25, [(0, 1), (0.2, 0.3)]), 0.05, 0.4))


def slime_death():
    return mix(1.6, (slap(85, 0.1, 1.6), 0, 1), (slosh(0.8, 300, 10), 0.05, 0.8), (bubbles(0.9, 22, [(0, 1), (0.9, 0.1)], 80, 380), 0.1, 0.7), (bones(0.5, 7, 0.8), 0.45, 0.5))


def slime_hop():
    return mix(0.4, (slap(rng_u(105, 130), 0.05, 1.4, 1.8), 0, 0.8), (squelch(0.2, rng_u(320, 420)), 0.01, 0.7))


def slime_warn():
    d = 1.4
    n = N(d)
    up = [(0, 0.2), (0.5, 0.45), (1.3, 1), (d, 0.8)]
    gargle = growl(d, [(0, 48), (0.5, 66), (d, 165)], THROAT, rough=0.95, breath=0.2, drive=2.6, env=up)
    # The bubbles climb with it.
    y = np.zeros(n + N(0.2))
    t = 0.0
    while t < d - 0.05:
        k = t / d
        put(y, bubble(rng_u(110, 170) * (1 + 2.6 * k * k)), t, 0.4 + 0.6 * k)
        t += rng_u(0.6, 1.4) * (0.075 - 0.045 * k)
    return mix(d + 0.2, (slosh(0.3, 260, 4), 0, 0.5), (gargle, 0, 0.6), (y, 0, 0.9))


def slime_leap():
    n = N(0.5)
    whoosh = nb(gcurve(n, [(0, 220), (0.25, 620), (0.5, 380)]), 340, n) * curve(n, [(0, 0), (0.15, 1), (0.5, 0)])
    return mix(0.6, (slap(80, 0.07, 1.4), 0, 0.9), (suck(0.2, 160, 700), 0, 0.6), (norm(whoosh), 0.02, 0.5))


def slime_swallow():
    return mix(1.0, (slap(52, 0.13, 1.4, 3), 0, 1.1), (slosh(0.35, 260, 7), 0, 0.8), (suck(0.35, 700, 130), 0.12, 0.8), (bubbles(0.45, 24, [(0, 1), (0.45, 0.3)], 90, 300), 0.3, 0.6))


def slime_digest():
    return mix(0.55, (teeth(0.6), 0, 0.5), (slap(95, 0.05, 1.5), 0, 0.6), (hiss(0.4, 1800, 8000, [(0, 0), (0.05, 1), (0.4, 0)], 0.9), 0.02, 0.3),
               (bubbles(0.35, 26, [(0, 1), (0.35, 0.3)], 120, 420), 0.03, 0.7))


def slime_spit():
    belch = growl(0.45, [(0, 62), (0.12, 100), (0.45, 55)], THROAT, rough=0.9, drive=3, env=[(0, 0), (0.02, 1), (0.28, 0.8), (0.45, 0)])
    return mix(0.95, (suck(0.12, 140, 800), 0, 0.6), (belch, 0.05, 0.9), (slap(90, 0.07, 1.6, 2.4), 0.07, 1), (slosh(0.4, 420, 8), 0.1, 0.7))


# ---- The flower creeper: 30 ticks of fuse while the petals open; silent until then ----


def creeper_hurt():
    return mix(0.5, (hiss(0.3, 1200, 6000, [(0, 0), (0.02, 1), (0.3, 0)]), 0, 0.7), (tear(0.16, 500), 0, 0.5), (squelch(0.18, 480), 0.01, 0.5))


def creeper_death():
    return mix(1.4, (hiss(0.9, 700, 5200, [(0, 0), (0.05, 1), (0.9, 0)]), 0, 0.7), (tear(0.4, 340), 0.1, 0.6), (slap(80, 0.07), 0.7, 0.9), (slosh(0.3, 340, 4), 0.7, 0.4))


def creeper_warn():
    d = 1.5
    n = N(d)
    fuse = hiss(d, 1600, 9000, [(0, 0.25), (0.4, 0.4), (d, 1)], 0.35)
    whine = osc(gcurve(n, [(0, 90), (0.8, 160), (d, 420)]), n) * curve(n, [(0, 0), (0.6, 0.3), (d, 1)]) * (0.6 + 0.4 * np.abs(noise(n, 12, 34)))
    return mix(d + 0.05, (tear(0.4, 300), 0, 0.7), (joints(0.5, 6), 0.05, 0.6), (slosh(0.4, 420, 4), 0.1, 0.4), (fuse, 0, 0.7), (lp(sat(whine, 2), 2600), 0, 0.35))


# ---- The flayed phantom: 28 ticks shrieking in the air, 8 diving, a crush every 9 ----


def shriek(d, f, env, rough=0.4):
    n = N(d)
    p = gcurve(n, f) * (1 + 0.03 * noise(n, 6, 40))
    y = osc(p, n) + 0.7 * osc(p * 1.47, n) + 0.8 * nb(p * 2, 700, n)
    return sat(norm(y * (1 - rough + rough * np.abs(noise(n, 18, 60))) * curve(n, env)), 2.4)


def flap(k=1.0):
    n = N(0.3)
    return norm(nb(gcurve(n, [(0, 160), (0.12, 420), (0.3, 180)]), 260, n) * curve(n, [(0, 0), (0.1, 1), (0.3, 0)])) * k


def phantom_idle():
    d = rng_u(0.6, 0.9)
    p = rng_u(520, 640)
    return mix(d + 0.3, (shriek(d, [(0, p), (d * 0.3, p * 1.3), (d, p * 0.7)], [(0, 0), (d * 0.2, 0.8), (d, 0)], 0.6), 0, 0.5),
               (growl(d, [(0, 95), (d, 70)], THROAT, rough=0.8), 0.05, 0.5), (bones(0.3, 3, 1.2), 0.2, 0.25))


def phantom_hurt():
    p = rng_u(760, 880)
    return mix(0.6, (shriek(0.35, [(0, p), (0.05, p * 1.4), (0.35, p * 0.6)], [(0, 0), (0.02, 1), (0.35, 0)]), 0, 0.6), (bones(0.15, 3), 0, 0.5), (squelch(0.15, 560), 0, 0.4))


def phantom_death():
    return mix(1.7, (shriek(1.1, [(0, 900), (0.2, 1050), (1.1, 240)], [(0, 0), (0.03, 1), (0.6, 0.7), (1.1, 0)], 0.6), 0, 0.6), (tear(0.4, 360), 0.3, 0.5),
               (bones(0.5, 8, 0.9), 0.9, 0.7), (slap(75, 0.07), 0.95, 0.8))


def phantom_warn():
    d = 1.4
    y = shriek(d, [(0, 420), (0.35, 640), (1.1, 1180), (d, 1300)], [(0, 0), (0.25, 0.35), (1.1, 0.95), (1.33, 1), (d, 0)], 0.45)
    low = growl(d, [(0, 80), (d, 190)], GAPE, rough=0.6, drive=2.4, env=[(0, 0), (0.3, 0.4), (1.3, 1), (d, 0)])
    return mix(d + 0.4, (joints(0.4, 6), 0, 0.6), (verb(y, 0.6, 0.3), 0, 0.75), (low, 0, 0.5))


def phantom_dive():
    d = 0.5
    n = N(d)
    wind = nb(gcurve(n, [(0, 300), (0.35, 1500), (d, 700)]), 600, n) * curve(n, [(0, 0), (0.33, 1), (d, 0)])
    return mix(0.7, (norm(wind), 0, 0.9), (shriek(0.4, [(0, 1250), (0.4, 700)], [(0, 0), (0.02, 0.8), (0.4, 0)]), 0, 0.4))


def phantom_shut():
    return mix(0.8, (slap(70, 0.09, 1.3, 2), 0, 1), (ribs(7, 0.006), 0, 1), (bones(0.12, 6, 0.8), 0.02, 0.8), (squelch(0.25, 360), 0.03, 0.5))


def phantom_crush():
    return mix(0.5, (ribs(5, 0.008), 0, 0.9), (slap(95, 0.05), 0, 0.7), (squelch(0.2, 480), 0.02, 0.5), (flap(), 0.1, 0.5))


def phantom_drop():
    return mix(0.8, (bones(0.15, 4, 1.1), 0, 0.7), (suck(0.18, 300, 1100), 0, 0.5), (flap(), 0.05, 0.8), (flap(), 0.32, 0.6))


# ---- The living crossbow: 28 ticks drawing the string, then hauls and grinds every 9 ----


def pillager_idle():
    d = rng_u(0.6, 0.9)
    p = rng_u(105, 122)
    return mix(d + 0.3, (growl(d, [(0, p), (d * 0.4, p * 1.2), (d, p * 0.8)], NASAL, rough=0.6, breath=0.5), 0, 0.8), (joints(0.3, 3), 0.25, 0.3))


def pillager_hurt():
    p = rng_u(165, 185)
    return mix(0.6, (growl(0.4, [(0, p), (0.06, p * 1.4), (0.4, p * 0.7)], NASAL, env=[(0, 0), (0.02, 1), (0.4, 0)]), 0, 0.8), (bones(0.12, 3), 0, 0.5))


def pillager_death():
    return mix(1.8, (growl(1.1, [(0, 185), (0.2, 205), (1.1, 60)], NASAL, rough=0.7, env=[(0, 0), (0.04, 1), (0.5, 0.8), (1.1, 0)]), 0, 0.8), (bones(0.6, 9, 0.8), 0.6, 0.6),
               (slap(72, 0.08), 1.0, 0.9))


def sinew(d, a, b):
    """A string of sinew drawn tighter: small slips that climb, over a creak."""
    y = np.zeros(N(d + 0.1))
    t = 0.0
    while t < d:
        k = t / d
        f = a * (b / a) ** k
        put(y, tok([f, f * 2.02, f * 3.1], 0.012, 0.5, rng_u(0.95, 1.05)), t, 0.35 + 0.65 * k)
        t += rng_u(0.7, 1.3) * (0.05 - 0.028 * k)
    return y


def pillager_warn():
    d = 1.4
    return mix(d + 0.25, (sinew(d, 170, 620), 0, 0.9), (joints(1.2, 9), 0.05, 0.7), (growl(d, [(0, 70), (d, 130)], THROAT, rough=0.8, env=[(0, 0), (1.3, 0.8), (d, 0)]), 0, 0.4))


def twang(f, d=0.5):
    n = N(d)
    return norm((osc(gcurve(n, [(0, f * 1.3), (0.04, f), (d, f * 0.96)]), n) + 0.5 * osc(np.full(n, f * 2.03), n)) * ad(n, 0.002, 0.11))


def pillager_shoot():
    n = N(0.35)
    whoosh = nb(gcurve(n, [(0, 1800), (0.35, 600)]), 700, n) * ad(n, 0.01, 0.09)
    return mix(0.7, (twang(118), 0, 0.9), (slap(120, 0.04), 0, 0.8), (norm(whoosh), 0.02, 0.6), (squelch(0.2, 520), 0.04, 0.4))


def pillager_hit():
    return mix(0.6, (slap(105, 0.05, 1.3), 0, 1), (ribs(3, 0.004), 0, 0.8), (squelch(0.2, 420), 0.01, 0.8))


def pillager_grind():
    return mix(0.5, (teeth(0.75), 0, 0.7), (ribs(5, 0.012), 0.02, 0.8), (slap(90, 0.05), 0, 0.7), (grains(0.25, [(0, 520), (0.25, 260)], 360), 0.04, 0.6))


def pillager_return():
    return mix(0.8, (suck(0.4, 220, 900), 0, 0.7), (sinew(0.4, 480, 200), 0, 0.5), (bones(0.1, 3), 0.42, 0.8), (slap(110, 0.04), 0.45, 0.6))


# ---- The free brain: heart beats that run for 28 ticks, 6 lashing, a jerk every 9, the slam 4 after ----


def beat(k=1.0):
    return mix(0.3, (slap(58, 0.06, 1.2), 0, 1), (slap(74, 0.045, 1.2), 0.1, 0.65), (squelch(0.1, 340), 0.01, 0.25 * k))


def zap(d, f):
    n = N(d)
    buzz = osc(np.full(n, f), n) * (0.5 + 0.5 * np.sign(noise(n, 30, 90)))
    return sat(norm((hp(sat(buzz, 5), 500) + 0.8 * crackle(n, 240, 1500, 8000, np.ones(n))) * curve(n, [(0, 0), (0.01, 1), (d, 0)])), 2)


def brain_idle():
    d = rng_u(0.7, 1.0)
    return mix(d + 0.3, (slosh(d, 420, 5), 0, 0.6), (beat(), 0.1, 0.5), (growl(d, [(0, 66), (d, 54)], THROAT, rough=0.9), 0, 0.5), (chitter(0.3, 1100, 18), 0.35, 0.3))


def brain_hurt():
    return mix(0.55, (squeal(0.25, rng_u(520, 620)), 0, 0.5), (squelch(0.2, 480), 0, 0.7), (zap(0.12, 95), 0.02, 0.25))


def brain_death():
    return mix(1.7, (squeal(0.8, 640), 0, 0.5), (growl(1.1, [(0, 110), (1.1, 40)], THROAT, rough=0.8), 0.1, 0.6), (slap(80, 0.1, 1.5), 0.8, 1), (slosh(0.5, 340, 8), 0.8, 0.7),
               (zap(0.3, 70), 0.3, 0.2))


def brain_warn():
    d = 1.4
    parts = []
    t, gap = 0.0, 0.33
    while t < d - 0.08:
        k = t / d
        parts.append((beat(), t, 0.45 + 0.55 * k))
        t += gap
        gap = max(0.11, gap * 0.8)
    n = N(d)
    hum = osc(gcurve(n, [(0, 160), (d, 520)]), n) * curve(n, [(0, 0), (0.5, 0.2), (1.3, 1), (d, 0)]) * (0.6 + 0.4 * np.abs(noise(n, 20, 60)))
    return mix(d + 0.3, (tear(0.3, 420), 0, 0.5), *parts, (lp(sat(hum, 2), 2400), 0, 0.3))


def brain_lash():
    n = N(0.35)
    whip = nb(gcurve(n, [(0, 500), (0.2, 2600), (0.35, 900)]), 800, n) * curve(n, [(0, 0), (0.18, 1), (0.35, 0)])
    return mix(0.6, (norm(whip), 0, 0.8), (norm(whip), 0.05, 0.5), (zap(0.25, 110), 0.12, 0.5), (squelch(0.2, 520), 0, 0.5))


def brain_jerk():
    return mix(0.45, (zap(0.16, rng_u(85, 120)), 0, 0.55), (joints(0.12, 3), 0, 0.7), (suck(0.15, 300, 800), 0.05, 0.4))


def brain_slam():
    return mix(1.0, (slap(48, 0.14, 1.3, 2), 0, 1.1), (rock(0.12, 120, 0.8), 0, 0.8), (bones(0.15, 5, 0.8), 0.01, 0.7), (grains(0.4, [(0, 500), (0.4, 180)], 300), 0.03, 0.5))


# ---- The hatching husk: 28 ticks of shell cracking, a pinch every 9 ----


def crab_click(k=1.0):
    return mix(0.2, (tok([900 * k, 1700 * k, 2900 * k], 0.005, 0.8, rng_u(0.9, 1.1)), 0, 1), (tok([700 * k, 1450 * k], 0.006, 0.8, rng_u(0.9, 1.1)), 0.035, 0.7))


def inhabited_idle():
    d = rng_u(0.7, 1.0)
    return mix(d + 0.3, (growl(d, [(0, 68), (d, 52)], THROAT, rough=0.85, breath=0.6), 0, 0.6), *((crab_click(), rng_u(0, d), rng_u(0.3, 0.6)) for _ in range(4)))


def inhabited_hurt():
    return mix(0.55, (growl(0.3, [(0, 105), (0.05, 140), (0.3, 75)], THROAT), 0, 0.6), (crab_click(0.8), 0, 0.8), (squelch(0.18, 460), 0, 0.5))


def inhabited_death():
    return mix(1.8, (growl(1.2, [(0, 105), (1.2, 40)], GAPE, rough=0.8), 0, 0.7), (chitter(0.9, 900, 26, [(0, 1), (0.9, 0.1)]), 0.3, 0.6), (rock(0.1, 260, 0.8), 0.9, 0.7),
               (slap(70, 0.08), 1.0, 0.9))


def inhabited_warn():
    d = 1.4
    cracks = []
    for i in range(9):
        cracks.append((rock(0.05, rng_u(260, 520), 0.8), 1.3 * (1 - (1 - i / 9) ** 1.6), 0.4 + 0.06 * i))
    return mix(d + 0.25, (tear(0.35, 330), 0, 0.6), *cracks, (chitter(d, 1000, 30, [(0, 0.1), (0.7, 0.4), (d, 1)]), 0, 0.6),
               (growl(d, [(0, 50), (d, 120)], GAPE, rough=0.8, env=[(0, 0), (0.9, 0.5), (1.3, 1), (d, 0)]), 0, 0.5))


def inhabited_throw():
    n = N(0.4)
    whoosh = nb(gcurve(n, [(0, 260), (0.2, 900), (0.4, 420)]), 420, n) * curve(n, [(0, 0), (0.1, 1), (0.4, 0)])
    return mix(0.7, (suck(0.15, 180, 900), 0, 0.7), (slap(88, 0.06), 0.02, 0.9), (norm(whoosh), 0.03, 0.6), (squeal(0.3, 700), 0.04, 0.4), (squelch(0.3, 360), 0.02, 0.6))


def inhabited_bite():
    return mix(0.45, (crab_click(0.7), 0, 1), (rock(0.05, 340, 0.8), 0.03, 0.7), (squelch(0.16, 480), 0.04, 0.6), (slap(110, 0.04), 0.03, 0.6))


def inhabited_return():
    return mix(0.85, (suck(0.4, 260, 1000), 0, 0.7), (slosh(0.35, 320, 5), 0, 0.5), (chitter(0.4, 1000, 28), 0, 0.5), (slap(85, 0.06), 0.46, 0.8), (rock(0.05, 300, 0.7), 0.47, 0.5))


# name: (maker, takes, peak). The idle voices sit lower than the attacks; the warnings are among the loudest.
SOUNDS = {
    "zombie": {"idle": (zombie_idle, 3, 0.5), "hurt": (zombie_hurt, 2, 0.65), "death": (zombie_death, 1, 0.75), "warn": (zombie_warn, 1, 0.9),
               "charge": (zombie_charge, 1, 0.85), "chew": (zombie_chew, 3, 0.75), "spit": (zombie_spit, 1, 0.8)},
    "silverfish": {"idle": (silverfish_idle, 3, 0.4), "hurt": (silverfish_hurt, 2, 0.5), "death": (silverfish_death, 1, 0.6),
                   "dig": (silverfish_dig, 1, 0.7), "tunnel": (silverfish_tunnel, 3, 0.65), "warn": (silverfish_warn, 1, 0.9),
                   "burst": (silverfish_burst, 1, 0.95)},
    "spider": {"idle": (spider_idle, 3, 0.45), "hurt": (spider_hurt, 2, 0.6), "death": (spider_death, 1, 0.7), "warn": (spider_warn, 1, 0.9),
               "leap": (spider_leap, 1, 0.8), "land": (spider_land, 1, 0.9), "beat": (spider_beat, 3, 0.75)},
    "husk": {"idle": (husk_idle, 3, 0.45), "hurt": (husk_hurt, 2, 0.6), "death": (husk_death, 1, 0.7), "warn": (husk_warn, 1, 0.9),
             "breath": (husk_breath, 1, 0.95)},
    "skeleton": {"idle": (skeleton_idle, 3, 0.45), "hurt": (skeleton_hurt, 2, 0.6), "death": (skeleton_death, 1, 0.7), "warn": (skeleton_warn, 1, 0.9),
                 "leap": (skeleton_leap, 1, 0.8), "bite": (skeleton_bite, 3, 0.8), "return": (skeleton_return, 1, 0.75)},
    "endermite": {"idle": (endermite_idle, 3, 0.4), "hurt": (endermite_hurt, 2, 0.5), "death": (endermite_death, 1, 0.65), "warn": (endermite_warn, 1, 0.9),
                  "burst": (endermite_burst, 1, 0.95), "bite": (endermite_bite, 3, 0.65), "gather": (endermite_gather, 1, 0.7)},
    "zombie_villager": {"idle": (villager_idle, 3, 0.45), "hurt": (villager_hurt, 2, 0.6), "death": (villager_death, 1, 0.7),
                        "warn": (villager_warn, 1, 0.9), "scream": (villager_scream, 1, 0.95)},
    "slime": {"idle": (slime_idle, 3, 0.45), "hurt": (slime_hurt, 2, 0.6), "death": (slime_death, 1, 0.7), "hop": (slime_hop, 2, 0.5),
              "warn": (slime_warn, 1, 0.9), "leap": (slime_leap, 1, 0.8), "swallow": (slime_swallow, 1, 0.95), "digest": (slime_digest, 3, 0.75),
              "spit": (slime_spit, 1, 0.9)},
    "creeper": {"hurt": (creeper_hurt, 2, 0.55), "death": (creeper_death, 1, 0.65), "warn": (creeper_warn, 1, 0.95)},
    "phantom": {"idle": (phantom_idle, 3, 0.45), "hurt": (phantom_hurt, 2, 0.6), "death": (phantom_death, 1, 0.7), "warn": (phantom_warn, 1, 0.9),
        "dive": (phantom_dive, 1, 0.85), "shut": (phantom_shut, 1, 0.95), "crush": (phantom_crush, 3, 0.75), "drop": (phantom_drop, 1, 0.75)},
    "pillager": {"idle": (pillager_idle, 3, 0.45), "hurt": (pillager_hurt, 2, 0.6), "death": (pillager_death, 1, 0.7), "warn": (pillager_warn, 1, 0.9),
        "shoot": (pillager_shoot, 1, 0.95), "hit": (pillager_hit, 1, 0.85), "grind": (pillager_grind, 3, 0.75), "return": (pillager_return, 1, 0.7)},
    "brainy_zombie": {"idle": (brain_idle, 3, 0.45), "hurt": (brain_hurt, 2, 0.6), "death": (brain_death, 1, 0.7), "warn": (brain_warn, 1, 0.9),
        "lash": (brain_lash, 1, 0.85), "jerk": (brain_jerk, 3, 0.7), "slam": (brain_slam, 1, 0.95)},
    "inhabited_zombie": {"idle": (inhabited_idle, 3, 0.45), "hurt": (inhabited_hurt, 2, 0.6), "death": (inhabited_death, 1, 0.7), "warn": (inhabited_warn, 1, 0.9),
        "throw": (inhabited_throw, 1, 0.85), "bite": (inhabited_bite, 3, 0.8), "return": (inhabited_return, 1, 0.75)},
}


def main():
    for h, host in enumerate(SOUNDS):
        if sys.argv[1:] and host not in sys.argv[1:]:
            continue
        for s, (name, (make, takes, peak)) in enumerate(SOUNDS[host].items()):
            for i in range(1, takes + 1):
                g.seed(1000 * (h + 1) + 10 * s + i)
                g.write(g.shot(wet(make(), 0.12, 0.04)) * peak / 0.84, "thaumcraft", f"tainted/{host}_{name}{i if takes > 1 else ''}")


if __name__ == "__main__":
    main()
