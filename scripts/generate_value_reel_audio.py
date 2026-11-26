#!/usr/bin/env python3
"""
Builds the complete audio track for Week 2 Value-First Reels (Monday..Saturday)
directly from marketing/facebook_reels_week2/value_vo/<day>/timeline.json:
  - Lower-pitched, sweet velvety Tanpura (G2-D3-G3) + low bamboo Bansuri with
    legato meend glides + soft harmonium cushion (dynamically sized to timeline).
  - Authentic temple SFX (deep brass bell, water stream / flower shower / shodhan
    chime, 432 Hz conch) aligned to the exact voice-driven beat timestamps.
  - 1.00x natural-speed neural Hindi narration mixed with warm studio EQ and
    automatic smooth sidechain music ducking.

Usage:
  /opt/homebrew/bin/python3 scripts/generate_value_reel_audio.py <day> <out.wav> [abhishek|pushparpan|shodhan]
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
VO_DIR = ROOT / "marketing/facebook_reels_week2/value_vo"
SAMPLE_RATE = 44100


def soft_clip(x: float) -> float:
    return math.tanh(x * 1.05) / 1.05


def add_warm_tanpura(buf_l, buf_r, duration: float, conch_window):
    n = len(buf_l)
    cycle_sec = 3.8
    strings = [
        (0.00, 144.30, 0.24, -0.16),
        (0.96, 192.40, 0.22,  0.14),
        (1.92, 192.72, 0.19, -0.10),
        (2.86,  96.20, 0.35,  0.06),
    ]
    c0, c1 = conch_window
    for i in range(n):
        t = i / SAMPLE_RATE
        env_master = min(1.0, t / 1.0) * min(1.0, max(0.0, (duration - t) / 1.4))
        duck = 0.78 if c0 <= t <= c1 else 1.0
        phase = t % cycle_sec
        vl = vr = 0.0
        for onset, freq, amp, pan in strings:
            dt = (phase - onset) % cycle_sec
            s_env = min(1.0, dt / 0.24) * math.exp(-dt * 0.54)
            w = 2.0 * math.pi * freq * t
            tone = 0.80 * math.sin(w) + 0.16 * math.sin(2.0 * w + 0.25) + 0.04 * math.sin(3.0 * w + 0.5)
            s = tone * s_env * amp
            vl += s * 0.5 * (1.0 - pan)
            vr += s * 0.5 * (1.0 + pan)
        g = 0.165 * env_master * duck
        buf_l[i] += vl * g
        buf_r[i] += vr * g


def add_warm_pad(buf_l, buf_r, start_sec: float, dur_sec: float, freqs, amp: float = 0.040):
    i0 = max(0, int(start_sec * SAMPLE_RATE))
    i1 = min(len(buf_l), int((start_sec + dur_sec) * SAMPLE_RATE))
    attack = min(1.2, dur_sec * 0.28)
    release = min(1.5, dur_sec * 0.32)
    for i in range(i0, i1):
        dt = (i - i0) / SAMPLE_RATE
        rem = (i1 - i) / SAMPLE_RATE
        a = 0.5 - 0.5 * math.cos(math.pi * min(1.0, dt / attack))
        r = 0.5 - 0.5 * math.cos(math.pi * min(1.0, rem / release))
        env = a * r * amp
        vl = vr = 0.0
        for idx, f in enumerate(freqs):
            w = 2.0 * math.pi * f * (i / SAMPLE_RATE)
            s = (0.88 * math.sin(w) + 0.12 * math.sin(2.0 * w)) * env
            pan = -0.22 + 0.44 * (idx / max(1, len(freqs) - 1))
            vl += s * 0.5 * (1.0 - pan)
            vr += s * 0.5 * (1.0 + pan)
        buf_l[i] += vl
        buf_r[i] += vr


def add_bansuri_note(buf_l, buf_r, start_sec: float, dur_sec: float, f0: float, f1: float, amp: float, pan: float = 0.0):
    i0 = max(0, int(start_sec * SAMPLE_RATE))
    i1 = min(len(buf_l), int((start_sec + dur_sec) * SAMPLE_RATE))
    attack = min(0.28, dur_sec * 0.30)
    release = min(0.55, dur_sec * 0.42)
    gl = 0.5 * (1.0 - pan)
    gr = 0.5 * (1.0 + pan)
    phase = 0.0
    for i in range(i0, i1):
        dt = (i - i0) / SAMPLE_RATE
        rem = (i1 - i) / SAMPLE_RATE
        a = 0.5 - 0.5 * math.cos(math.pi * min(1.0, dt / attack))
        r = 0.5 - 0.5 * math.cos(math.pi * min(1.0, rem / release))
        gf = min(1.0, dt / 0.25)
        ge = 0.5 - 0.5 * math.cos(math.pi * gf)
        freq = f0 + (f1 - f0) * ge
        vib = 0.005 * min(1.0, max(0.0, (dt - 0.20) / 0.35))
        freq *= (1.0 + vib * math.sin(2.0 * math.pi * 4.2 * dt))
        phase += 2.0 * math.pi * freq / SAMPLE_RATE
        tone = 0.91 * math.sin(phase) + 0.075 * math.sin(2.0 * phase) + 0.015 * math.sin(3.0 * phase)
        s = tone * a * r * amp
        buf_l[i] += s * gl
        buf_r[i] += s * gr


def add_singing_bowl(buf_l, buf_r, start_sec: float, freqs, step_sec: float = 0.085, amp: float = 0.095):
    for idx, f in enumerate(freqs):
        t0 = start_sec + idx * step_sec
        i0 = max(0, int(t0 * SAMPLE_RATE))
        i1 = min(len(buf_l), int((t0 + 2.0) * SAMPLE_RATE))
        pan = -0.22 + 0.44 * (idx / max(1, len(freqs) - 1))
        gl, gr = 0.5 * (1.0 - pan), 0.5 * (1.0 + pan)
        for i in range(i0, i1):
            dt = (i - i0) / SAMPLE_RATE
            env = min(1.0, dt / 0.030) * math.exp(-dt * 2.1)
            tone = 0.84 * math.sin(2.0 * math.pi * f * dt) + 0.14 * math.sin(2.0 * math.pi * f * 2.0 * dt) + 0.02 * math.sin(2.0 * math.pi * f * 3.0 * dt)
            s = tone * env * amp
            buf_l[i] += s * gl
            buf_r[i] += s * gr


def get_step2_beat(beats: dict):
    return beats.get("step2_ritual") or beats.get("step2_abhishek")


def generate_bed_wav(path: Path, timeline: dict, ritual_mode: str):
    duration = float(timeline["total_duration"])
    beats = {b["id"]: b for b in timeline["beats"]}
    total_samples = int(math.ceil(duration * SAMPLE_RATE))
    buf_l = [0.0] * total_samples
    buf_r = [0.0] * total_samples

    b2 = beats["step1_breathe"]
    b3 = get_step2_beat(beats)
    b4 = beats["step3_shankh"]
    b5 = beats["soft_bridge"]

    add_warm_tanpura(buf_l, buf_r, duration, (b4["beat_start"] + 1.2, b4["beat_end"] + 0.6))

    SA, RE, GA, PA, DHA, SA2 = 192.40, 216.45, 240.50, 288.60, 324.68, 384.80

    add_warm_pad(buf_l, buf_r, 0.2, b2["beat_end"] - 0.1, [SA, GA, PA], 0.042)
    add_warm_pad(buf_l, buf_r, b2["beat_end"] - 0.8, (b4["beat_end"] - b2["beat_end"]) + 1.2, [SA, PA, DHA], 0.040)
    add_warm_pad(buf_l, buf_r, b5["beat_start"] - 0.8, (duration - b5["beat_start"]) + 0.7, [SA, GA, PA, SA2 * 0.5], 0.045)

    melody = [
        (0.70, 1.30, RE,  GA,  0.092, -0.14),
        (1.85, 1.40, GA,  PA,  0.100,  0.10),
        (3.45, 1.50, PA,  GA,  0.088, -0.08),
        (b2["beat_start"] + 0.30, 1.40, GA,  PA,  0.090, -0.12),
        (b2["vo_end"] - 0.10,     1.45, PA,  DHA, 0.105,  0.14),
        (b3["beat_start"] + 0.45, 1.25, DHA, PA,  0.090, -0.10),
        (b3["beat_start"] + 1.65, 1.35, PA,  GA,  0.095,  0.10),
        (b3["vo_end"] - 0.05,     1.15, GA,  PA,  0.098,  0.00),
        (b4["beat_start"] + 0.40, 1.20, GA,  PA,  0.092, -0.10),
        (b4["beat_start"] + 1.55, 1.30, PA,  DHA, 0.098,  0.12),
        (b5["beat_start"] + 0.45, 1.40, DHA, PA,  0.090, -0.12),
        (b5["beat_start"] + 2.20, 1.45, PA,  GA,  0.090,  0.10),
        (b5["beat_start"] + 4.10, 1.45, GA,  PA,  0.095, -0.08),
        (b5["beat_start"] + 5.70, 1.55, PA,  DHA, 0.098,  0.12),
        (max(b5["beat_start"] + 7.1, duration - 2.3), 2.15, DHA, SA2, 0.100, 0.00),
    ]
    for st, dur, f0, f1, amp, pan in melody:
        if st < duration - 0.3:
            add_bansuri_note(buf_l, buf_r, st, min(dur, duration - st), f0, f1, amp, pan)

    add_singing_bowl(buf_l, buf_r, b2["beat_start"], [192.40, 288.60, 384.80], 0.09, 0.090)
    if ritual_mode == "shodhan":
        # Golden purification shimmer mid-way through Step 2 when dried Nirmalya clears into fresh flowers!
        add_singing_bowl(buf_l, buf_r, b3["beat_start"] + 1.85, [240.50, 288.60, 324.68, 384.80], 0.075, 0.105)
    else:
        add_singing_bowl(buf_l, buf_r, b3["beat_start"], [240.50, 288.60, 384.80], 0.09, 0.085)
    add_singing_bowl(buf_l, buf_r, b5["beat_start"], [192.40, 240.50, 288.60, 384.80], 0.085, 0.095)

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


def build_voiceover_wav(day_key: str, timeline: dict, out_vo_wav: Path):
    day_dir = VO_DIR / day_key
    total_dur = float(timeline["total_duration"])
    beats = timeline["beats"]

    with tempfile.TemporaryDirectory(prefix="val_vo_") as tmp:
        tmp_dir = Path(tmp)
        inputs = []
        filter_lines = []
        labels = []

        for idx, b in enumerate(beats):
            src = day_dir / b["file"]
            clean_clip = tmp_dir / f"vo_{idx}.wav"
            af = (
                "aresample=44100,"
                "silenceremove=start_periods=1:start_duration=0.02:start_threshold=-38dB:"
                "stop_periods=-1:stop_duration=0.28:stop_threshold=-38dB,"
                "areverse,silenceremove=start_periods=1:start_duration=0.02:start_threshold=-38dB,areverse,"
                "highpass=f=85,"
                "equalizer=f=220:t=q:w=1.1:g=2.4,"
                "equalizer=f=2600:t=q:w=1.4:g=1.3,"
                "lowpass=f=7600,"
                "afade=t=in:st=0:d=0.015"
            )
            subprocess.run(
                [
                    "/opt/homebrew/bin/ffmpeg", "-y", "-loglevel", "error",
                    "-i", str(src), "-af", af,
                    "-ar", str(SAMPLE_RATE), "-ac", "2", str(clean_clip),
                ],
                check=True,
            )
            delay_ms = int(round(float(b["vo_start"]) * 1000))
            inputs.extend(["-i", str(clean_clip)])
            lbl = f"v{idx}"
            filter_lines.append(f"[{idx}:a]adelay={delay_ms}|{delay_ms}[{lbl}]")
            labels.append(f"[{lbl}]")

        pad_dur = total_dur + 0.6
        fc = (
            ";".join(filter_lines) + ";"
            + "".join(labels)
            + f"amix=inputs={len(beats)}:normalize=0,"
            "acompressor=threshold=-18dB:ratio=2.2:attack=14:release=180:makeup=1.4,"
            f"aecho=0.92:0.90:36:0.075,volume=1.10,alimiter=limit=0.84,apad=whole_dur={pad_dur:.2f}[vout]"
        )
        subprocess.run(
            [
                "/opt/homebrew/bin/ffmpeg", "-y", "-loglevel", "error",
                *inputs, "-filter_complex", fc, "-map", "[vout]",
                "-t", f"{pad_dur:.2f}", "-ar", str(SAMPLE_RATE), "-ac", "2",
                str(out_vo_wav),
            ],
            check=True,
        )


def mix_value_audio(day_key: str, out_wav: Path, ritual_mode: str = "pushparpan"):
    timeline_path = VO_DIR / day_key / "timeline.json"
    timeline = json.loads(timeline_path.read_text(encoding="utf-8"))
    total_dur = float(timeline["total_duration"])
    beats = {b["id"]: b for b in timeline["beats"]}
    b3 = get_step2_beat(beats)
    b4 = beats["step3_shankh"]

    tmp_bed = out_wav.with_name(out_wav.stem + "_bed.wav")
    tmp_music = out_wav.with_name(out_wav.stem + "_music.wav")
    tmp_vo = out_wav.with_name(out_wav.stem + "_vo.wav")

    generate_bed_wav(tmp_bed, timeline, ritual_mode)
    build_voiceover_wav(day_key, timeline, tmp_vo)

    bell = str(RAW_AUDIO_DIR / "bell.ogg")
    water = str(RAW_AUDIO_DIR / "water_offering.ogg")
    flower = str(RAW_AUDIO_DIR / "flower_offering.ogg")
    conch = str(RAW_AUDIO_DIR / "conch.ogg")

    b3_ms = int(round((b3["beat_start"] + 0.35) * 1000))
    b3_fl_ms = int(round((b3["beat_start"] + (2.10 if ritual_mode == "shodhan" else 0.70)) * 1000))
    b4_bell_ms = int(round((b4["beat_start"] + 0.15) * 1000))
    b4_conch_ms = int(round((b4["beat_start"] + 1.55) * 1000))
    fade_st = max(0.0, total_dur - 1.1)

    if ritual_mode == "abhishek":
        step2_sfx = (
            "[2:a]aresample=44100,lowpass=f=3600,pan=stereo|c0=0.72*c0|c1=0.72*c0,"
            f"afade=t=in:st=0:d=0.35,afade=t=out:st=2.3:d=0.6,adelay={b3_ms}|{b3_ms}[s2a];"
            f"[3:a]aresample=44100,lowpass=f=3600,pan=stereo|c0=0.52*c0|c1=0.52*c0,adelay={b3_fl_ms + 1600}|{b3_fl_ms + 1600}[s2b];"
        )
    else:
        step2_sfx = (
            f"[3:a]aresample=44100,lowpass=f=3600,pan=stereo|c0=0.72*c0|c1=0.72*c0,adelay={b3_fl_ms}|{b3_fl_ms}[s2a];"
            "[1:a]aresample=44100,asetrate=44100*0.92,aresample=44100,lowpass=f=3600,"
            f"pan=stereo|c0=0.40*c0|c1=0.40*c0,adelay={b3_ms}|{b3_ms}[s2b];"
        )

    music_filter = (
        "[0:a]aresample=44100,lowpass=f=2150,"
        "equalizer=f=230:t=q:w=1.2:g=2.6,equalizer=f=1500:t=q:w=1.4:g=-3.0,"
        "aecho=0.84:0.86:72|144:0.28|0.16,volume=1.15[bed];"
        "[1:a]aresample=44100,asetrate=44100*0.92,aresample=44100,lowpass=f=3800,"
        "pan=stereo|c0=0.68*c0|c1=0.68*c0,adelay=40|40[b1];"
        + step2_sfx +
        "[1:a]aresample=44100,asetrate=44100*0.92,aresample=44100,lowpass=f=3800,"
        f"pan=stereo|c0=0.52*c0|c1=0.52*c0,adelay={b4_bell_ms}|{b4_bell_ms}[b2];"
        "[4:a]aresample=44100,lowpass=f=3000,atrim=0:4.6,"
        f"afade=t=in:st=0:d=0.45,afade=t=out:st=3.2:d=1.35,volume=0.56,adelay={b4_conch_ms}|{b4_conch_ms}[sh];"
        f"[bed][b1][s2a][s2b][b2][sh]amix=inputs=6:normalize=0:duration=first,volume=1.60,alimiter=limit=0.88,afade=t=out:st={fade_st:.2f}:d=1.1,apad=whole_dur={total_dur + 0.6:.2f}[out]"
    )

    subprocess.run(
        [
            "/opt/homebrew/bin/ffmpeg", "-y", "-loglevel", "error",
            "-i", str(tmp_bed), "-i", bell, "-i", water, "-i", flower, "-i", conch,
            "-filter_complex", music_filter, "-map", "[out]",
            "-t", f"{total_dur + 0.5:.2f}", "-ar", str(SAMPLE_RATE), "-ac", "2",
            str(tmp_music),
        ],
        check=True,
    )
    tmp_bed.unlink(missing_ok=True)

    final_filter = (
        "[0:a]volume=0.76[m_base];"
        "[m_base][1:a]sidechaincompress=threshold=0.025:ratio=3.0:attack=40:release=320:makeup=1[m_ducked];"
        f"[m_ducked][2:a]amix=inputs=2:normalize=0:duration=longest,volume=1.28,alimiter=limit=0.86,atrim=0:{total_dur:.3f}[out]"
    )
    subprocess.run(
        [
            "/opt/homebrew/bin/ffmpeg", "-y", "-loglevel", "error",
            "-i", str(tmp_music), "-i", str(tmp_vo), "-i", str(tmp_vo),
            "-filter_complex", final_filter, "-map", "[out]",
            "-t", f"{total_dur:.3f}", "-ar", str(SAMPLE_RATE), "-ac", "2",
            str(out_wav),
        ],
        check=True,
    )
    tmp_music.unlink(missing_ok=True)
    tmp_vo.unlink(missing_ok=True)
    print(f"[VALUE AUDIO OK] {day_key} ({ritual_mode}) -> {out_wav.stat().st_size / 1024:.0f} KB, {total_dur:.2f}s")


if __name__ == "__main__":
    day = sys.argv[1].lower() if len(sys.argv) > 1 else "monday"
    out = Path(sys.argv[2]) if len(sys.argv) > 2 else Path(f"/tmp/pavitra_value_{day}_audio.wav")
    mode = sys.argv[3].lower() if len(sys.argv) > 3 else ("abhishek" if day == "monday" else ("shodhan" if day == "wednesday" else "pushparpan"))
    out.parent.mkdir(parents=True, exist_ok=True)
    mix_value_audio(day, out, mode)
