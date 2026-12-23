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


# name: (maker, takes, peak). The idle voices sit lower than the attacks; the warnings are among the loudest.
SOUNDS = {
    "zombie": {"idle": (zombie_idle, 3, 0.5), "hurt": (zombie_hurt, 2, 0.65), "death": (zombie_death, 1, 0.75), "warn": (zombie_warn, 1, 0.9),
               "charge": (zombie_charge, 1, 0.85), "chew": (zombie_chew, 3, 0.75), "spit": (zombie_spit, 1, 0.8)},
    "silverfish": {"idle": (silverfish_idle, 3, 0.4), "hurt": (silverfish_hurt, 2, 0.5), "death": (silverfish_death, 1, 0.6),
                   "dig": (silverfish_dig, 1, 0.7), "tunnel": (silverfish_tunnel, 3, 0.65), "warn": (silverfish_warn, 1, 0.9),
                   "burst": (silverfish_burst, 1, 0.95)},
    "spider": {"idle": (spider_idle, 3, 0.45), "hurt": (spider_hurt, 2, 0.6), "death": (spider_death, 1, 0.7), "warn": (spider_warn, 1, 0.9),
               "leap": (spider_leap, 1, 0.8), "land": (spider_land, 1, 0.9), "beat": (spider_beat, 3, 0.75)},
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
