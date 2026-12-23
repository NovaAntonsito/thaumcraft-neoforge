"""Synthesises the sounds of the void labyrinths out of noise and sines: no samples, nothing borrowed.

Usage: python3 tools/gen_dungeon_sounds.py   (needs numpy, scipy and ffmpeg)

The ambient loops are periodic all the way through (noise, sweeps and reverb wrap round), so they have no seam. Sounds
that come from a place are mono, which the game needs to fade them with distance; those only the player hears are stereo.
"""

import subprocess
from pathlib import Path
import numpy as np
from scipy.signal import butter, sosfilt, fftconvolve

SR = 44100
rng = np.random.default_rng(7)


def seed(s):
    global rng
    rng = np.random.default_rng(s)


def N(t):
    return int(round(t * SR))


def tt(n):
    return np.arange(n) / SR


def norm(x, p=1.0):
    return x * (p / (np.abs(x).max() + 1e-12))


def noise(n, lo=20, hi=16000, tilt=0.0):
    """Band noise, periodic in n (so it loops). tilt in dB per octave."""
    m = n // 2 + 1
    f = np.fft.rfftfreq(n, 1 / SR)
    F = np.maximum(f, 1)
    g = 1 / (1 + (lo / F) ** 6) / (1 + (F / hi) ** 6) * (F / 500) ** (tilt / 6.02)
    g[0] = 0
    x = np.fft.irfft((rng.normal(size=m) + 1j * rng.normal(size=m)) * g, n)
    return x / x.std()


def lfo(n, h=4, lo=0.0, hi=1.0):
    """Slow periodic random curve with h cycles at most."""
    t = np.arange(n) / n
    x = sum(rng.normal() / np.sqrt(k) * np.sin(2 * np.pi * (k * t + rng.random())) for k in range(1, h + 1))
    x = (x - x.min()) / (x.max() - x.min())
    return lo + (hi - lo) * x


def phase(f, n, loop=False):
    f = np.broadcast_to(np.asarray(f, float), (n,))
    p = np.cumsum(f) / SR
    if loop:
        p = p * (max(1, round(p[-1])) / p[-1])
    return 2 * np.pi * p


def osc(f, n, loop=False, ph=None):
    return np.sin(phase(f, n, loop) + (rng.random() * 6.28 if ph is None else ph))


def nb(f, bw, n, loop=False):
    """Narrow noise whose centre follows f: whistles, breath, voices."""
    a, b = noise(n, 0.01, bw / 2), noise(n, 0.01, bw / 2)
    p = phase(f, n, loop)
    return (a * np.cos(p) - b * np.sin(p)) / 1.41


def curve(n, pts):
    """pts: (time, value)."""
    a = np.array(pts, float)
    return np.interp(tt(n), a[:, 0], a[:, 1])


def gcurve(n, pts):
    a = np.array(pts, float)
    return np.exp(np.interp(tt(n), a[:, 0], np.log(a[:, 1])))


def ad(n, a, d, p=1.0):
    t = tt(n)
    return np.minimum(1, t / max(a, 1e-4)) ** p * np.exp(-np.maximum(0, t - a) / d)


def lp(x, f, o=2):
    return sosfilt(butter(o, min(f, 20000), "low", fs=SR, output="sos"), x)


def hp(x, f, o=2):
    return sosfilt(butter(o, f, "high", fs=SR, output="sos"), x)


def bp(x, a, b, o=2):
    return sosfilt(butter(o, [a, b], "band", fs=SR, output="sos"), x)


def sat(x, k=2.0):
    return np.tanh(x * k) / np.tanh(k)


def modal(n, fs, ds, amps=None):
    t = tt(n)
    amps = np.ones(len(fs)) if amps is None else amps
    y = sum(a * np.exp(-t / d) * np.sin(2 * np.pi * f * t + rng.random() * 6.28) for f, d, a in zip(fs, ds, amps) if f < 18000)
    y[: N(0.0008)] *= np.linspace(0, 1, N(0.0008))
    return y


