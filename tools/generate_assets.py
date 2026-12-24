#!/usr/bin/env python3
"""Membuat nada alarm (.ogg) untuk My Little Progress.

Semua suara disintesis dari nol di sini, jadi bebas hak cipta.
Hasilnya ditulis ke app/src/main/res/raw/tone_<id>.ogg.
Butuh: python3, numpy, ffmpeg.
"""
import os
import subprocess
import tempfile
import wave

import numpy as np

SR = 44100
DUR = 30.0
HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.normpath(os.path.join(HERE, "..", "app", "src", "main", "res", "raw"))

SCALES = {
    "maj": [0, 2, 4, 7, 9],
    "min": [0, 3, 5, 7, 10],
    "lyd": [0, 2, 4, 6, 7, 9, 11],
}


def hz(midi):
    return 440.0 * 2 ** ((midi - 69) / 12.0)


# ----------------------------------------------------------------- instrumen
def partials(f, parts, length):
    n = int(SR * length)
    t = np.arange(n) / SR
    y = np.zeros(n)
    for ratio, amp, decay in parts:
        y += amp * np.sin(2 * np.pi * f * ratio * t) * np.exp(-t / decay)
    return y * np.minimum(1.0, t / 0.004)


def bell(f, length=2.6):
    return partials(f, [(1, 1.0, 1.7), (2.0, 0.45, 1.1), (2.76, 0.35, 0.9),
                        (5.4, 0.18, 0.5), (8.93, 0.08, 0.3)], length)


def musicbox(f, length=1.7):
    return partials(f, [(1, 1.0, 0.9), (2.99, 0.5, 0.45), (5.02, 0.28, 0.28),
                        (7.1, 0.12, 0.18)], length)


def marimba(f, length=1.0):
    return partials(f, [(1, 1.0, 0.5), (4.0, 0.45, 0.12), (9.9, 0.15, 0.05)], length)


def kalimba(f, length=1.9):
    return partials(f, [(1, 1.0, 1.0), (2.8, 0.25, 0.3), (5.7, 0.1, 0.12)], length)


def pluck(f, length=1.3):
    return partials(f, [(k, 1.0 / k, 0.7 / k ** 0.7) for k in range(1, 9)], length)


def pad(f, length=4.0):
    n = int(SR * length)
    t = np.arange(n) / SR
    y = np.zeros(n)
    for detune, amp in [(0.997, 0.6), (1.0, 1.0), (1.003, 0.6)]:
        y += amp * np.sin(2 * np.pi * f * detune * t)
    y += 0.25 * np.sin(2 * np.pi * f * 2 * t)
    attack = min(0.7, length / 3)
    env = np.minimum(1.0, t / attack) * np.minimum(1.0, (length - t) / (length * 0.45))
    return y * np.clip(env, 0, 1) ** 2


INSTR = {"bell": bell, "musicbox": musicbox, "marimba": marimba,
         "kalimba": kalimba, "pluck": pluck, "pad": pad}


# ------------------------------------------------------------------- nada
TONES = [
    # id, instrumen, nada dasar (MIDI), tangga nada, bpm, peluang nada, iringan, gema (detik), seed
    dict(id="embun",       inst="bell",     root=72, scale="maj", bpm=72,  p=0.55, bass=True,  pad=False, rt=2.2, seed=11),
    dict(id="kotak_musik", inst="musicbox", root=76, scale="maj", bpm=88,  p=0.60, bass=False, pad=False, rt=1.6, seed=12),
    dict(id="fajar",       inst="bell",     root=67, scale="lyd", bpm=64,  p=0.45, bass=False, pad=True,  rt=2.8, seed=13),
    dict(id="kabut",       inst="kalimba",  root=69, scale="maj", bpm=60,  p=0.50, bass=True,  pad=True,  rt=2.4, seed=14),
    dict(id="senandung",   inst="musicbox", root=72, scale="lyd", bpm=76,  p=0.55, bass=True,  pad=False, rt=1.8, seed=15),
    dict(id="langkah",     inst="marimba",  root=60, scale="maj", bpm=128, p=0.70, bass=True,  pad=False, rt=1.0, seed=21),
    dict(id="mentari",     inst="bell",     root=74, scale="maj", bpm=120, p=0.65, bass=True,  pad=False, rt=1.6, seed=22),
    dict(id="lonjakan",    inst="pluck",    root=64, scale="min", bpm=140, p=0.70, bass=True,  pad=False, rt=1.1, seed=23),
    dict(id="pasar",       inst="kalimba",  root=67, scale="maj", bpm=132, p=0.65, bass=True,  pad=False, rt=1.2, seed=24),
    dict(id="terbang",     inst="pluck",    root=72, scale="lyd", bpm=150, p=0.75, bass=False, pad=True,  rt=1.4, seed=25),
    dict(id="danau",       inst="pad",      root=60, scale="maj", bpm=56,  p=0.30, bass=False, pad=True,  rt=3.2, seed=31),
    dict(id="malam",       inst="bell",     root=65, scale="min", bpm=60,  p=0.35, bass=True,  pad=True,  rt=3.0, seed=32),
    dict(id="hujan",       inst="kalimba",  root=62, scale="min", bpm=64,  p=0.55, bass=False, pad=True,  rt=2.6, seed=33),
    dict(id="bintang",     inst="bell",     root=79, scale="maj", bpm=66,  p=0.35, bass=False, pad=True,  rt=3.4, seed=34),
    dict(id="napas",       inst="pad",      root=55, scale="lyd", bpm=48,  p=0.25, bass=False, pad=True,  rt=3.6, seed=35),
]


