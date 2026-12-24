#!/usr/bin/env python3
"""Membuat suara latar "Waktu tenang" (.ogg) untuk My Little Progress.

Semua suara disintesis dari derau dan gelombang sederhana, jadi bebas hak cipta.
Tiap suara berdurasi 90 detik dan dibuat mulus untuk diputar berulang.
Hasilnya ditulis ke app/src/main/res/raw/amb_<id>.ogg.
Butuh: python3, numpy, ffmpeg.
"""
import os
import subprocess
import tempfile
import wave

import numpy as np

SR = 44100
LOOP = 90.0      # detik
XFADE = 3.0      # detik, untuk menyambung ujung ke awal
HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.normpath(os.path.join(HERE, "..", "app", "src", "main", "res", "raw"))


# ---------------------------------------------------------------- alat bantu
def white(rng, n):
    return rng.standard_normal(n)


def filt(x, lo=None, hi=None, order=2):
    """Saring di domain frekuensi: lo = buang di bawahnya, hi = buang di atasnya."""
    n = len(x)
    f = np.fft.rfftfreq(n, 1.0 / SR)
    gain = np.ones_like(f)
    if hi:
        gain *= 1.0 / np.sqrt(1.0 + (f / hi) ** (2 * order))
    if lo:
        gain *= 1.0 / np.sqrt(1.0 + (lo / np.maximum(f, 1.0)) ** (2 * order))
    gain[0] = 0.0
    y = np.fft.irfft(np.fft.rfft(x) * gain, n)
    return y / (np.std(y) + 1e-9)


def conv(a, b):
    size = 1 << int(np.ceil(np.log2(len(a) + len(b))))
    return np.fft.irfft(np.fft.rfft(a, size) * np.fft.rfft(b, size), size)[: len(a)]


def impulses(rng, n, rate, heavy=1.0):
    """Deretan ketukan acak dengan kekuatan tak seragam."""
    hit = rng.random(n) < rate / SR
    return np.where(hit, rng.exponential(1.0, n) ** heavy, 0.0)


def place(buf_l, buf_r, sig, start, pan):
    j = min(start + len(sig), len(buf_l))
    if j <= start:
        return
    ang = (pan + 1) * np.pi / 4
    buf_l[start:j] += sig[: j - start] * np.cos(ang)
    buf_r[start:j] += sig[: j - start] * np.sin(ang)


# --------------------------------------------------------------------- suara
def rain(rng, n):
    t = np.arange(int(SR * 0.03)) / SR
    drop_kernel = np.exp(-t / 0.004) * np.sin(2 * np.pi * 3500 * t)
    out = []
    for _ in range(2):
        base = filt(white(rng, n), lo=500, hi=5500) * 0.55
        drops = conv(impulses(rng, n, 75, 1.0), drop_kernel)
        drops = filt(drops, hi=7000) * 0.6
        rumble = filt(white(rng, n), hi=250) * 0.12
        out.append(base + drops + rumble)
    return np.stack(out, axis=1)


def waves(rng, n):
    t = np.arange(n) / SR
    # Periode dipilih sebagai pembagi LOOP supaya swell-nya tetap mulus saat diulang.
    e1 = 0.5 + 0.5 * np.sin(2 * np.pi * 9 * t / LOOP + 0.7)
    e2 = 0.5 + 0.5 * np.sin(2 * np.pi * 11 * t / LOOP + 2.1)
    swell = (0.6 * e1 + 0.4 * e2) ** 2
    out = []
    for _ in range(2):
        low = filt(white(rng, n), hi=900) * (0.08 + 0.92 * swell)
        foam = filt(white(rng, n), lo=2000, hi=7000) * (swell ** 3) * 0.4
        out.append(low + foam)
    return np.stack(out, axis=1)


def forest(rng, n):
    t = np.arange(n) / SR
    gust = 0.45 + 0.35 * np.sin(2 * np.pi * 5 * t / LOOP + 1.3) + 0.2 * np.sin(2 * np.pi * 13 * t / LOOP)
    gust = np.clip(gust, 0.05, 1.0)
    L = np.zeros(n)
    R = np.zeros(n)
    for buf in (L, R):
        wind = filt(white(rng, n), lo=100, hi=700) * (0.25 + 0.75 * gust)
        leaves = filt(white(rng, n), lo=3000, hi=8000) * 0.06 * gust
        buf += wind + leaves
    # Kicau burung: beberapa nada menyapu naik atau turun, diulang 2 sampai 4 kali.
    for _ in range(int(LOOP / 2.2)):
        start = int(rng.uniform(0, LOOP) * SR)
        f0 = rng.uniform(2200, 4800)
        sweep = rng.uniform(-1500, 2500)
        pan = rng.uniform(-0.8, 0.8)
        amp = rng.uniform(0.08, 0.28)
        gap = rng.uniform(0.12, 0.2)
        dur = rng.uniform(0.07, 0.22)
        for k in range(int(rng.integers(2, 5))):
            tt = np.arange(int(SR * dur)) / SR
            phase = 2 * np.pi * (f0 * tt + 0.5 * sweep / dur * tt ** 2)
            chirp = np.sin(phase) * np.hanning(len(tt)) * amp
            place(L, R, chirp, start + int(k * (dur + gap) * SR), pan)
    return np.stack([L, R], axis=1)