def voice(f0, n, formants, K=40, loop=False, breath=0.12, vib=0.0):
    """Additive throat: harmonics of f0 weighted by formants [(freq, width, gain)]."""
    if vib:
        f0 = f0 * (1 + vib * np.sin(2 * np.pi * (round(5.1 * n / SR) / (n / SR)) * tt(n) + rng.random() * 6.28))
    f0 = np.broadcast_to(np.asarray(f0, float), (n,))
    p = phase(f0, n, loop)
    y = np.zeros(n)

    def w(f):
        return sum(g / (1 + ((f - c) / b) ** 2) for c, b, g in formants)

    for k in range(1, K + 1):
        if k * f0.min() > 9000:
            break
        y += np.sin(k * p + rng.random() * 6.28) * w(k * f0) / k**0.35
    y /= y.std()
    return y + breath * sum(g * nb(c, b * 2.5, n) for c, b, g in formants)


def bubble(f, d, rise=3.0):
    n = N(d * 6)
    t = tt(n)
    return np.sin(2 * np.pi * (f * t + f * rise * t * t / 2)) * np.exp(-t / d) * np.minimum(1, t / 0.002)


def put(buf, x, t, g=1.0, pan=0.0, wrap=False):
    """buf mono (n,) or stereo (2,n)."""
    n = buf.shape[-1]
    i = N(t)
    gs = [g] if buf.ndim == 1 else [g * np.cos((pan + 1) * np.pi / 4) * 1.41, g * np.sin((pan + 1) * np.pi / 4) * 1.41]
    for c, q in enumerate(gs):
        b = buf if buf.ndim == 1 else buf[c]
        if wrap:
            np.add.at(b, (i + np.arange(len(x))) % n, x * q)
        else:
            m = min(len(x), n - i)
            if m > 0:
                b[i : i + m] += x[:m] * q


def ir(t60, bright=1.0, pre=0.012):
    n = N(t60 * 1.1)
    t = tt(n)
    y = np.zeros(n)
    for lo, hi, r, g in [
        (40, 250, 1.1, 1),
        (250, 1200, 1, 1),
        (1200, 4000, 0.65, 0.7 * bright),
        (4000, 12000, 0.32, 0.5 * bright),
    ]:
        y += noise(n, lo, hi) * np.exp(-6.9 * t / (t60 * r)) * g * np.sqrt((hi - lo) / 3000)
    y = np.concatenate([np.zeros(N(pre)), y * np.minimum(1, t / 0.01)])
    return y / np.sqrt((y**2).sum())


def verb(x, t60, wet, bright=1.0, loop=False, stereo=None):
    """Mono stays mono unless stereo; loop convolves in a circle so the tail wraps round."""
    st = x.ndim == 2 if stereo is None else stereo
    X = x if x.ndim == 2 else np.stack([x, x]) if st else x[None]
    out = []
    for c in X:
        h = ir(t60, bright)
        n = len(c)
        w = np.fft.irfft(np.fft.rfft(c) * np.fft.rfft(h, n), n) if loop else fftconvolve(c, h)[:n]
        out.append(c * (1 - wet * 0.4) + w * wet)
    return np.stack(out) if st else out[0]


def st(l):
    return np.stack([l, l])


def wide(f):
    """Two independent takes of a generator: a wide stereo bed."""
    return np.stack([f(), f()])


def fade(x, a=0.002, b=0.05):
    n = x.shape[-1]
    e = np.ones(n)
    e[: N(a)] = np.linspace(0, 1, N(a))
    e[-N(b) :] *= np.linspace(1, 0, N(b)) ** 1.5
    return x * e


def rock(d=0.25, f=300, hard=1.0):
    """One stone hit: dull inharmonic body and a gritty edge."""
    n = N(d * 5)
    fs = f * np.array([1, 1.47, 2.09, 2.56, 3.39, 4.6]) * rng.uniform(0.94, 1.06, 6)
    y = modal(n, fs, d * np.array([0.5, 0.35, 0.25, 0.2, 0.13, 0.09]), [1, 0.8, 0.6, 0.5, 0.4, 0.3])
    return (
        y * 0.6
        + hard * noise(n, 700, 7000, -3) * ad(n, 0.001, d * 0.1) * 0.8
        + hard * 0.5 * noise(n, 200, 2500, -3) * ad(n, 0.004, d * 0.3)
    )


