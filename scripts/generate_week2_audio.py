#!/usr/bin/env python3
"""
Synthesizes a warm, lower-pitched, sweet devotional soundbed (low G-scale bamboo
bansuri with legato meend glides + velvety deep tanpura drone + mellow singing-bowl
tactile chimes), mixes it with authentic Pavitra Mandir temple recordings (bell,
flower, water, conch), and — when neural Hindi voiceover clips are present for
the day — blends the real Hindi narration on top with smooth automatic sidechain
ducking so every word is crystal clear and soothing.

Uses only Python standard library + ffmpeg.

Usage:
  python3 scripts/generate_week2_audio.py <mode:aarti|abhishek> <out.wav> [day_key]
"""

import json
import math
import struct
import subprocess
import sys
import tempfile
import wave
from pathlib import Path

ROOT = Path("/Users/bhuwanjoshi/work/worship")
RAW_AUDIO_DIR = ROOT / "android/app/src/main/res/raw"
VO_BASE_DIR = ROOT / "marketing/facebook_reels_week2/voiceover"
SAMPLE_RATE = 44100
DURATION_SEC = 18.0

# Exact synced voiceover cue windows: (start_sec, target_max_dur_sec)
VO_SLOTS = [
    (0.26, 2.72),  # Seg 1: Act 1 Hook
    (3.10, 2.58),  # Seg 2: Act 2A Bell & Diya tap
    (5.78, 2.40),  # Seg 3: Act 2B Pushparpan & Aarti / Abhishek tap
    (8.22, 2.18),  # Seg 4: Act 2C 432 Hz Shankh Naad
    (10.48, 2.42), # Seg 5: Act 2D 2-Phone Real App Proof
    (12.96, 4.62), # Seg 6: Act 3 Google Play Download Ad + Mantra Greeting (finishes cleanly by 17.62s)
]


def soft_clip(x: float) -> float:
    return math.tanh(x * 1.05) / 1.05


def add_warm_tanpura_drone(buf_l, buf_r, duration: float):
    """Deep, velvety G2-D3-G3 Tanpura drone (lower pitch, soft warm overtones, zero buzz)."""
    n = len(buf_l)
    cycle_sec = 3.6
    strings = [
        (0.00, 144.30, 0.24, -0.16),  # Mandra Pa (D3)
        (0.92, 192.40, 0.22,  0.14),  # Madhya Sa 1 (G3)
        (1.82, 192.72, 0.19, -0.10),  # Madhya Sa 2
        (2.72,  96.20, 0.34,  0.06),  # Deep Kharaja Sa (G2 warm anchor)
    ]
    for i in range(n):
        t = i / SAMPLE_RATE
        env_master = min(1.0, t / 0.95) * min(1.0, max(0.0, (duration - t) / 1.15))
        duck = 0.76 if 8.6 <= t <= 12.0 else 1.0

        phase_in_cycle = t % cycle_sec
        val_l = 0.0
        val_r = 0.0
        for onset, freq, amp, pan in strings:
            dt = (phase_in_cycle - onset) % cycle_sec
            attack = min(1.0, dt / 0.22)
            decay = math.exp(-dt * 0.58)
            s_env = attack * decay
            w = 2.0 * math.pi * freq * t
            tone = (
                0.78 * math.sin(w)
                + 0.17 * math.sin(2.0 * w + 0.25)
                + 0.05 * math.sin(3.0 * w + 0.55)
            )
            sample = tone * s_env * amp
            g_l = 0.5 * (1.0 - pan)
            g_r = 0.5 * (1.0 + pan)
            val_l += sample * g_l
            val_r += sample * g_r

        gain = 0.165 * env_master * duck
        buf_l[i] += val_l * gain
        buf_r[i] += val_r * gain


