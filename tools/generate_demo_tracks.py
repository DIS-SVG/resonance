#!/usr/bin/env python3
"""
Synthesizes three original, royalty-free stereo WAV demo tracks for Resonance.
Pure Python standard library (no external dependencies).

License: MIT OR Apache-2.0 OR GPL-3.0-only
"""

import math
import os
import random
import struct
import wave

SAMPLE_RATE = 44100
TWO_PI = 2.0 * math.pi


def note_freq(midi_note: float) -> float:
    return 440.0 * (2.0 ** ((midi_note - 69.0) / 12.0))


def clamp16(sample: float) -> int:
    s = max(-0.98, min(0.98, sample))
    return int(s * 32767.0)


def write_stereo_wav(path: str, left: list[float], right: list[float], sr: int = SAMPLE_RATE) -> None:
    os.makedirs(os.path.dirname(path), exist_ok=True)
    n = len(left)
    # Peak normalize to -1.5 dB for balanced playback
    peak = max(max(abs(x) for x in left), max(abs(x) for x in right), 1e-6)
    gain = 0.84 / peak
    # Smooth 0.4s fade-in and 0.9s fade-out
    fade_in = int(0.4 * sr)
    fade_out = int(0.9 * sr)
    frames = bytearray()
    for i in range(n):
        env = 1.0
        if i < fade_in:
            env = 0.5 * (1.0 - math.cos(math.pi * i / fade_in))
        elif i > n - fade_out:
            rem = max(0, n - 1 - i)
            env = 0.5 * (1.0 - math.cos(math.pi * rem / fade_out))
        l = clamp16(left[i] * gain * env)
        r = clamp16(right[i] * gain * env)
        frames += struct.pack("<hh", l, r)

    with wave.open(path, "wb") as wf:
        wf.setnchannels(2)
        wf.setsampwidth(2)
        wf.setframerate(sr)
        wf.writeframes(bytes(frames))


def add_stereo_delay(left: list[float], right: list[float], delay_sec: float, feedback: float, mix: float) -> None:
    d = int(delay_sec * SAMPLE_RATE)
    n = len(left)
    dl = [0.0] * n
    dr = [0.0] * n
    for i in range(n):
        src_l = left[i] + (dr[i - d] * feedback if i >= d else 0.0)
        src_r = right[i] + (dl[i - d] * feedback if i >= d else 0.0)
        dl[i] = src_l
        dr[i] = src_r
    for i in range(n):
        left[i] = left[i] * (1.0 - mix) + dl[i] * mix
        right[i] = right[i] * (1.0 - mix) + dr[i] * mix


def make_amber_drift(duration: float = 20.0) -> tuple[list[float], list[float]]:
    """Warm ambient Rhodes-style pad + gentle arpeggio in F major."""
    n = int(duration * SAMPLE_RATE)
    left = [0.0] * n
    right = [0.0] * n

    # 4 bars of 5.0 seconds each: Fmaj7 -> Em7 -> Dm9 -> Cmaj9
    chords = [
        (41, [53, 57, 60, 64, 67]),
        (40, [52, 55, 59, 62, 67]),
        (38, [50, 53, 57, 60, 64]),
        (36, [48, 52, 55, 59, 62]),
    ]
    chord_len = 5.0
    sr = SAMPLE_RATE

    for idx, (bass, voices) in enumerate(chords):
        start_i = int(idx * chord_len * sr)
        end_i = min(n, int((idx + 1) * chord_len * sr))
        b_freq = note_freq(bass)
        v_freqs = [note_freq(m) for m in voices]

        for i in range(start_i, end_i):
            t = (i - start_i) / sr
            rel = t / chord_len
            # Slow swell envelope
            env = math.sin(math.pi * min(1.0, rel)) ** 0.75
            trem_l = 0.85 + 0.15 * math.sin(TWO_PI * 0.28 * t)
            trem_r = 0.85 + 0.15 * math.sin(TWO_PI * 0.28 * t + 1.4)

            # Warm sub bass
            bass_sig = 0.28 * (math.sin(TWO_PI * b_freq * t) + 0.25 * math.sin(TWO_PI * 2 * b_freq * t))
            pad_l = bass_sig * env
            pad_r = bass_sig * env

            # Lush detuned chord tones panned across stereo field
            for k, f in enumerate(v_freqs):
                pan = (k / (len(v_freqs) - 1)) * 0.7 + 0.15
                detune = 1.0 + (k - 2) * 0.0018
                tone = (
                    0.55 * math.sin(TWO_PI * f * t)
                    + 0.22 * math.sin(TWO_PI * f * detune * t + 0.3)
                    + 0.08 * math.sin(TWO_PI * 2.0 * f * t) * math.exp(-t * 0.6)
                ) * (0.14 * env)
                pad_l += tone * math.cos(pan * math.pi * 0.5) * trem_l
                pad_r += tone * math.sin(pan * math.pi * 0.5) * trem_r

            left[i] += pad_l
            right[i] += pad_r

        # Delicate high bell arpeggio
        arp_notes = [voices[1] + 12, voices[2] + 12, voices[4] + 12, voices[3] + 12]
        for j, m in enumerate(arp_notes):
            note_t0 = idx * chord_len + 0.6 + j * 1.0
            ni0 = int(note_t0 * sr)
            ni1 = min(n, int((note_t0 + 2.4) * sr))
            f = note_freq(m)
            pan = 0.25 + 0.5 * ((j % 3) / 2.0)
            for i in range(ni0, ni1):
                t = (i - ni0) / sr
                env = min(1.0, t / 0.02) * math.exp(-t * 1.9)
                sig = 0.13 * env * (
                    math.sin(TWO_PI * f * t) + 0.22 * math.sin(TWO_PI * 3.0 * f * t) * math.exp(-t * 5.0)
                )
                left[i] += sig * (1.0 - pan)
                right[i] += sig * pan

    add_stereo_delay(left, right, delay_sec=0.375, feedback=0.42, mix=0.28)
    return left, right