def crackle(n, rate, lo=1500, hi=9000, dens=None):
    y = np.zeros(n)
    for _ in range(rng.poisson(rate * n / SR)):
        i = rng.integers(0, n - 1)
        g = rng.pareto(2.2) + 0.2
        if dens is not None:
            g *= dens[i]
        m = N(rng.uniform(0.001, 0.012))
        m = min(m, n - i)
        y[i : i + m] += rng.normal(size=m) * np.exp(-np.arange(m) / (m / 4 + 1)) * min(g, 5)
    return bp(y, lo, hi)


def squelch(d=0.25, f=500, wet=1.0):
    """Meat: throaty noise sliding between formants, torn by a rough flutter, with bubbles in it."""
    n = N(d * 1.6)
    e = ad(n, d * 0.12, d * 0.4)
    a = nb(gcurve(n, [(0, f * 2.2), (d * 0.4, f * 0.7), (d * 1.5, f * 1.5)]), f * 0.5, n)
    b = nb(gcurve(n, [(0, f * 3.5), (d * 0.5, f * 5.5), (d * 1.5, f * 2.6)]), f * 0.9, n) * 0.45
    fl = np.abs(noise(n, 15, 70)) ** 0.8
    y = (a + b) * e * (0.35 + fl * 0.8) + lp(noise(n, 60, 260), 260) * ad(n, 0.004, d * 0.25) * 0.9
    for _ in range(int(7 * wet)):
        put(
            y,
            bubble(rng.uniform(1.1, 4) * f, rng.uniform(0.006, 0.02), rng.uniform(4, 18)),
            rng.uniform(0, d),
            rng.uniform(0.25, 0.9),
        )
    return y


def bell(n, f, d, kind="void"):
    r = {
        "void": [0.5, 1, 1.19, 1.56, 2, 2.66, 3.36, 4.2],
        "glass": [1, 2.76, 5.4, 8.93, 1.004, 2.75],
        "soft": [1, 2, 3.01, 4.1, 1.003, 0.5],
    }[kind]
    return modal(n, f * np.array(r), [d / (1 + 0.55 * i) for i in range(len(r))], [1 / (1 + 0.6 * i) for i in range(len(r))])


def choir(f, n, vowel="a", loop=False, parts=5):
    F = {
        "a": [(700, 110, 1), (1150, 130, 0.6), (2700, 200, 0.25)],
        "o": [(420, 90, 1), (800, 110, 0.5), (2500, 200, 0.12)],
        "u": [(320, 80, 1), (700, 90, 0.25), (2300, 200, 0.06)],
    }[vowel]
    y = np.zeros(n)
    for _ in range(parts):
        y += voice(
            f * rng.uniform(0.993, 1.007) * (1 + (0 if loop else 0.004) * lfo(n, 6, -1, 1)),
            n,
            F,
            24,
            loop,
            0.1,
            rng.uniform(0.002, 0.006),
        )
    return y / parts**0.5


ROOT = Path(__file__).resolve().parents[1]
ADDON = "voidexpeditions"
T = 24.0  # length of the ambient loops, in seconds
n = N(T)


def drone(fs, amps, dep=0.5):
    return sum(a * osc(round(f * T) / T, n) * lfo(n, 5, 1 - dep, 1) for f, a in zip(fs, amps))


def cracks():
    x = wide(lambda: noise(n, 45, 260, -4) * lfo(n, 6, 0.3, 0.9) * 0.8)
    for i in range(6):
        m = N(rng.uniform(2.2, 3.8))
        d = m / SR
        f0 = rng.uniform(48, 80)
        g = voice(
            gcurve(m, [(0, f0), (d * 0.4, f0 * 1.35), (d * 0.7, f0 * 1.2), (d, f0 * 0.8)]) * (1 + 0.02 * noise(m, 3, 25)),
            m,
            [(330, 60, 1), (610, 80, 0.7), (1240, 120, 0.35)],
            40,
            False,
            0.5,
        )
        g *= np.sin(np.pi * np.arange(m) / m) ** 1.5 * (0.55 + 0.45 * np.abs(noise(m, 6, 30)))
        put(x, g, i * 4 + rng.uniform(0, 1), 0.42, rng.uniform(-0.7, 0.7), True)
    for i in range(7):
        t0 = rng.uniform(0, T)
        p = rng.uniform(-0.8, 0.8)
        put(x, rock(0.35, rng.uniform(140, 260)), t0, 0.8, p, True)
        for _ in range(16):
            put(
                x,
                rock(0.04, rng.uniform(700, 2200)),
                (t0 + 0.1 + rng.exponential(0.6)) % T,
                rng.uniform(0.05, 0.3),
                p + rng.uniform(-0.1, 0.1),
                True,
            )
    return verb(x, 2.8, 0.6, 0.8, True)