def add_warm_pad_chord(buf_l, buf_r, start_sec: float, dur_sec: float, freqs, amp: float = 0.045):
    """Subtle, sweet harmonium/warm-strings cushion holding gentle lower consonance."""
    i0 = max(0, int(start_sec * SAMPLE_RATE))
    i1 = min(len(buf_l), int((start_sec + dur_sec) * SAMPLE_RATE))
    attack = min(0.85, dur_sec * 0.30)
    release = min(1.10, dur_sec * 0.35)
    for i in range(i0, i1):
        dt = (i - i0) / SAMPLE_RATE
        rem = (i1 - i) / SAMPLE_RATE
        a = 0.5 - 0.5 * math.cos(math.pi * min(1.0, dt / attack))
        r = 0.5 - 0.5 * math.cos(math.pi * min(1.0, rem / release))
        env = a * r * amp
        val_l = 0.0
        val_r = 0.0
        for idx, f in enumerate(freqs):
            w = 2.0 * math.pi * f * (i / SAMPLE_RATE)
            s = (0.86 * math.sin(w) + 0.14 * math.sin(2.0 * w)) * env
            pan = -0.22 + 0.44 * (idx / max(1, len(freqs) - 1))
            val_l += s * 0.5 * (1.0 - pan)
            val_r += s * 0.5 * (1.0 + pan)
        buf_l[i] += val_l
        buf_r[i] += val_r


def add_sweet_bansuri_note(
    buf_l, buf_r, start_sec: float, dur_sec: float,
    freq_start: float, freq_end: float, amp: float, pan: float = 0.0
):
    """Low, velvety bamboo bansuri note with smooth Indian meend glide and soft vibrato."""
    i0 = max(0, int(start_sec * SAMPLE_RATE))
    i1 = min(len(buf_l), int((start_sec + dur_sec) * SAMPLE_RATE))
    attack = min(0.24, dur_sec * 0.30)
    release = min(0.45, dur_sec * 0.42)
    g_l = 0.5 * (1.0 - pan)
    g_r = 0.5 * (1.0 + pan)

    phase = 0.0
    for i in range(i0, i1):
        dt = (i - i0) / SAMPLE_RATE
        rem = (i1 - i) / SAMPLE_RATE
        a = 0.5 - 0.5 * math.cos(math.pi * min(1.0, dt / attack))
        r = 0.5 - 0.5 * math.cos(math.pi * min(1.0, rem / release))

        glide_frac = min(1.0, dt / 0.22)
        glide_ease = 0.5 - 0.5 * math.cos(math.pi * glide_frac)
        inst_freq = freq_start + (freq_end - freq_start) * glide_ease

        vib_depth = 0.0055 * min(1.0, max(0.0, (dt - 0.18) / 0.32))
        inst_freq *= (1.0 + vib_depth * math.sin(2.0 * math.pi * 4.3 * dt))

        phase += 2.0 * math.pi * inst_freq / SAMPLE_RATE
        tone = 0.90 * math.sin(phase) + 0.085 * math.sin(2.0 * phase) + 0.015 * math.sin(3.0 * phase)
        s = tone * a * r * amp
        buf_l[i] += s * g_l
        buf_r[i] += s * g_r


def add_sweet_bansuri_melody(buf_l, buf_r):
    """Lower-register, sweet morning Raag Bhupali bass-bansuri melody (G3..G4 range)."""
    SA = 192.40   # G3
    RE = 216.45   # A3
    GA = 240.50   # B3
    PA = 288.60   # D4
    DHA = 324.68  # E4
    SA2 = 384.80  # G4

    add_warm_pad_chord(buf_l, buf_r, 0.20, 6.40, [SA, GA, PA], 0.042)
    add_warm_pad_chord(buf_l, buf_r, 6.00, 4.60, [SA, PA, DHA], 0.038)
    add_warm_pad_chord(buf_l, buf_r, 10.40, 7.40, [SA, GA, PA, SA2 * 0.5], 0.046)

    notes = [
        (0.75, 0.85, RE,  GA,  0.105, -0.14),
        (1.48, 0.90, GA,  PA,  0.115,  0.10),
        (2.26, 1.15, PA,  DHA, 0.100,  0.16),
        (4.15, 0.85, DHA, PA,  0.095, -0.12),
        (4.90, 1.05, PA,  GA,  0.095,  0.12),
        (6.30, 0.65, RE,  GA,  0.100, -0.12),
        (6.85, 0.68, GA,  PA,  0.110,  0.08),
        (7.42, 0.72, PA,  DHA, 0.115,  0.14),
        (8.02, 0.90, DHA, SA2, 0.100,  0.00),
        (10.75, 0.72, SA2, DHA, 0.092, -0.12),
        (11.35, 0.75, DHA, PA,  0.098,  0.10),
        (11.98, 0.95, PA,  GA,  0.092,  0.00),
        (13.25, 0.78, RE,  GA,  0.092, -0.12),
        (13.92, 0.78, GA,  PA,  0.100,  0.10),
        (14.58, 0.92, PA,  DHA, 0.100,  0.12),
        (15.55, 2.05, DHA, SA2, 0.105,  0.00),
    ]
    for st, dur, f0, f1, amp, pan in notes:
        add_sweet_bansuri_note(buf_l, buf_r, st, dur, f0, f1, amp, pan)


