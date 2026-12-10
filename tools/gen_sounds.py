"""Synthesizes the mod's cartoon sound effects. Needs numpy and ffmpeg (with libvorbis).

    python3 tools/gen_sounds.py
"""
import os
import subprocess
import tempfile
import wave

import numpy as np

SR = 44100
OUT = os.path.join(os.path.dirname(__file__), "..", "src", "shared", "resources", "assets", "goofypogo", "sounds")
rng = np.random.default_rng(1234)


def t_axis(seconds):
    return np.arange(int(SR * seconds)) / SR


def osc(freq, harmonics=(1.0,)):
    """Oscillator with a time-varying frequency array; harmonics are amplitudes of 1x, 2x, 3x..."""
    phase = 2 * np.pi * np.cumsum(freq) / SR
    return sum(a * np.sin(phase * (i + 1)) for i, a in enumerate(harmonics))


def env(t, attack=0.005, decay=4.0):
    return np.minimum(1, t / attack) * np.exp(-t * decay)


def boing(f0=230, dur=0.7, wobble=0.45, rate=13, decay=4.2, rise=1.25):
    t = t_axis(dur)
    sweep = f0 * (1 + (rise - 1) * (1 - np.exp(-t * 3)))
    freq = sweep * (1 + wobble * np.exp(-t * 5) * np.sin(2 * np.pi * rate * t))
    s = osc(freq, (1.0, 0.45, 0.25, 0.12)) * env(t, decay=decay)
    thunk = osc(90 * np.exp(-t * 20) + 50, (1.0,)) * np.exp(-t * 40) * 0.8
    return s + thunk


def bonk(variant):
    t = t_axis(0.18)
    hit = osc(700 * np.exp(-t * 25) + 140, (1.0, 0.3)) * np.exp(-t * 22)
    hit += rng.normal(0, 1, len(t)) * np.exp(-t * 90) * 0.5
    parts = [hit]
    # cartoon birdies circling your head
    for i in range(3 if variant == 1 else 4):
        tb = t_axis(0.11)
        f = (2600 + 500 * i * (1 if variant == 1 else -0.5)) * (1 + 0.25 * np.sin(2 * np.pi * 30 * tb))
        parts.append(np.zeros(int(SR * 0.03)))
        parts.append(osc(f) * env(tb, 0.004, 20) * 0.35)
    return np.concatenate(parts)


def perfect():
    notes = [523.25, 659.25, 783.99, 1046.5, 1318.5]
    out = np.zeros(int(SR * 0.75))
    for i, f in enumerate(notes):
        t = t_axis(0.45)
        tone = osc(np.full(len(t), f), (1.0, 0.0, 0.3)) * env(t, 0.003, 7) * 0.5
        start = int(i * 0.065 * SR)
        out[start:start + len(t)] += tone[: len(out) - start]
    return out


def ricochet():
    t = t_axis(0.42)
    freq = 2400 * np.exp(-t * 4.5) + 500
    freq *= 1 + 0.08 * np.sin(2 * np.pi * 45 * t)
    return osc(freq, (1.0, 0.2)) * env(t, 0.002, 5) * 0.8


def squeak(variant):
    t = t_axis(0.22 if variant == 1 else 0.3)
    base = 1300 if variant == 1 else 1000
    freq = base + 600 * np.sin(np.pi * t / t[-1]) + 80 * np.sin(2 * np.pi * 60 * t)
    am = 0.6 + 0.4 * np.sin(2 * np.pi * 55 * t)
    return osc(freq, (1.0, 0.5, 0.2)) * am * np.sin(np.pi * t / t[-1]) * 0.7


def honk():
    out = []
    for f, d in ((349, 0.22), (277, 0.32)):
        t = t_axis(d)
        freq = f * (1 + 0.03 * np.sin(2 * np.pi * 7 * t)) * (1 - 0.04 * t / d)
        # nasal: lots of odd harmonics, slightly clipped
        tone = osc(freq, (1.0, 0.6, 0.8, 0.4, 0.5, 0.2, 0.25))
        tone = np.tanh(tone * 1.5)
        shape = np.minimum(1, t / 0.01) * np.minimum(1, (d - t) / 0.03)
        out.append(tone * shape * 0.7)
        out.append(np.zeros(int(SR * 0.03)))
    return np.concatenate(out)


def wheee():
    t = t_axis(1.0)
    up = np.minimum(1, t / 0.45)
    down = np.clip((t - 0.55) / 0.45, 0, 1)
    freq = 550 + 1400 * up - 900 * down
    freq *= 1 + 0.02 * np.sin(2 * np.pi * 6 * t)
    breath = rng.normal(0, 1, len(t)) * 0.04
    shape = np.minimum(1, t / 0.05) * np.minimum(1, (1.0 - t) / 0.15)
    return (osc(freq, (1.0, 0.08)) + breath) * shape * 0.6


def creak():
    """A short squeaky-spring creak; the mod pitches it up as the charge builds."""
    t = t_axis(0.28)
    freq = 380 + 140 * t / t[-1] + 30 * np.sin(2 * np.pi * 23 * t)
    grain = 0.55 + 0.45 * np.sign(np.sin(2 * np.pi * 38 * t))
    tone = np.tanh(osc(freq, (1.0, 0.7, 0.5, 0.3, 0.2)) * 2.0)
    return tone * grain * np.sin(np.pi * t / t[-1]) ** 0.5 * 0.6


def write(name, data):
    data = data / max(1e-9, np.max(np.abs(data))) * 0.89
    pcm = (data * 32767).astype(np.int16)
    with tempfile.TemporaryDirectory() as tmp:
        wav_path = os.path.join(tmp, "s.wav")
        with wave.open(wav_path, "wb") as w:
            w.setnchannels(1)
            w.setsampwidth(2)
            w.setframerate(SR)
            w.writeframes(pcm.tobytes())
        subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", wav_path, "-c:a", "libvorbis", "-q:a", "4",
                        os.path.join(OUT, name + ".ogg")], check=True)


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    write("boing1", boing())
    write("boing2", boing(f0=260, wobble=0.5, rate=15))
    write("boing3", boing(f0=200, wobble=0.4, rate=11, rise=1.4))
    write("boing_big", boing(f0=130, dur=1.3, wobble=0.6, rate=9, decay=2.4, rise=1.6))
    write("bonk1", bonk(1))
    write("bonk2", bonk(2))
    write("perfect", perfect())
    write("ricochet", ricochet())
    write("squeak1", squeak(1))
    write("squeak2", squeak(2))
    write("honk", honk())
    write("wheee", wheee())
    write("creak", creak())
    print("sounds written to", os.path.abspath(OUT))