def beat(f=52, d=0.16):
    m = N(0.7)
    return sat(
        np.sin(phase(gcurve(m, [(0, f * 2.6), (0.05, f * 1.2), (0.6, f * 0.8)]), m)) * ad(m, 0.006, d)
        + 0.5 * noise(m, 80, 420, -4) * ad(m, 0.006, 0.05),
        1.8,
    )


def living():
    x = wide(lambda: noise(n, 60, 420, -4) * lfo(n, 9, 0.2, 0.55) * 0.6)
    for i in range(16):
        t = i * 1.5
        put(x, beat(56, 0.16), t, 0.95, -0.1, True)
        put(x, beat(70, 0.11), t + 0.33, 0.65, 0.15, True)
        m = N(0.5)
        put(x, nb(gcurve(m, [(0, 380), (0.5, 190)]), 160, m) * ad(m, 0.05, 0.12), t + 0.04, 0.3, rng.uniform(-0.6, 0.6), True)
    for _ in range(12):
        put(
            x,
            squelch(rng.uniform(0.2, 0.5), rng.uniform(260, 520)),
            rng.uniform(0, T),
            rng.uniform(0.1, 0.28),
            rng.uniform(-0.9, 0.9),
            True,
        )
    return verb(x + st(drone([49, 73.5, 98.4], [0.25, 0.2, 0.15])), 1.6, 0.45, 0.5, True)


def drifting():
    x = np.zeros((2, n))
    t = tt(n) / T
    for c, o in enumerate((0, 0.03)):
        ph0 = 0.0
        for k in range(7, -1, -1):  # an endless fall: octaves sinking, each fading in on top and out below
            u = (k / 8 - t / 8 + o / 8) % 1
            f = 32 * 2 ** (u * 7)
            ph = ph0 + 2 * np.pi * np.cumsum(f) / SR
            ph0 = ph[-1]
            x[c] += np.sin(ph) * np.exp(-(((u - 0.42) / 0.17) ** 2)) * 0.45
    x += wide(lambda: noise(n, 40, 220, -3) * (0.55 + 0.45 * np.sin(2 * np.pi * tt(n) * 6 / T)) * 0.6)
    put(x, nb(220 * (1 + 0.02 * lfo(n, 8, -1, 1)), 18, n, True) * lfo(n, 7) ** 2 * 0.5, 0, 1, -0.5)
    put(x, nb(233 * (1 + 0.02 * lfo(n, 8, -1, 1)), 18, n, True) * lfo(n, 7) ** 2 * 0.5, 0, 1, 0.5)
    for i in range(6):
        m = N(2.6)
        put(
            x,
            bell(m, rng.choice([311, 370, 466, 622]), 0.8)[::-1] * fade(np.ones(m), 0.3, 0.03),
            i * 4 + rng.uniform(0, 1.3),
            0.3,
            rng.uniform(-0.8, 0.8),
            True,
        )
    return verb(x, 5, 0.9, 0.7, True)