def add_mellow_tap_chime(buf_l, buf_r, start_sec: float, base_freq: float = 384.8, amp: float = 0.14):
    """Soft, sweet singing-bowl / warm kalimba tap cue (low pitch, rounded attack)."""
    i0 = max(0, int(start_sec * SAMPLE_RATE))
    i1 = min(len(buf_l), int((start_sec + 0.42) * SAMPLE_RATE))
    for i in range(i0, i1):
        dt = (i - i0) / SAMPLE_RATE
        env = min(1.0, dt / 0.014) * math.exp(-dt * 11.5)
        tone = (
            0.80 * math.sin(2.0 * math.pi * base_freq * dt)
            + 0.20 * math.sin(2.0 * math.pi * base_freq * 1.5 * dt)
        )
        s = tone * env * amp
        buf_l[i] += s
        buf_r[i] += s


def add_soft_wood_tick(buf_l, buf_r, start_sec: float, amp: float = 0.050):
    """Ultra-gentle, warm low-register wooden tick for Play Store typing."""
    i0 = max(0, int(start_sec * SAMPLE_RATE))
    i1 = min(len(buf_l), int((start_sec + 0.048) * SAMPLE_RATE))
    for i in range(i0, i1):
        dt = (i - i0) / SAMPLE_RATE
        env = min(1.0, dt / 0.004) * math.exp(-dt * 75.0)
        tone = 0.78 * math.sin(2.0 * math.pi * 520.0 * dt) + 0.22 * math.sin(2.0 * math.pi * 780.0 * dt)
        s = tone * env * amp
        buf_l[i] += s
        buf_r[i] += s


def add_warm_bowl_arp(buf_l, buf_r, start_sec: float, freqs, step_sec: float = 0.075, amp: float = 0.11):
    """Sweet, mellow singing-bowl / warm harp chord."""
    for idx, f in enumerate(freqs):
        t0 = start_sec + idx * step_sec
        i0 = max(0, int(t0 * SAMPLE_RATE))
        i1 = min(len(buf_l), int((t0 + 1.45) * SAMPLE_RATE))
        pan = -0.26 + 0.52 * (idx / max(1, len(freqs) - 1))
        g_l = 0.5 * (1.0 - pan)
        g_r = 0.5 * (1.0 + pan)
        for i in range(i0, i1):
            dt = (i - i0) / SAMPLE_RATE
            env = min(1.0, dt / 0.022) * math.exp(-dt * 2.9)
            tone = (
                0.82 * math.sin(2.0 * math.pi * f * dt)
                + 0.15 * math.sin(2.0 * math.pi * f * 2.0 * dt)
                + 0.03 * math.sin(2.0 * math.pi * f * 3.0 * dt)
            )
            s = tone * env * amp
            buf_l[i] += s * g_l
            buf_r[i] += s * g_r