def degree_to_midi(root, scale, degree):
    notes = SCALES[scale]
    octave, idx = divmod(degree, len(notes))
    return root + 12 * octave + notes[idx]


def compose(spec, rng):
    """Daftar (waktu, midi, instrumen, kekuatan, pan, panjang)."""
    step = 60.0 / spec["bpm"] / 2          # satu langkah = not seperdelapan
    steps_per_motif = 16                   # 2 birama
    # Motif: jalan acak pada tangga nada.
    motif, deg = [], 3
    for s in range(steps_per_motif):
        if s % 8 == 0 or rng.random() < spec["p"]:
            deg = int(np.clip(deg + rng.choice([-2, -1, -1, 0, 1, 1, 2, 3]), 0, 9))
            motif.append((s, deg, 0.55 + 0.45 * rng.random()))
    events = []
    total_steps = int(DUR / step)
    rep = 0
    s0 = 0
    while s0 < total_steps:
        shift = [0, 0, 2, 0, -1, 0, 1, 0][rep % 8]     # variasi tiap pengulangan
        for s, d, v in motif:
            if rep % 4 == 3 and rng.random() < 0.25:    # sesekali dilewati
                continue
            t = (s0 + s) * step
            if t < DUR:
                events.append((t, degree_to_midi(spec["root"], spec["scale"], d + shift),
                               spec["inst"], v * 0.8, rng.uniform(-0.45, 0.45), 2.6))
        if spec["bass"]:
            for bar in range(2):
                t = (s0 + bar * 8) * step
                if t < DUR:
                    events.append((t, degree_to_midi(spec["root"] - 24, spec["scale"], shift),
                                   "pluck" if spec["inst"] != "pluck" else "marimba",
                                   0.55, 0.0, 1.4))
        if spec["pad"]:
            t = s0 * step
            if t < DUR:
                length = min(steps_per_motif * step + 1.0, 8.0)
                for k in (0, 2, 4):
                    events.append((t, degree_to_midi(spec["root"] - 12, spec["scale"], k + shift),
                                   "pad", 0.22, rng.uniform(-0.3, 0.3), length))
        s0 += steps_per_motif
        rep += 1
    return events


def render(spec):
    rng = np.random.default_rng(spec["seed"])
    n = int(SR * DUR)
    tail = int(SR * 4)
    L = np.zeros(n + tail)
    R = np.zeros(n + tail)
    for t, midi, inst, vel, pan, length in compose(spec, rng):
        fn = INSTR[inst]
        y = fn(hz(midi), length) * vel if inst == "pad" else fn(hz(midi)) * vel
        i = int(t * SR)
        j = min(i + len(y), len(L))
        ang = (pan + 1) * np.pi / 4
        L[i:j] += y[: j - i] * np.cos(ang)
        R[i:j] += y[: j - i] * np.sin(ang)

    # Gema: konvolusi dengan derau yang meluruh, tiap kanal berbeda.
    ir_len = int(SR * spec["rt"])
    tt = np.arange(ir_len) / SR
    size = 1 << int(np.ceil(np.log2(len(L) + ir_len)))
    out = []
    for ch in (L, R):
        ir = rng.standard_normal(ir_len) * np.exp(-6.9 * tt / spec["rt"])
        ir /= np.sqrt(np.sum(ir ** 2))
        wet = np.fft.irfft(np.fft.rfft(ch, size) * np.fft.rfft(ir, size), size)[: len(ch)]
        out.append(ch + 0.55 * wet)
    y = np.stack(out, axis=1)[:n]

    # Volume naik pelan di 6 detik pertama, seperti alarm yang membangunkan lembut.
    t = np.arange(n) / SR
    y *= (0.45 + 0.55 * np.clip(t / 6.0, 0, 1))[:, None]
    y = np.tanh(1.4 * y)
    # Samakan kenyaringan antar-nada, lalu batasi puncaknya dengan lembut
    # supaya tidak pecah setelah dikompres.
    rms = np.sqrt(np.mean(y[int(SR * 10):] ** 2))
    y *= 0.26 / rms
    a = np.abs(y)
    y = np.where(a > 0.7, np.sign(y) * (0.7 + 0.2 * np.tanh((a - 0.7) / 0.2)), y)
    fade = int(SR * 0.08)
    y[-fade:] *= np.linspace(1, 0, fade)[:, None]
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
    for spec in TONES:
        path = os.path.join(OUT, "tone_%s.ogg" % spec["id"])
        encode(render(spec), path)
        size = os.path.getsize(path)
        total += size
        print("%-18s %6.2f MB" % (os.path.basename(path), size / 1e6))
    print("TOTAL %.2f MB" % (total / 1e6))


if __name__ == "__main__":
    main()