def make_midnight_cassette(duration: float = 19.0) -> tuple[list[float], list[float]]:
    """Calm lo-fi night groove at 82 BPM with warm EP chords, bass, soft beat, and gentle vinyl hiss."""
    rng = random.Random(42)
    n = int(duration * SAMPLE_RATE)
    left = [0.0] * n
    right = [0.0] * n
    sr = SAMPLE_RATE

    beat = 60.0 / 82.0
    bar = beat * 4.0

    # Minor 7th / major 7th lo-fi progression: Am7 -> Fmaj7 -> Dm7 -> E7sus4
    chords = [
        (45, [57, 60, 64, 67]),
        (41, [53, 57, 60, 64]),
        (38, [50, 53, 57, 60]),
        (40, [52, 57, 59, 62]),
    ]

    total_beats = int(duration / beat) + 1
    for b in range(total_beats):
        t0 = b * beat
        bar_idx = (b // 4) % len(chords)
        in_bar = b % 4
        bass_midi, chord_midis = chords[bar_idx]

        # Electric piano chord on beat 0 and softly on beat 2.5
        if in_bar in (0, 2):
            hit_t = t0 + (0.5 * beat if in_bar == 2 else 0.0)
            dur = beat * (2.3 if in_bar == 0 else 1.4)
            i0 = int(hit_t * sr)
            i1 = min(n, int((hit_t + dur) * sr))
            for i in range(i0, i1):
                t = (i - i0) / sr
                env = min(1.0, t / 0.018) * math.exp(-t * 1.15)
                sig_l = 0.0
                sig_r = 0.0
                for k, m in enumerate(chord_midis):
                    f = note_freq(m)
                    wobble = 1.0 + 0.0022 * math.sin(TWO_PI * 3.1 * (i / sr))
                    s = 0.11 * env * (
                        math.sin(TWO_PI * f * wobble * t)
                        + 0.25 * math.sin(TWO_PI * 2.0 * f * t) * math.exp(-t * 2.6)
                    )
                    pan = 0.25 + 0.5 * (k / max(1, len(chord_midis) - 1))
                    sig_l += s * (1.0 - pan)
                    sig_r += s * pan
                left[i] += sig_l
                right[i] += sig_r

        # Warm rounded bass on beat 0 and beat 2
        if in_bar in (0, 2):
            i0 = int(t0 * sr)
            i1 = min(n, int((t0 + beat * 1.8) * sr))
            bf = note_freq(bass_midi - (12 if bass_midi > 42 else 0))
            for i in range(i0, i1):
                t = (i - i0) / sr
                env = min(1.0, t / 0.025) * math.exp(-t * 1.6)
                sig = 0.24 * env * (math.sin(TWO_PI * bf * t) + 0.2 * math.sin(TWO_PI * 2.0 * bf * t))
                left[i] += sig
                right[i] += sig

        # Soft lo-fi kick on 0 and 2.5
        kick_times = [t0] if in_bar in (0,) else ([t0 + 0.5 * beat] if in_bar == 1 else ([t0] if in_bar == 2 else []))
        for kt in kick_times:
            i0 = int(kt * sr)
            i1 = min(n, int((kt + 0.24) * sr))
            phase = 0.0
            for i in range(i0, i1):
                t = (i - i0) / sr
                freq = 118.0 * math.exp(-t * 18.0) + 46.0
                phase += TWO_PI * freq / sr
                env = min(1.0, t / 0.004) * math.exp(-t * 11.0)
                k_sig = 0.34 * env * math.sin(phase)
                left[i] += k_sig
                right[i] += k_sig

        # Brushed snare on 1 and 3
        if in_bar in (1, 3):
            i0 = int(t0 * sr)
            i1 = min(n, int((t0 + 0.16) * sr))
            prev = 0.0
            for i in range(i0, i1):
                t = (i - i0) / sr
                env = min(1.0, t / 0.003) * math.exp(-t * 18.0)
                white = rng.uniform(-1.0, 1.0)
                # Simple mellow lowpass noise
                prev = 0.65 * prev + 0.35 * white
                body = math.sin(TWO_PI * 190.0 * t) * math.exp(-t * 25.0)
                s_sig = 0.11 * env * (0.75 * prev + 0.25 * body)
                left[i] += s_sig
                right[i] += s_sig * 0.96

        # Swung soft hi-hat eighth notes
        for half, swing in ((0.0, 1.0), (0.56 * beat, 0.55)):
            ht = t0 + half
            i0 = int(ht * sr)
            i1 = min(n, int((ht + 0.05) * sr))
            prev = 0.0
            for i in range(i0, i1):
                t = (i - i0) / sr
                env = math.exp(-t * 55.0) * swing
                w = rng.uniform(-1.0, 1.0)
                hp = w - prev
                prev = w
                h_sig = 0.035 * env * hp
                left[i] += h_sig * 0.85
                right[i] += h_sig * 1.0

    # Subtle warm tape noise floor
    lp = 0.0
    for i in range(n):
        w = rng.uniform(-1.0, 1.0)
        lp = 0.92 * lp + 0.08 * w
        left[i] += lp * 0.008
        right[i] += lp * 0.008

    add_stereo_delay(left, right, delay_sec=0.366, feedback=0.32, mix=0.20)
    return left, right


def make_pine_echo(duration: float = 20.0) -> tuple[list[float], list[float]]:
    """Tranquil forest acoustic pluck / kalimba melody in G major pentatonic."""
    n = int(duration * SAMPLE_RATE)
    left = [0.0] * n
    right = [0.0] * n
    sr = SAMPLE_RATE

    # Gentle airy G-D fifth drone bed
    drone_notes = [note_freq(43), note_freq(50), note_freq(55)]
    for i in range(n):
        t = i / sr
        breath = 0.72 + 0.28 * math.sin(TWO_PI * 0.14 * t)
        sig_l = 0.0
        sig_r = 0.0
        for idx, f in enumerate(drone_notes):
            s = 0.09 * breath * math.sin(TWO_PI * f * t + idx * 0.7)
            s += 0.025 * breath * math.sin(TWO_PI * f * 1.003 * t + idx * 1.2)
            sig_l += s * (0.9 if idx == 0 else (1.0 if idx == 1 else 0.5))
            sig_r += s * (0.9 if idx == 0 else (0.5 if idx == 1 else 1.0))
        left[i] += sig_l
        right[i] += sig_r

    # Kalimba/harp plucked motif (midi note, start sec, pan)
    pattern = [
        (67, 0.5, 0.35), (71, 1.05, 0.65), (74, 1.6, 0.50), (79, 2.25, 0.25),
        (76, 3.1, 0.72), (74, 3.7, 0.45), (71, 4.35, 0.60), (69, 5.1, 0.30),
        (67, 6.2, 0.55), (71, 6.75, 0.25), (74, 7.3, 0.70), (81, 8.0, 0.42),
        (79, 8.9, 0.62), (74, 9.5, 0.34), (71, 10.2, 0.52), (67, 11.0, 0.48),
        (64, 12.1, 0.30), (67, 12.65, 0.68), (71, 13.25, 0.42), (74, 13.9, 0.58),
        (76, 14.8, 0.26), (74, 15.5, 0.65), (71, 16.2, 0.40), (67, 17.0, 0.52),
    ]

    for midi, t0, pan in pattern:
        f = note_freq(midi)
        i0 = int(t0 * sr)
        i1 = min(n, int((t0 + 2.6) * sr))
        for i in range(i0, i1):
            t = (i - i0) / sr
            attack = min(1.0, t / 0.008)
            decay = math.exp(-t * 2.1)
            harmonic = (
                math.sin(TWO_PI * f * t)
                + 0.35 * math.sin(TWO_PI * 2.0 * f * t) * math.exp(-t * 4.5)
                + 0.14 * math.sin(TWO_PI * 3.0 * f * t) * math.exp(-t * 8.0)
            )
            sig = 0.26 * attack * decay * harmonic
            left[i] += sig * math.cos(pan * math.pi * 0.5)
            right[i] += sig * math.sin(pan * math.pi * 0.5)

    # Spacious canyon ping-pong echo
    add_stereo_delay(left, right, delay_sec=0.48, feedback=0.48, mix=0.36)
    return left, right


def main() -> None:
    out_dir = os.path.join(os.path.dirname(os.path.dirname(__file__)), "app", "src", "main", "res", "raw")
    tracks = [
        ("amber_drift.wav", make_amber_drift),
        ("midnight_cassette.wav", make_midnight_cassette),
        ("pine_echo.wav", make_pine_echo),
    ]
    for filename, fn in tracks:
        path = os.path.join(out_dir, filename)
        l, r = fn()
        write_stereo_wav(path, l, r)
        size_kb = os.path.getsize(path) / 1024.0
        print(f"Generated {path} ({size_kb:.1f} KB)")


if __name__ == "__main__":
    main()