def fall():
    """The whispers around whoever is dropping, about as long as the drop."""
    m = N(2.2)
    x = np.zeros((2, m))
    for k in range(9):
        q = N(rng.uniform(0.25, 0.5))
        d = q / SR
        f = rng.choice([420, 560, 760])
        e = np.sin(np.pi * np.arange(q) / q) ** 1.5
        put(
            x,
            (
                nb(gcurve(q, [(0, f), (d, f * rng.uniform(0.6, 1.6))]), 120, q)
                + 0.7 * nb(f * 2.6, 260, q)
                + 0.6 * noise(q, 3500, 8500) * np.abs(noise(q, 6, 18))
            )
            * e,
            0.02 + k * 0.1,
            0.2 + 0.07 * k,
            (-1) ** k * rng.uniform(0.2, 0.8),
        )
    q = N(1.25)
    put(
        x,
        voice(gcurve(q, [(0, 230), (1.25, 62)]), q, [(600, 130, 1), (1050, 160, 0.6), (2600, 300, 0.2)], 40, False, 0.5)
        * np.sin(np.pi * np.linspace(0, 1, q) ** 1.6) ** 1.3,
        0,
        0.4,
    )
    return verb(x, 1.6, 0.45)


def fall_return():
    """Back on solid ground: a thud and the last breath of the void letting go."""
    m = N(1.3)
    x = np.zeros(m)
    put(x, beat(50, 0.25), 0, 1.1)
    q = N(1)
    put(x, nb(gcurve(q, [(0, 900), (1, 330)]), 260, q) * ad(q, 0.02, 0.2), 0, 0.6)
    return verb(x, 1.6, 0.45)


def lock_grind():
    """The wheels turning from the tablet going in until the doorway opens, 101 ticks later, straining at the end."""
    r = N(5.05)
    x = np.zeros(N(5.6))
    e = curve(r, [(0, 0), (0.3, 0.5), (3.9, 0.8), (4.2, 0.75), (4.95, 1.15), (5.05, 0)])
    g = (
        noise(r, 90, 1800, -4) * (0.3 + np.abs(noise(r, 10, 45))) * (0.6 + 0.4 * np.sin(phase(curve(r, [(0, 2), (5.05, 5)]), r)))
        + crackle(r, 90, 600, 4000) * 0.35
    )
    x[:r] += g * e * 0.42
    x[:r] += (
        voice(
            gcurve(r, [(0, 38), (5.05, 58)]) * (1 + 0.03 * noise(r, 4, 30)),
            r,
            [(210, 60, 1), (480, 90, 0.6), (1100, 150, 0.3)],
            40,
        )
        * e
        * 0.22
    )
    put(x, rock(0.4, 190), 0, 1.0)
    put(x, beat(62, 0.12), 0, 0.8)
    return verb(x, 1.6, 0.4, 0.8)


def lock_cube():
    """One cube of an arm pulling back into the lock."""
    x = np.zeros(N(0.5))
    put(x, rock(0.13, 330 * rng.uniform(0.94, 1.06), 0.9), 0, 0.55)
    q = N(0.4)
    put(x, modal(q, [520, 1340, 2010, 3100], [0.09, 0.06, 0.05, 0.03]), 0, 0.16)
    return verb(x, 0.7, 0.25, 0.8)


def lock_ring():
    """The last cube of a round, when all four arms are one shorter: a heavy catch."""
    x = np.zeros(N(1.1))
    put(x, rock(0.4, 212 * rng.uniform(0.96, 1.04)), 0, 1.0)
    put(x, beat(62, 0.12), 0, 0.8)
    q = N(1)
    put(x, modal(q, [440, 1130, 1790, 2890], [0.2, 0.14, 0.1, 0.06]), 0, 0.3)
    return verb(x, 1.4, 0.35, 0.8)


def lock_open():
    """The doorway gives way and the rubble settles."""
    x = np.zeros(N(2.6))
    put(x, rock(0.9, 95), 0, 1.5)
    put(x, beat(38, 0.5), 0, 1.7)
    for _ in range(30):
        put(x, rock(0.05, rng.uniform(500, 2000)), 0.1 + rng.exponential(0.45), rng.uniform(0.08, 0.35))
    return verb(x, 1.6, 0.4, 0.8)


def trap():
    m = N(0.95)
    f = gcurve(m, [(0, 190), (0.06, 330), (0.3, 95), (0.95, 60)])
    x = voice(f * (1 + 0.06 * noise(m, 25, 90)), m, [(560, 130, 1), (1300, 220, 0.8), (2700, 350, 0.5)], 40, False, 0.7) * ad(
        m, 0.02, 0.16
    )
    x = sat(x * 0.5, 2.5)
    put(x, noise(N(0.4), 1000, 8000, -2) * ad(N(0.4), 0.001, 0.02), 0, 0.7)
    put(x, beat(66, 0.1), 0.01, 0.8)
    return verb(x, 0.7, 0.3)