def generate_bed_wav(path: Path):
    total_samples = int(DURATION_SEC * SAMPLE_RATE)
    buf_l = [0.0] * total_samples
    buf_r = [0.0] * total_samples

    add_warm_tanpura_drone(buf_l, buf_r, DURATION_SEC)
    add_sweet_bansuri_melody(buf_l, buf_r)

    add_mellow_tap_chime(buf_l, buf_r, 3.60, 384.80, 0.14)
    add_mellow_tap_chime(buf_l, buf_r, 6.05, 432.90, 0.14)
    add_mellow_tap_chime(buf_l, buf_r, 8.60, 481.00, 0.14)

    add_warm_bowl_arp(buf_l, buf_r, 10.42, [288.60, 384.80, 481.00], 0.070, 0.10)
    add_warm_bowl_arp(buf_l, buf_r, 12.82, [288.60, 384.80, 481.00, 577.20], 0.070, 0.11)

    for k in range(14):
        if k == 7:
            continue
        add_soft_wood_tick(buf_l, buf_r, 13.30 + k * 0.082, 0.050)

    add_mellow_tap_chime(buf_l, buf_r, 15.53, 481.00, 0.135)
    add_warm_bowl_arp(buf_l, buf_r, 15.56, [288.60, 384.80, 481.00, 577.20], 0.068, 0.12)

    pcm = bytearray(total_samples * 4)
    idx = 0
    for i in range(total_samples):
        l = max(-32767, min(32767, int(soft_clip(buf_l[i]) * 31000)))
        r = max(-32767, min(32767, int(soft_clip(buf_r[i]) * 31000)))
        struct.pack_into("<hh", pcm, idx, l, r)
        idx += 4

    with wave.open(str(path), "wb") as wf:
        wf.setparams((2, 2, SAMPLE_RATE, total_samples, "NONE", "not compressed"))
        wf.writeframes(pcm)


def probe_duration(path: Path) -> float:
    out = subprocess.check_output(
        [
            "/opt/homebrew/bin/ffprobe", "-v", "error",
            "-show_entries", "format=duration",
            "-of", "default=noprint_wrappers=1:nokey=1",
            str(path),
        ],
        text=True,
    ).strip()
    return float(out) if out else 0.0


