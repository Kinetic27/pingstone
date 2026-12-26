"""Synthesize Pingstone effects into an empty sounds directory."""

from math import cos, exp, sin, sqrt, tau
from pathlib import Path
from random import Random
import struct
import subprocess


OUTPUT = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/mcping/sounds'
RATE = 48000
FRAMES = round(0.9 * RATE)


def pulse(start_hz, end_hz, level=1.0, *, delay=0, rise=5, decay=135, glide=55,
          flutter=0, grit=0):
    """Return a damped resonator with an exponential sweep. Times are milliseconds."""
    samples = [0.0] * FRAMES
    offset = round(delay * RATE / 1000)
    rng = Random(start_hz + offset)
    noise = 0.0
    for i in range(offset, FRAMES):
        t = (i - offset) * 1000 / RATE
        # Integrate the changing frequency to keep the phase continuous.
        cycles = end_hz * t + (start_hz - end_hz) * glide * (1 - exp(-t / glide))
        tone = sin(tau * cycles / 1000)
        if flutter:
            tone *= 0.65 + 0.35 * cos(tau * flutter * t / 1000)
        if grit:
            noise += 0.23 * (rng.uniform(-1, 1) - noise)
            tone += grit * noise * exp(-t / 75)
        attack = 0.5 - 0.5 * cos(tau * 0.5 * min(1, t / rise))
        samples[i] = level * attack * exp(-t / decay) * tone
    return samples


def encode(name, *layers):
    mix = [sum(frame) for frame in zip(*layers)]
    # Fade the last 40 ms, then match RMS while reserving headroom for Vorbis.
    fade = RATE // 25
    for i in range(fade):
        mix[-1 - i] *= 0.5 - 0.5 * cos(tau * 0.5 * i / fade)
    rms = sqrt(sum(x * x for x in mix) / FRAMES)
    gain = min(0.105 / rms, 0.79 / max(map(abs, mix)))
    pcm = struct.pack(f'<{FRAMES}f', *(gain * x for x in mix))
    subprocess.run([
        'ffmpeg', '-v', 'error', '-n', '-f', 'f32le', '-ar', str(RATE), '-ac', '1',
        '-i', 'pipe:0', '-fflags', '+bitexact', '-flags:a', '+bitexact',
        '-c:a', 'libvorbis', '-q:a', '6', str(OUTPUT / f'{name}.ogg'),
    ], input=pcm, check=True)


def main():
    OUTPUT.mkdir(parents=True, exist_ok=True)
    encode('danger', pulse(1060, 670, decay=85),
           pulse(1060, 670, delay=150, flutter=21))
    encode('resource', pulse(946, 922, decay=180),
           pulse(2150, 2136, 0.38, decay=105), pulse(2870, 2830, 0.15, decay=60))
    encode('on_my_way', pulse(380, 940, rise=42, glide=170, decay=160, grit=1.5))
    encode('attack', pulse(1450, 260, glide=18, decay=90, grit=1.8),
           pulse(850, 795, 0.5, delay=32))
    encode('help', pulse(565, 740, rise=17, decay=95),
           pulse(565, 740, rise=17, delay=212))
    encode('gather', pulse(320, 610, rise=32, glide=70, decay=185),
           pulse(960, 610, rise=32, glide=70, decay=185))
    encode('question', pulse(650, 470, decay=70),
           pulse(470, 1150, delay=95, rise=42, glide=145, decay=150))
    encode('monster', pulse(335, 158, glide=120, flutter=32, grit=1.3, decay=180),
           pulse(690, 340, 0.6, glide=92, flutter=37))
    encode('retreat', pulse(1240, 290, rise=15, glide=150, decay=185, flutter=8))
    encode('push', pulse(180, 560, rise=12, glide=80, grit=0.9),
           pulse(960, 270, delay=145, glide=16, grit=0.75))
    encode('defend', pulse(490, 315, glide=12, grit=1.2, decay=175),
           pulse(734, 720, 0.6, decay=155), pulse(1360, 1345, 0.3, decay=80))
    encode('bait', pulse(1370, 620, glide=38, flutter=16, decay=100),
           pulse(1370, 620, 0.45, delay=175, glide=38, flutter=16))
    encode('generic', pulse(830, 710, glide=21), pulse(1590, 1535, 0.18, decay=75))


if __name__ == '__main__':
    main()
