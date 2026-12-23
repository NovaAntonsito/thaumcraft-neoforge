"""Synthesises the sounds of the taint structures, of the mother heart and of the infested land: no samples.

Usage: python3 tools/gen_taint_zone_sounds.py [name...]   (needs numpy, scipy and ffmpeg)

What a structure does is mono, so the game fades it with distance, and lasts as long as the clock of TileTaintStructure
says. What the land sounds like is a stereo loop for each tier, without a seam; the heartbeat is not in it, because it
comes from the heart itself.
"""

import sys

import numpy as np

import gen_dungeon_sounds as g
from gen_dungeon_sounds import (N, T, ad, beat, choir, crackle, curve, drone, gcurve, grains, hp, lfo, lp, mix, nb, noise, norm, osc,
                                put, ribs, rock, sat, slap, squelch, st, suck, tear, tok, tt, verb, voice, wet, wide)
from gen_taint_mob_sounds import GAPE, THROAT, chitter, earth, growl, hiss, joints, rng_u, two

HOLLOW = [(260, 70, 1), (540, 90, 0.6), (1500, 200, 0.18)]


def breath(d, a, b, env, width=0.7):
    """Air through a wet hole."""
    n = N(d)
    y = nb(gcurve(n, [(0, a), (d, b)]), a * width, n) + 0.4 * noise(n, a * 1.5, a * 6, -4)
    return y * (0.8 + 0.2 * np.abs(noise(n, 18, 60))) * curve(n, env)


# ---- The structures ----


def mortar_swell():
    """1.6 s of filling up, until it fires."""
    d = 1.6
    n = N(d)
    skin = osc(gcurve(n, [(0, 48), (d, 128)]), n) * curve(n, [(0, 0), (0.3, 0.35), (1.5, 1), (d, 0)]) * (0.6 + 0.4 * np.abs(noise(n, 8, 30)))
    return mix(d + 0.1, (sat(skin, 2), 0, 0.6), (grains(d, [(0, 190), (d, 760)], 190, 0.25, 0.012, [(0, 0.2), (d * 0.9, 1), (d, 0)]), 0, 0.7),
               (tear(0.6, 260), 0.95, 0.35), *((squelch(0.16, 240 + 60 * i), 0.28 * i, 0.25 + 0.08 * i) for i in range(5)))


def mortar_fire():
    n = N(0.9)
    air = hp(noise(n, 300, 6000, -4), 250) * ad(n, 0.004, 0.12)
    return mix(1.4, (slap(58, 0.13, 1.3, 3.2), 0, 1.2), (air, 0, 0.45), (suck(0.12, 700, 200), 0.02, 0.5),
               (grains(0.5, [(0, 900), (0.5, 260)], 420, shape=[(0, 1), (0.5, 0)]), 0.03, 0.7), (squelch(0.35, 330), 0.45, 0.4))


def spore_burst():
    n = N(0.7)
    return mix(0.8, (slap(rng_u(105, 130), 0.05, 1.4), 0, 1), (grains(0.3, [(0, 800), (0.3, 350)], 500), 0.005, 0.7),
               (noise(n, 1200, 7000, -3) * ad(n, 0.03, 0.16), 0.01, 0.13))


def siphon_drink():
    """One swallow going up the root."""
    p = rng_u(190, 240)
    return mix(0.95, (suck(0.4, p, p * 2.6), 0, 0.8), (slap(88, 0.05, 0.6), 0.42, 0.6), (squelch(0.2, p * 1.4), 0.43, 0.4),
               (grains(0.35, [(0, p * 2), (0.35, p * 1.1)], 140, 0.2, 0.016), 0.5, 0.4))


def siphon_bite():
    glass = sum(tok([f, f * 2.76, f * 5.4], 0.05, 0.5) * a for f, a in ((1450, 1), (2130, 0.7), (2870, 0.5)))
    return mix(0.9, (slap(95, 0.05), 0, 0.8), (glass, 0.01, 0.35), (ribs(6, 0.012), 0.02, 0.6),
               *((tok([rng_u(1800, 4200), rng_u(5000, 8000)], 0.03, 0.4), 0.05 + 0.05 * i, 0.3 / (1 + 0.3 * i)) for i in range(8)),
               (suck(0.25, 260, 820), 0.35, 0.6))