def build_voiceover_track(day_key: str, out_vo_wav: Path) -> bool:
    """
    Trims silence, compacts excessive internal pauses (>0.32s -> 0.24s), applies minimal
    natural tempo fit (<=1.14x max) only if needed, adds warm studio EQ, and places all 6
    Hindi phrases into a synced 18.0s stereo WAV.
    """
    vo_dir = VO_BASE_DIR / day_key
    manifest_path = vo_dir / "manifest.json"
    if not manifest_path.exists():
        return False

    manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
    segments = manifest.get("segments", [])
    if not segments:
        return False

    with tempfile.TemporaryDirectory(prefix="pavitra_vo_") as tmp:
        tmp_dir = Path(tmp)
        prepared_clips = []

        for idx, seg in enumerate(segments):
            src = vo_dir / seg["file"]
            if not src.exists():
                return False

            start_sec, max_dur = VO_SLOTS[idx] if idx < len(VO_SLOTS) else (seg["start_sec"], seg["max_dur_sec"])

            # Step 1: Trim leading/trailing silence & cap long internal pauses (>0.32s) gracefully
            trimmed = tmp_dir / f"trim_{idx}.wav"
            trim_filter = (
                "aresample=44100,"
                "silenceremove=start_periods=1:start_duration=0.02:start_threshold=-38dB:"
                "stop_periods=-1:stop_duration=0.26:stop_threshold=-38dB,"
                "areverse,silenceremove=start_periods=1:start_duration=0.02:start_threshold=-38dB,areverse"
            )
            subprocess.run(
                [
                    "/opt/homebrew/bin/ffmpeg", "-y", "-loglevel", "error",
                    "-i", str(src), "-af", trim_filter,
                    "-ar", str(SAMPLE_RATE), "-ac", "1", str(trimmed),
                ],
                check=True,
            )

            dur = probe_duration(trimmed)
            # Only nudge tempo slightly if speech exceeds its act slot (capped cleanly at 1.15x)
            tempo = 1.0
            if dur > max_dur:
                tempo = min(1.15, dur / max_dur)

            final_clip = tmp_dir / f"fit_{idx}.wav"
            af_parts = [
                f"atempo={tempo:.4f}" if tempo > 1.005 else "anull",
                "highpass=f=85",
                "equalizer=f=220:t=q:w=1.1:g=2.4",   # Warm chest richness
                "equalizer=f=2600:t=q:w=1.4:g=1.4",  # Crisp Hindi diction clarity
                "lowpass=f=7800",                    # Smooth silk highs (no harsh sibilance)
                "afade=t=in:st=0:d=0.015",
            ]
            subprocess.run(
                [
                    "/opt/homebrew/bin/ffmpeg", "-y", "-loglevel", "error",
                    "-i", str(trimmed), "-af", ",".join(af_parts),
                    "-ar", str(SAMPLE_RATE), "-ac", "2", str(final_clip),
                ],
                check=True,
            )
            fit_dur = probe_duration(final_clip)
            prepared_clips.append((final_clip, start_sec, fit_dur, tempo))

        # Step 2: Assemble all 6 clips cleanly on exact 18.0s timeline (guarantee zero overlap)
        inputs = []
        filter_lines = []
        labels = []
        prev_end = 0.0
        for idx, (clip, start_sec, fit_dur, tempo) in enumerate(prepared_clips):
            actual_start = max(start_sec, prev_end + 0.08)
            delay_ms = int(round(actual_start * 1000))
            inputs.extend(["-i", str(clip)])
            lbl = f"v{idx}"
            filter_lines.append(f"[{idx}:a]adelay={delay_ms}|{delay_ms}[{lbl}]")
            labels.append(f"[{lbl}]")
            prev_end = actual_start + fit_dur
            print(f"  [VO MIX #{idx+1}] start={actual_start:.2f}s dur={fit_dur:.2f}s end={prev_end:.2f}s (tempo={tempo:.2f}x)")

        # Warm studio vocal compression + subtle temple ambience + pad cleanly to 18.5s (trimmed cleanly to 18.0s after final mix)
        filter_complex = (
            ";".join(filter_lines)
            + ";"
            + "".join(labels)
            + f"amix=inputs={len(prepared_clips)}:normalize=0,"
            "acompressor=threshold=-18dB:ratio=2.2:attack=14:release=180:makeup=1.4,"
            "aecho=0.92:0.90:34:0.07,volume=1.08,alimiter=limit=0.82,apad=whole_dur=18.5[vout]"
        )

        subprocess.run(
            [
                "/opt/homebrew/bin/ffmpeg", "-y", "-loglevel", "error",
                *inputs,
                "-filter_complex", filter_complex,
                "-map", "[vout]",
                "-t", "18.50",
                "-ar", str(SAMPLE_RATE), "-ac", "2",
                str(out_vo_wav),
            ],
            check=True,
        )
    return True