def fire(rng, n):
    t = np.arange(n) / SR
    tick_t = np.arange(int(SR * 0.02)) / SR
    tick = np.exp(-tick_t / 0.002) * rng.standard_normal(len(tick_t))
    pop = np.exp(-tick_t / 0.008) * np.sin(2 * np.pi * 1200 * tick_t)
    out = []
    for _ in range(2):
        slow = filt(white(rng, n), hi=3)
        slow = 0.6 + 0.4 * np.tanh(slow)
        rumble = filt(white(rng, n), hi=400) * 0.5 * slow
        hiss = filt(white(rng, n), lo=1200, hi=4500) * 0.05
        ticks = conv(impulses(rng, n, 28, 2.0), tick)
        pops = conv(impulses(rng, n, 1.3, 1.0), pop)
        ticks = filt(ticks, hi=6000) * 0.45
        pops = filt(pops, hi=3000) * 0.25
        out.append(rumble + hiss + ticks + pops)
    return np.stack(out, axis=1)


def night(rng, n):
    t = np.arange(n) / SR
    L = np.zeros(n)
    R = np.zeros(n)
    for buf in (L, R):
        slow = 0.5 + 0.5 * np.sin(2 * np.pi * 7 * t / LOOP + rng.uniform(0, 6))
        buf += filt(white(rng, n), hi=400) * 0.06 * slow
    smooth = np.hanning(int(SR * 0.004))
    smooth /= smooth.sum()
    for fc in (4300, 4800, 5300, 3900):
        rate = rng.uniform(26, 34)
        group = rng.uniform(0.8, 1.5)
        gate = ((t % group) < group * rng.uniform(0.35, 0.55)) & (np.sin(2 * np.pi * rate * t) > 0.1)
        env = np.convolve(gate.astype(float), smooth, mode="same")
        cricket = np.sin(2 * np.pi * fc * t) * env * rng.uniform(0.05, 0.09)
        pan = rng.uniform(-0.8, 0.8)
        ang = (pan + 1) * np.pi / 4
        L += cricket * np.cos(ang)
        R += cricket * np.sin(ang)
    return np.stack([L, R], axis=1)


SOUNDS = [
    ("hujan", rain, 101),
    ("ombak", waves, 102),
    ("hutan", forest, 103),
    ("api", fire, 104),
    ("malam", night, 105),
]


# -------------------------------------------------------------------- proses
def make_loop(fn, seed):
    rng = np.random.default_rng(seed)
    total = int(SR * (LOOP + XFADE))
    x = fn(rng, total)
    n = int(SR * LOOP)
    cf = int(SR * XFADE)
    ramp = np.linspace(0, np.pi / 2, cf)[:, None]
    y = x[:n].copy()
    y[:cf] = x[:cf] * np.sin(ramp) + x[n:n + cf] * np.cos(ramp)   # sambung ujung ke awal

    # Tekan puncak yang menonjol (letupan api, tetes keras) dengan lembut,
    # lalu seragamkan kenyaringan.
    sd = np.std(y)
    y = np.tanh(y / (2.5 * sd)) * 2.5 * sd
    y *= 0.11 / np.sqrt(np.mean(y ** 2))
    a = np.abs(y)
    y = np.where(a > 0.6, np.sign(y) * (0.6 + 0.3 * np.tanh((a - 0.6) / 0.3)), y)
    return (y * 32767).astype("<i2")


def encode(pcm, path):
    with tempfile.TemporaryDirectory() as tmp:
        wav = os.path.join(tmp, "x.wav")
        with wave.open(wav, "wb") as w:
            w.setnchannels(2)
            w.setsampwidth(2)
            w.setframerate(SR)
            w.writeframes(pcm.tobytes())
        subprocess.run(
            ["ffmpeg", "-y", "-loglevel", "error", "-i", wav,
             "-c:a", "libvorbis", "-b:a", "128k", path],
            check=True)


def main():
    os.makedirs(OUT, exist_ok=True)
    total = 0
    for sid, fn, seed in SOUNDS:
        path = os.path.join(OUT, "amb_%s.ogg" % sid)
        encode(make_loop(fn, seed), path)
        size = os.path.getsize(path)
        total += size
        print("%-18s %6.2f MB" % (os.path.basename(path), size / 1e6))
    print("TOTAL %.2f MB" % (total / 1e6))


if __name__ == "__main__":
    main()