def womb_kick():
    return mix(0.6, (slap(rng_u(58, 68), 0.09, 0.4, 2.4), 0, 1), (slap(95, 0.04, 0.6), 0.13, 0.4), (squelch(0.22, 230), 0.03, 0.45),
               (growl(0.35, [(0, 105), (0.35, 82)], HOLLOW, breath=0.6, env=[(0, 0), (0.08, 1), (0.35, 0)]), 0.06, 0.18))


def womb_open():
    cry = two(1.0, [(0, 95), (0.3, 175), (1.0, 88)], GAPE, rough=0.6, env=[(0, 0), (0.2, 1), (0.6, 0.6), (1.0, 0)])
    return mix(1.9, (tear(0.5, 280), 0, 1), (suck(0.3, 170, 640), 0.05, 0.7), (cry, 0.3, 0.45), (slap(66, 0.09, 1.2), 0.42, 1),
               (grains(0.8, [(0, 620), (0.8, 200)], 340, shape=[(0, 1), (0.8, 0)]), 0.42, 0.7), (squelch(0.4, 300), 0.95, 0.35))


def watcher_spot():
    """The eye finds someone: a wet blink and a shriek that rises for as long as the mark on the floor, 1.4 s."""
    d = 1.4
    cry = two(d, [(0, 210), (0.25, 390), (1.2, 610), (d, 560)], GAPE, rough=0.5, breath=0.5, drive=2.4,
              env=[(0, 0), (0.1, 0.6), (1.2, 1), (d, 0)])
    return mix(d + 0.6, (squelch(0.14, 700), 0, 0.6), (verb(mix(d + 0.6, (cry, 0, 1)), 0.9, 0.35), 0.04, 0.7))


def watcher_mark():
    """Under the feet: the ground giving way, faster and faster, for the 1.4 s before the tentacles."""
    d = 1.4
    return mix(d + 0.1, (earth(d, [(0, 0.15), (1.0, 0.7), (1.32, 1), (d, 0)]), 0, 0.9), (chitter(d, 260, 14, [(0, 0.2), (d, 1)]), 0, 0.5),
               (grains(d, [(0, 170), (d, 520)], 170, 0.25, 0.012, [(0, 0.2), (1.3, 1), (d, 0)]), 0, 0.6))


def watcher_strike():
    n = N(0.5)
    whips = [(nb(gcurve(n, [(0, 420), (0.08, 1500), (0.5, 500)]), 600, n) * ad(n, 0.02, 0.06), 0.02 + 0.07 * i, 0.4) for i in range(3)]
    return mix(1.3, (slap(64, 0.12, 1.2, 3), 0, 1.2), (earth(0.6, [(0, 1), (0.6, 0)], 240), 0, 0.7), *whips,
               *((slap(rng_u(95, 130), 0.04, 1.4), 0.12 + 0.09 * i, 0.6) for i in range(3)), (squelch(0.4, 380), 0.3, 0.5))


def bellows_in():
    d = 1.75
    return mix(d + 0.1, (breath(d, 240, 520, [(0, 0), (0.5, 0.5), (1.5, 1), (d, 0)]), 0, 0.5), (joints(1.2, 6), 0.2, 0.3),
               (growl(d, [(0, 52), (d, 74)], HOLLOW, rough=0.8, env=[(0, 0), (1.3, 1), (d, 0)]), 0, 0.3))


def bellows_out():
    d = 1.7
    return mix(d + 0.2, (slap(60, 0.09, 0.8), 0, 0.7), (breath(d, 620, 170, [(0, 0), (0.06, 1), (0.6, 0.6), (d, 0)]), 0, 0.8),
               (growl(d, [(0, 88), (d, 46)], HOLLOW, rough=0.7, breath=0.8, env=[(0, 0), (0.1, 1), (0.7, 0.6), (d, 0)]), 0, 0.5),
               (grains(1.0, [(0, 500), (1.0, 230)], 120, shape=[(0, 1), (1.0, 0)]), 0.1, 0.4))


def ribcage_close():
    hits = []
    for i in range(6):
        hits += [(rock(0.1, 240 + 25 * i, 0.8), 0.05 * i, 0.7), (ribs(3, 0.012), 0.05 * i, 0.9)]
    return mix(1.1, (joints(0.12, 4), 0, 0.5), *hits, (slap(62, 0.1, 0.5, 3), 0.27, 1.1), (squelch(0.2, 330), 0.33, 0.3))