def encounter():
    m = N(5)
    x = np.zeros((2, m))
    q = N(4.4)
    r = N(0.6)
    put(x, bell(r, 293.7, 0.4)[::-1] * (np.arange(r) / r) ** 2, 0, 0.5)
    put(x, bell(q, 146.8, 2.2), 0.6, 1)
    put(x, bell(q, 147.6, 2.2), 0.6, 0.7, 0.4)
    put(x, noise(N(0.3), 400, 5000) * ad(N(0.3), 0.001, 0.015), 0.6, 0.5)
    put(x, bell(N(3), 220, 1.4), 1.5, 0.5, -0.4)
    put(x, bell(N(2.6), 311.1, 1.2), 2.1, 0.4, 0.4)
    put(x, choir(73.4, q, "o", False, 4) * curve(q, [(0, 0), (1.2, 1), (4.4, 0)]), 0.6, 0.22)
    return verb(x, 4, 0.7)


def victory():
    m = N(8.5)
    x = np.zeros((2, m))
    for t, d, ch in [
        (0, 1.7, (73.4, 146.8, 220, 349.2)),
        (1.6, 1.7, (58.3, 146.8, 233.1, 349.2)),
        (3.2, 1.5, (55, 164.8, 277.2, 329.6)),
        (4.6, 3.6, (73.4, 146.8, 220, 293.7, 370, 587.3)),
    ]:
        for i, f in enumerate(ch):
            q = N(d + 0.25)
            put(
                x,
                choir(f, q, "a" if i else "o", False, 4)
                * curve(q, [(0, 0), (0.18, 1), (d - 0.1 if d < 3 else 1.6, 0.85), (d + 0.25, 0)]),
                t,
                0.2,
                (i - 1.5) * 0.4,
            )
    q = N(3.6)
    put(x, bell(q, 146.8, 1.8), 4.6, 0.5)
    put(x, bell(q, 1174.7, 1.2, "soft"), 4.62, 0.16, 0.5)
    put(x, beat(46, 0.5), 4.6, 1.2)
    return verb(x, 3.8, 0.6)


def grains(d, f, rate, spread=0.35, ring=0.006, shape=None, rise=6):
    """Wet tissue: hundreds of tiny sticky pops, each a damped chirp near the moving pitch f(t) of the cavity."""
    n = N(d + 0.08)
    y = np.zeros(n)
    c = gcurve(N(d), f)
    e = curve(N(d), shape or [(0, 1), (d, 0.2)])
    for t in np.sort(rng.uniform(0, d, int(rate * d))):
        i = min(int(t * SR), N(d) - 1)
        q = c[i] * np.exp(rng.normal() * spread)
        r = ring * rng.uniform(0.5, 1.8) * (600 / q) ** 0.4
        put(y, bubble(q, r, rise), t, e[i] * min(rng.pareto(2.5) + 0.25, 3))
    return y


def slap(f=95, d=0.045, wet=0.8, drive=2.2):
    """The weight of the meat: a soft low body and a flat wet smack."""
    n = N(0.35)
    y = np.sin(
        phase(
            gcurve(n, [(0, f * 2.4), (0.025, f * 1.3), (0.35, f * 0.85)]),
            n,
        )
    ) * ad(n, 0.003, d)
    y += noise(n, 180, 900, -4) * ad(n, 0.003, 0.022) * 0.6 * wet + noise(n, 900, 3200, -4) * ad(n, 0.001, 0.009) * 0.35 * wet
    return sat(y, drive)


def suck(d=0.16, a=260, b=900, g=1.0):
    """Meat letting go of a boot: a cavity that opens upwards."""
    n = N(d)
    e = np.linspace(0, 1, n) ** 1.6 * np.minimum(1, (n - np.arange(n)) / N(0.02))
    y = grains(d, [(0, a), (d, b)], 260, 0.2, 0.007, [(0, 0.1), (d * 0.8, 1), (d, 0.4)])
    y[:n] += nb(gcurve(n, [(0, a), (d, b)]), a * 0.35, n) * e * 0.6 * np.abs(noise(n, 30, 140))
    return g * y


