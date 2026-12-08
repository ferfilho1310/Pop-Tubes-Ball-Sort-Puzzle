"""
Gera a música ambiente do Pop Tubes (app/src/main/res/raw/ambient_loop.ogg).

Composição original, 100% sintetizada aqui, sem amostras de terceiros:
pad suave em Ré maior (Dmaj7 - Bm7 - Gmaj7 - Asus2), baixo leve e sininhos
em escala pentatônica, com reverb. O loop é contínuo: o fim emenda no começo
sem clique, e o reverb também dá a volta.

Uso:  python3 tools/music/compose_ambient.py  (precisa de numpy e ffmpeg)
"""
import subprocess
import sys
from pathlib import Path

import numpy as np

SR = 44100
CHORD_SECONDS = 8.0
CHORDS = [  # notas MIDI de cada acorde (voicing médio)
    [50, 57, 61, 64, 66],   # Dmaj7(9): D A C# E F#
    [47, 54, 57, 62, 66],   # Bm7: B F# A D F#
    [43, 55, 59, 62, 66],   # Gmaj7: G G B D F#
    [45, 52, 57, 59, 64],   # Asus2: A E A B E
]
BASS = [38, 35, 31, 33]  # D B G A
PENTA = [62, 64, 66, 69, 71, 74, 76, 78]  # Ré pentatônica maior (D E F# A B D E F#)
REPEATS = 2  # 4 acordes x 2 = 64 s
SEED = 2026

rng = np.random.default_rng(SEED)
total_chords = len(CHORDS) * REPEATS
N = int(SR * CHORD_SECONDS * total_chords)
t = np.arange(N) / SR


def hz(midi):
    return 440.0 * 2 ** ((midi - 69) / 12)


def _unused_cyclic_window(center, width):
    """Janela cosseno elevada centrada em `center` (s), largura total `width` (s), dando a volta no loop."""
    length = N / SR
    d = (t - center + length / 2) % length - length / 2
    w = np.zeros(N)
    inside = np.abs(d) < width / 2
    w[inside] = 0.5 * (1 + np.cos(2 * np.pi * d[inside] / width))
    return w


def chord_envelope(i):
    """Cada acorde soa 8 s e cruza 3 s com o vizinho, de forma cíclica (sem degraus)."""
    start = i * CHORD_SECONDS
    length = N / SR
    fade = 3.0
    d = (t - start + length / 2) % length - length / 2  # distância com sinal até o início do acorde
    env = np.zeros(N)
    body = (d >= fade / 2) & (d <= CHORD_SECONDS - fade / 2)
    env[body] = 1.0
    rise = (d > -fade / 2) & (d < fade / 2)
    env[rise] = 0.5 * (1 - np.cos(np.pi * (d[rise] + fade / 2) / fade))
    fall = (d > CHORD_SECONDS - fade / 2) & (d < CHORD_SECONDS + fade / 2)
    env[fall] = 0.5 * (1 + np.cos(np.pi * (d[fall] - (CHORD_SECONDS - fade / 2)) / fade))
    return env


left = np.zeros(N)
right = np.zeros(N)

# Pad: três senoides levemente desafinadas por nota, com tremolo lento e abertura estéreo.
for i in range(total_chords):
    notes = CHORDS[i % len(CHORDS)]
    env = chord_envelope(i)
    for k, note in enumerate(notes):
        f = hz(note)
        voice = np.zeros(N)
        for detune in (-0.12, 0.0, 0.12):
            ff = f * 2 ** (detune / 12)
            phase = rng.uniform(0, 2 * np.pi)
            voice += np.sin(2 * np.pi * ff * t + phase) + 0.18 * np.sin(4 * np.pi * ff * t + phase)
        trem = 0.85 + 0.15 * np.sin(2 * np.pi * (0.07 + 0.01 * k) * t + k)
        voice *= env * trem * 0.045
        pan = 0.5 + 0.35 * ((k % 2) * 2 - 1) * (0.5 + 0.5 * k / len(notes))
        left += voice * np.sqrt(1 - pan)
        right += voice * np.sqrt(pan)