def ribcage_open():
    return mix(1.4, (joints(0.75, 12), 0, 0.7), (tear(0.4, 300), 0.1, 0.4), (suck(0.45, 180, 520), 0.35, 0.5), (ribs(4, 0.01), 0.8, 0.5))


def shell():
    """A blow that a closed rib cage or heart stops."""
    return mix(0.5, (tok([520, 860, 1430, 2300], 0.02, 1), 0, 0.9), (rock(0.09, rng_u(330, 420), 0.7), 0, 0.7), (slap(100, 0.03, 0.4), 0, 0.6))


def grow():
    return mix(1.9, (earth(1.3, [(0, 0.2), (0.9, 1), (1.3, 0)]), 0, 0.7), (joints(1.0, 9), 0.1, 0.5), (suck(0.5, 150, 560), 0.75, 0.6),
               (slap(66, 0.09, 1.1), 1.27, 1), (squelch(0.35, 290), 1.3, 0.6))


def collapse():
    y = [(tear(0.7, 300), 0, 0.7), (two(1.5, [(0, 130), (0.3, 150), (1.5, 40)], HOLLOW, rough=0.7,
                                       env=[(0, 0), (0.1, 1), (0.7, 0.7), (1.5, 0)]), 0.05, 0.6)]
    for _ in range(9):
        t = rng_u(0.25, 1.4)
        y += [(slap(rng_u(60, 110), 0.07, 1.2), t, rng_u(0.4, 0.9)), (ribs(3, 0.01), t, 0.4)]
    return mix(2.6, *y, (grains(1.3, [(0, 520), (1.3, 170)], 300, shape=[(0, 1), (1.3, 0)]), 0.9, 0.6))


# ---- The heart: the blows of the beat fall where the model swells, 0.18 and 0.48 s into it ----


def thump(f, d):
    """Deep, with enough meat above it to come through small speakers and from far away."""
    n = N(0.6)
    return mix(0.7, (beat(f, d), 0, 1), (slap(f * 1.7, d * 0.5, 0.9, 2.6), 0, 0.55), (nb(gcurve(n, [(0, 340), (0.6, 150)]), 150, n) * ad(n, 0.03, 0.1), 0.03, 0.4))


def heart_beat():
    y = mix(1.45, (thump(50, 0.17), 0.18, 1), (thump(66, 0.11), 0.48, 0.7), (grains(0.35, [(0, 300), (0.35, 180)], 130), 0.52, 0.25))
    return verb(y, 1.1, 0.4, 0.4)


def heart_open():
    return mix(2.0, (tear(0.55, 250), 0, 0.9), (suck(0.4, 150, 600), 0.05, 0.7), (slap(56, 0.12, 1), 0.4, 1),
               (two(1.4, [(0, 70), (0.5, 128), (1.4, 60)], GAPE, rough=0.5, env=[(0, 0), (0.3, 1), (0.9, 0.6), (1.4, 0)]), 0.35, 0.6))


def heart_close():
    return mix(0.9, (suck(0.18, 620, 180), 0, 0.5), (slap(60, 0.11, 1.2, 3), 0.16, 1.1), (ribs(4, 0.01), 0.17, 0.5), (squelch(0.25, 300), 0.2, 0.5))


def heart_hurt():
    p = rng_u(92, 112)
    return mix(1.0, (slap(76, 0.07, 1.4), 0, 0.9), (grains(0.3, [(0, 760), (0.3, 300)], 420), 0, 0.6),
               (two(0.75, [(0, p), (0.12, p * 1.6), (0.75, p * 0.7)], GAPE, env=[(0, 0), (0.03, 1), (0.35, 0.7), (0.75, 0)]), 0.02, 0.7))


def heart_death():
    """Four beats that come apart, a last scream and everything it held falling out."""
    d = 2.6
    cry = two(d, [(0, 120), (0.5, 235), (1.4, 190), (d, 38)], GAPE, rough=0.65, drive=2.6, env=[(0, 0), (0.15, 1), (1.4, 0.8), (d, 0)])
    beats = [(thump(rng_u(48, 62), 0.13), t, a) for t, a in ((0, 1), (0.24, 0.9), (0.42, 1), (0.95, 0.8))]
    y = mix(5.2, *beats, (cry, 0.35, 0.85), (tear(0.9, 260), 1.3, 0.6), (slap(48, 0.2, 1.1, 3), 2.35, 1.3), (collapse(), 2.4, 0.6), (thump(44, 0.25), 4.1, 0.5))
    return verb(y, 1.8, 0.4, 0.6)