def tear(d=0.3, f=420):
    """Fibres giving way one after another, faster and faster."""
    y = np.zeros(N(d + 0.15))
    t = 0.0
    while t < d:
        q = N(0.05)
        u = t / d
        put(
            y,
            nb(f * rng.uniform(0.8, 1.9) * (1 + u * 0.6), 380, q) * ad(q, 0.001, rng.uniform(0.004, 0.012)),
            t,
            rng.uniform(0.4, 1),
        )
        put(y, bubble(f * rng.uniform(0.5, 1), 0.008, 5), t, 0.7)
        t += rng.uniform(0.006, 0.034) * (1.3 - u)
    return y


def mix(T, *p):
    y = np.zeros(N(T))
    for x, t, g in p:
        put(y, x, t, g)
    return y


def tok(fs, r=0.007, click=1.0, g=1.0):
    """Dry bone: a hard click and modes that die in a few milliseconds, no room at all."""
    n = N(0.09)
    fs = np.array(fs) * g
    return modal(n, fs, r * (fs[0] / fs) ** 0.6, [1 / (1 + 0.35 * i) for i in range(len(fs))]) + click * noise(
        n, 1200, 7500, -2
    ) * ad(n, 0.0003, 0.0016)


def wet(x, d, a):
    """The shine on top of the meat: spit-sized pops."""
    return (
        x
        + a
        * np.abs(x).max()
        * norm(mix(len(x) / SR, (grains(d, [(0, 2600), (d * 0.4, 1500), (d, 1900)], 700, 0.4, 0.0035), 0.004, 1)))[: len(x)]
    )


def flesh_break():
    return mix(
        0.9,
        (tear(0.34, 360), 0, 0.8),
        (slap(80, 0.06), 0.02, 0.7),
        (slap(95, 0.07), 0.33, 1),
        (grains(0.25, [(0, 520), (0.25, 260)], 380), 0.33, 0.7),
    )


def flesh_step():
    return mix(
        0.4,
        (slap(100, 0.03), 0, 0.7),
        (grains(0.09, [(0, 420), (0.09, 300)], 300), 0.004, 0.5),
        (suck(0.12, 260, 820), 0.1, 0.55),
    )


RIBS = [1020, 1330, 2700, 4300]


def ribs(m, r):
    y = np.zeros(N(0.45))
    t = 0.0
    for i in range(m):
        put(y, tok(RIBS, r, 1, rng.uniform(0.8, 1.5)), t, 1 if i == 0 else rng.uniform(0.25, 0.7))
        t += rng.uniform(0.4, 1.6) * 0.012
    return y


def bone_break():
    return ribs(9, 0.0045)


def bone_step():
    y = np.zeros(N(0.16))
    put(y, tok(RIBS, 0.0045 * 0.85, 0.8, rng.uniform(0.93, 1.07)), 0, 1)
    put(y, ribs(3, 0.0045 * 0.6), 0.008, 0.4)
    return y


def nodule():
    """An eyeball of a thing: it is sucked out, pops and spills its jelly."""
    pop = mix(0.2, (bubble(210, 0.022, 14), 0, 1), (slap(130, 0.025, 1.2), 0, 0.9))
    return mix(
        1,
        (suck(0.2, 180, 520), 0, 0.7),
        (pop, 0.2, 1.3),
        (slap(65, 0.09, 0.5, 3), 0.2, 0.9),
        (grains(0.5, [(0, 480), (0.2, 220), (0.5, 160)], 260, 0.3, 0.014, None, 3), 0.21, 1),
    )


def nodule_step():
    return mix(
        0.35,
        (slap(85, 0.04), 0, 0.9),
        (bubble(190, 0.03, 8), 0.01, 0.7),
        (grains(0.1, [(0, 360), (0.1, 220)], 200, 0.3, 0.011), 0.01, 0.6),
    )