# Baixo: senoide grave que acompanha o acorde.
for i in range(total_chords):
    env = chord_envelope(i)
    f = hz(BASS[i % len(BASS)])
    b = (np.sin(2 * np.pi * f * t) + 0.25 * np.sin(4 * np.pi * f * t)) * env * 0.09
    left += b
    right += b

# Sininhos: notas esparsas da pentatônica, com ataque suave e decaimento longo.
beat = 1.0  # um tempo por segundo (60 BPM)
for step in range(int(N / SR / beat)):
    if rng.random() < 0.45:
        continue  # pausa: a música respira
    start = step * beat + rng.uniform(-0.04, 0.04)
    chord = CHORDS[int(start // CHORD_SECONDS) % len(CHORDS)]
    candidates = [n for n in PENTA if (n % 12) in {c % 12 for c in chord}] or PENTA
    note = int(rng.choice(candidates))
    f = hz(note)
    dur = 3.5
    s0 = int(start * SR) % N
    idx = (np.arange(int(dur * SR)) + s0) % N
    tt = np.arange(len(idx)) / SR
    env = (1 - np.exp(-tt / 0.012)) * np.exp(-tt / 0.9)
    tone = np.sin(2 * np.pi * f * tt) + 0.22 * np.sin(2 * np.pi * 2 * f * tt) * np.exp(-tt / 0.3)
    amp = 0.05 * rng.uniform(0.6, 1.0)
    pan = rng.uniform(0.25, 0.75)
    np.add.at(left, idx, tone * env * amp * np.sqrt(1 - pan))
    np.add.at(right, idx, tone * env * amp * np.sqrt(pan))


def lowpass(x, cutoff):
    """Passa-baixa suave no domínio da frequência (circular, então o loop continua contínuo)."""
    spectrum = np.fft.rfft(x)
    freqs = np.fft.rfftfreq(len(x), 1 / SR)
    spectrum *= 1 / np.sqrt(1 + (freqs / cutoff) ** 4)
    return np.fft.irfft(spectrum, len(x))


def reverb(x, seconds=3.2, mix=0.35, seed=0):
    """Reverb por convolução circular com uma resposta de ruído que decai: a cauda dá a volta no loop."""
    r = np.random.default_rng(seed)
    n = int(seconds * SR)
    ir = r.standard_normal(n) * np.exp(-np.arange(n) / (SR * seconds / 6.9))
    ir = lowpass(np.pad(ir, (0, max(0, N - n)))[:N], 5000)
    ir /= np.sqrt(np.sum(ir ** 2))
    wet = np.fft.irfft(np.fft.rfft(x) * np.fft.rfft(ir), N)
    return (1 - mix) * x + mix * wet


left = reverb(lowpass(left, 6000), seed=1)
right = reverb(lowpass(right, 6000), seed=2)

stereo = np.stack([left, right], axis=1)
stereo /= np.max(np.abs(stereo)) / 0.7  # pico em -3 dB: o app ainda baixa o volume
pcm = (stereo * 32767).astype(np.int16)

out = Path(sys.argv[1] if len(sys.argv) > 1 else "app/src/main/res/raw/ambient_loop.ogg")
out.parent.mkdir(parents=True, exist_ok=True)
wav = out.with_suffix(".wav")
import wave

with wave.open(str(wav), "wb") as w:
    w.setnchannels(2)
    w.setsampwidth(2)
    w.setframerate(SR)
    w.writeframes(pcm.tobytes())

subprocess.run(
    ["ffmpeg", "-y", "-loglevel", "error", "-i", str(wav), "-c:a", "libvorbis", "-q:a", "2",
     "-metadata", "ANDROID_LOOP=true", "-metadata", "title=Pop Tubes ambient", str(out)],
    check=True,
)
wav.unlink()
print(f"{out} ({out.stat().st_size // 1024} KB, {N / SR:.0f} s)")