def tier_up():
    """The whole infestation wakes up a step further."""
    d = 3.4
    horn = sum(two(d, [(0, f), (1.2, f * 1.5), (2.4, f * 1.42), (d, f * 0.9)], HOLLOW, rough=0.35,
                   env=[(0, 0), (1.1, 1), (2.2, 0.8), (d, 0)]) for f in (55, 82.7))
    return verb(mix(5.0, (thump(48, 0.2), 0, 1), (thump(60, 0.13), 0.32, 0.7), (horn, 0.25, 0.5), (earth(2.0, [(0, 0.2), (1.2, 1), (2.0, 0)]), 0.3, 0.4),
                    (chitter(1.6, 420, 18), 0.9, 0.25)), 2.4, 0.5, 0.7)


# ---- The land ----


def zone_enter():
    """Crossing into it: the air goes thick, voices too low to be sure of, and the ground closes behind."""
    n = N(4.6)
    x = np.zeros((2, n))
    for s in (-1, 1):
        put(x, breath(3.2, 160, 420, [(0, 0), (1.9, 1), (3.2, 0)]), 0.05 * (s + 1), 0.35, 0.8 * s)
        put(x, choir(65.4 if s < 0 else 69.3, N(3.6), "o") * curve(N(3.6), [(0, 0), (1.8, 1), (3.6, 0)]), 0.3, 0.3, 0.5 * s)
        put(x, chitter(0.9, 520, 16), 1.5 + 0.25 * s, 0.12, 0.9 * s)
    put(x, thump(44, 0.3), 1.85, 0.9)
    put(x, squelch(0.6, 260), 1.95, 0.25, -0.3)
    return verb(x, 2.8, 0.6, 0.6)


def zone_drip():
    """Something wet, not far."""
    f = rng_u(420, 900)
    m = rng_u(0, 1)
    if m < 0.5:
        y = mix(1.6, *((grains(0.05, [(0, f * q), (0.05, f * q * 1.6)], 90, 0.1, 0.02), t, a) for t, q, a in ((0, 1, 1), (0.21, 1.3, 0.5), (0.5, 0.9, 0.3))))
    else:
        y = mix(1.6, (squelch(rng_u(0.25, 0.5), f * 0.5), 0, 0.7), (joints(0.5, 5), 0.2, 0.3))
    return verb(y, 1.5, 0.5, 0.7)


def zone_moan():
    """A throat a long way off."""
    d = rng_u(1.6, 2.4)
    p = rng_u(62, 105)
    y = growl(d, [(0, p), (d * 0.4, p * rng_u(1.2, 1.6)), (d, p * 0.75)], HOLLOW, rough=0.35, breath=0.7, env=[(0, 0), (d * 0.35, 1), (d, 0)])
    return verb(mix(d + 1.8, (lp(y, 1500), 0, 1)), 2.6, 0.8, 0.4)


def breathing(x, times, a, b, gain):
    """The land breathes: in on one side, out on the other."""
    p = T / times
    for i in range(times):
        put(x, breath(p * 0.45, a, b, [(0, 0), (p * 0.3, 1), (p * 0.45, 0)]), i * p, gain * 0.8, -0.35, True)
        put(x, breath(p * 0.5, b, a * 0.8, [(0, 0), (p * 0.12, 1), (p * 0.5, 0)]), i * p + p * 0.47, gain, 0.35, True)


def scatter(x, make, count, lo, hi):
    for i in range(count):
        put(x, make(), (T * i / count + rng_u(0, T / count)) % T, rng_u(lo, hi), rng_u(-0.9, 0.9), True)