def mix_final_track(mode: str, out_wav: Path, day_key: str = ""):
    tmp_bed = out_wav.with_name(out_wav.stem + "_bed.wav")
    tmp_music = out_wav.with_name(out_wav.stem + "_music.wav")
    tmp_vo = out_wav.with_name(out_wav.stem + "_vo.wav")

    generate_bed_wav(tmp_bed)

    bell = str(RAW_AUDIO_DIR / "bell.ogg")
    water = str(RAW_AUDIO_DIR / "water_offering.ogg")
    flower = str(RAW_AUDIO_DIR / "flower_offering.ogg")
    conch = str(RAW_AUDIO_DIR / "conch.ogg")

    if mode == "abhishek":
        mid_sfx = (
            "[2:a]aresample=44100,lowpass=f=3800,pan=stereo|c0=0.80*c0|c1=0.80*c0,adelay=6060|6060[mid];"
        )
    else:
        mid_sfx = (
            "[3:a]aresample=44100,lowpass=f=3800,pan=stereo|c0=0.80*c0|c1=0.80*c0,adelay=6060|6060[mid];"
        )

    music_filter = (
        "[0:a]aresample=44100,lowpass=f=2200,"
        "equalizer=f=240:t=q:w=1.2:g=2.5,equalizer=f=1600:t=q:w=1.4:g=-3.0,"
        "aecho=0.84:0.86:68|138:0.26|0.15,volume=1.08[bed];"
        "[1:a]aresample=44100,asetrate=44100*0.94,aresample=44100,lowpass=f=4200,"
        "pan=stereo|c0=0.70*c0|c1=0.70*c0,adelay=40|40[b1];"
        "[1:a]aresample=44100,asetrate=44100*0.94,aresample=44100,lowpass=f=4200,"
        "pan=stereo|c0=0.58*c0|c1=0.58*c0,adelay=3620|3620[b2];"
        + mid_sfx +
        "[4:a]aresample=44100,lowpass=f=3200,atrim=0:3.75,"
        "afade=t=in:st=0:d=0.30,afade=t=out:st=2.60:d=1.10,volume=0.55,adelay=8620|8620[sh];"
        "[1:a]aresample=44100,asetrate=44100*0.94,aresample=44100,lowpass=f=3400,"
        "pan=stereo|c0=0.34*c0|c1=0.34*c0,atrim=0:2.2,afade=t=out:st=1.3:d=0.9,adelay=15560|15560[b3];"
        "[bed][b1][b2][mid][sh][b3]amix=inputs=6:normalize=0,volume=1.65,alimiter=limit=0.88,afade=t=out:st=17.1:d=0.9[out]"
    )

    subprocess.run(
        [
            "/opt/homebrew/bin/ffmpeg", "-y", "-loglevel", "error",
            "-i", str(tmp_bed), "-i", bell, "-i", water, "-i", flower, "-i", conch,
            "-filter_complex", music_filter, "-map", "[out]",
            "-t", f"{DURATION_SEC:.2f}", "-ar", str(SAMPLE_RATE), "-ac", "2",
            str(tmp_music),
        ],
        check=True,
    )
    tmp_bed.unlink(missing_ok=True)

    has_vo = bool(day_key) and build_voiceover_track(day_key, tmp_vo)
    if has_vo:
        # Smooth automatic sidechain ducking using separate inputs (avoids asplit EOF drift!)
        # Music dips gently underneath the Hindi voice and blooms back warmly during pauses.
        final_filter = (
            "[0:a]volume=0.72,afade=t=out:st=17.40:d=0.60,apad=whole_dur=18.5[m_base];"
            "[m_base][1:a]sidechaincompress=threshold=0.025:ratio=3.2:attack=35:release=280:makeup=1[m_ducked];"
            "[m_ducked][2:a]amix=inputs=2:normalize=0:duration=longest,volume=1.28,alimiter=limit=0.86,atrim=0:18.0[out]"
        )
        subprocess.run(
            [
                "/opt/homebrew/bin/ffmpeg", "-y", "-loglevel", "error",
                "-i", str(tmp_music), "-i", str(tmp_vo), "-i", str(tmp_vo),
                "-filter_complex", final_filter, "-map", "[out]",
                "-t", f"{DURATION_SEC:.2f}", "-ar", str(SAMPLE_RATE), "-ac", "2",
                str(out_wav),
            ],
            check=True,
        )
        tmp_music.unlink(missing_ok=True)
        tmp_vo.unlink(missing_ok=True)
        print(f"[AUDIO+VO OK] {out_wav} ({out_wav.stat().st_size / 1024:.0f} KB, day={day_key})")
    else:
        tmp_music.replace(out_wav)
        print(f"[AUDIO OK] {out_wav} ({out_wav.stat().st_size / 1024:.0f} KB, music only)")


if __name__ == "__main__":
    mode = sys.argv[1] if len(sys.argv) > 1 else "aarti"
    out = Path(sys.argv[2]) if len(sys.argv) > 2 else Path("/tmp/pavitra_week2_audio.wav")
    day = sys.argv[3].lower() if len(sys.argv) > 3 else ""
    out.parent.mkdir(parents=True, exist_ok=True)
    mix_final_track(mode, out, day)