def block(name, s, brk, step, juicy):
    """Three breaks and four steps of a block."""
    seed(s)
    fin = lambda x, p: norm(fade(hp(x, 45), 0.0003, 0.02), p)
    brks = []
    b = brk()
    brks.append(fin(wet(b, 0.45, 0.34) if juicy else b, 0.84))
    for i in range(4):
        x = step()
        write(fin(wet(x, 0.09, 0.3) if juicy else x, 0.5), ADDON, f"block/{name}_step{i+1}")
    for i in range(2):
        b = brk()
        brks.append(fin(wet(b, 0.45, 0.34) if juicy else b, 0.84))
    for i, b in enumerate(brks):
        write(b, ADDON, f"block/{name}_break{i+1}")


def shelve(x):
    """Ease the deep bass until enough sits above 200 Hz to be heard on small speakers."""
    f = np.fft.rfftfreq(x.shape[-1], 1 / SR)
    X = np.fft.rfft(x)
    for db in range(0, 19, 2):
        Y = X * 10 ** (-db / 20 * (1 / (1 + (f / 170) ** 4)))
        P = np.abs(np.atleast_2d(Y)) ** 2
        if P[:, f > 200].sum() / P.sum() > 0.42:
            break
    return np.fft.irfft(Y, x.shape[-1])


def write(x, mod, name):
    x = np.atleast_2d(x)
    path = (
        ROOT if mod == "thaumcraft" else ROOT / "addons/void-expeditions"
    ) / f"src/main/resources/assets/{mod}/sounds/{name}.ogg"
    path.parent.mkdir(parents=True, exist_ok=True)
    pcm = (np.clip(x.T, -1, 1) * 32767).astype("<i2").tobytes()
    subprocess.run(
        [
            "ffmpeg",
            "-y",
            "-loglevel",
            "error",
            "-f",
            "s16le",
            "-ar",
            str(SR),
            "-ac",
            str(len(x)),
            "-i",
            "-",
            "-map_metadata",
            "-1",
            "-fflags",
            "+bitexact",
            "-flags",
            "+bitexact",
            "-serial_offset",
            "1",
            "-c:a",
            "libvorbis",
            "-q:a",
            "5",
            str(path),
        ],
        input=pcm,
        check=True,
    )


def loop(x):
    x = shelve(x)
    f = np.fft.rfftfreq(x.shape[-1], 1 / SR)
    x = np.fft.irfft(np.fft.rfft(x) / (1 + (28 / np.maximum(f, 0.1)) ** 4), x.shape[-1])
    x = x * 10 ** (-21 / 20) / np.sqrt((x**2).mean())
    return x if np.abs(x).max() < 0.8 else 0.8 * np.tanh(x / 0.8)


def shot(x):
    return norm(fade(hp(shelve(x), 28), 0.001, 0.08), 0.84)


def main():
    for s, f, mod, name in [
        (102, cracks, ADDON, "ambient/cracks"),
        (104, living, ADDON, "ambient/living"),
        (109, drifting, ADDON, "ambient/drifting"),
    ]:
        seed(s)
        write(loop(f()), mod, name)
    for s, f, mod, name in [
        (118, trap, "thaumcraft", "eldritch_trap"),
        (121, encounter, ADDON, "encounter"),
        (123, victory, ADDON, "victory"),
        (115, fall, ADDON, "fall"),
        (115, fall_return, ADDON, "fall_return"),
    ]:
        seed(s)
        write(shot(f()), mod, name)
    block("flesh", 302, flesh_break, flesh_step, True)
    block("bone", 308, bone_break, bone_step, False)
    block("nodule", 311, nodule, nodule_step, True)
    seed(111)  # the lock's parts keep the balance they have when heard together
    parts = {
        "grind": lock_grind(),
        "ring1": lock_ring(),
        "ring2": lock_ring(),
        "open": lock_open(),
        **{f"cube{i}": lock_cube() for i in range(1, 5)},
    }
    parts = {k: fade(hp(v, 28), 0.001, 0.08) for k, v in parts.items()}
    parts = {k: v * 1.7 if k.startswith("cube") else v for k, v in parts.items()}  # enough to come through the grinding
    g = 0.84 / np.abs(parts["open"]).max()
    for k, v in parts.items():
        write(v * g, "thaumcraft", f"eldritch_lock_{k}")


if __name__ == "__main__":
    main()