def zone(tier):
    n = N(T)
    x = wide(lambda: noise(n, 70, 520, -4) * lfo(n, 6, 0.35, 0.9) * 0.6 + noise(n, 900, 4500, -5) * lfo(n, 7, 0.0, 0.22) * 0.5)
    # Fibres stretching and the wet under them.
    scatter(x, lambda: squelch(rng_u(0.2, 0.5), rng_u(240, 560)), 6 + 4 * tier, 0.08, 0.2 + 0.03 * tier)
    scatter(x, lambda: joints(rng_u(0.5, 1.0), 6), 3 + tier, 0.06, 0.16)
    scatter(x, lambda: grains(0.05, [(0, 600), (0.05, 1000)], 90, 0.2, 0.02), 14, 0.08, 0.3)
    if tier == 1:
        x += st(drone([55, 82.5, 116.5], [0.18, 0.13, 0.07]))
        return verb(x, 2.0, 0.45, 0.6, True)
    breathing(x, 4 if tier == 2 else 6, 190, 430, 0.42 if tier == 2 else 0.5)
    scatter(x, lambda: growl(rng_u(1.4, 2.2), [(0, rng_u(60, 80)), (1.0, rng_u(80, 115)), (2.2, 58)], HOLLOW, rough=0.4, breath=0.6,
                             env=[(0, 0), (0.6, 1), (1.4, 0)]), 5 if tier == 2 else 7, 0.15, 0.3)
    scatter(x, lambda: chitter(rng_u(0.4, 0.9), rng_u(350, 800), 20), 6, 0.05, 0.12)
    if tier == 2:
        x += st(drone([49, 73.5, 104, 147], [0.24, 0.17, 0.1, 0.05]))
        return verb(x, 2.2, 0.5, 0.6, True)
    # The veins: blood running under everything, and a choir that never lets go of its half tone.
    x += wide(lambda: nb(150 * (1 + 0.15 * lfo(n, 8, -1, 1)), 90, n, True) * lfo(n, 9, 0.25, 0.8) * 0.45)
    for f, pan in ((round(98 * T) / T, -0.5), (round(103.8 * T) / T, 0.5)):
        put(x, choir(f, n, "o", True) * lfo(n, 5, 0.05, 1) * 0.2, 0, 1, pan)
    x += st(drone([43.7, 46.3, 65.4, 92.5], [0.3, 0.2, 0.2, 0.1]))
    return verb(x, 2.8, 0.55, 0.6, True)


# name: (maker, takes, peak). The warnings and the heart are the loudest; what repeats all the time sits low.
SHOTS = {
    "mortar_swell": (mortar_swell, 1, 0.75), "mortar_fire": (mortar_fire, 1, 0.95), "spore_burst": (spore_burst, 2, 0.7),
    "siphon_drink": (siphon_drink, 3, 0.45), "siphon_bite": (siphon_bite, 1, 0.75),
    "womb_kick": (womb_kick, 3, 0.8), "womb_open": (womb_open, 1, 0.9),
    "watcher_spot": (watcher_spot, 1, 0.9), "watcher_mark": (watcher_mark, 1, 0.9), "watcher_strike": (watcher_strike, 1, 0.95),
    "bellows_in": (bellows_in, 1, 0.5), "bellows_out": (bellows_out, 1, 0.7),
    "ribcage_close": (ribcage_close, 1, 0.95), "ribcage_open": (ribcage_open, 1, 0.65), "shell": (shell, 2, 0.75),
    "grow": (grow, 1, 0.8), "collapse": (collapse, 1, 0.9),
    "heart_beat": (heart_beat, 1, 0.95), "heart_open": (heart_open, 1, 0.9), "heart_close": (heart_close, 1, 0.8),
    "heart_hurt": (heart_hurt, 2, 0.8), "heart_death": (heart_death, 1, 0.95), "tier_up": (tier_up, 1, 0.95),
    "zone_enter": (zone_enter, 1, 0.8), "zone_drip": (zone_drip, 4, 0.6), "zone_moan": (zone_moan, 4, 0.6),
}


def main():
    only = sys.argv[1:]
    for s, (name, (make, takes, peak)) in enumerate(SHOTS.items()):
        if only and name not in only:
            continue
        for i in range(1, takes + 1):
            g.seed(9000 + 10 * s + i)
            x = make()
            dry = x.ndim == 2 or name == "heart_beat" or name.startswith("zone")
            g.write(g.shot(x if dry else wet(x, 0.12, 0.03)) * peak / 0.84, "thaumcraft", f"taint/{name}{i if takes > 1 else ''}")
    for tier in (1, 2, 3):
        if not only or f"zone{tier}" in only:
            g.seed(9900 + tier)
            g.write(g.loop(zone(tier)), "thaumcraft", f"taint/zone{tier}")


if __name__ == "__main__":
    main()
