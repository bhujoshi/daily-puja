#!/usr/bin/env python3
"""
Synthesizes serene, natural-speed (1.00x, zero rushed speedup) Hindi neural voiceover
clips for Week 2 Value-First Reels (Monday through Saturday).

Outputs raw MP3 clips to marketing/facebook_reels_week2/value_vo/<day>/
and builds an exact voice-driven timeline.json so every visual beat aligns seamlessly
with the natural cadence of human speech.

Usage:
  /tmp/hindi_tts_venv/bin/python3 scripts/generate_value_reel_vo.py tue-sat swara
  /tmp/hindi_tts_venv/bin/python3 scripts/generate_value_reel_vo.py monday swara
  /tmp/hindi_tts_venv/bin/python3 scripts/generate_value_reel_vo.py all swara
"""

import asyncio
import json
import subprocess
import sys
import tempfile
from pathlib import Path
import edge_tts

ROOT = Path("/Users/bhuwanjoshi/work/worship")
VO_DIR = ROOT / "marketing/facebook_reels_week2/value_vo"

VOICES = {
    # Sweet, calm, warm Indian female Hindi voice (lowered slightly, natural devotional flow)
    "swara": ("hi-IN-SwaraNeural", "-4Hz", "+8%"),
    # Deep, serene, meditative Indian male Hindi voice
    "madhur": ("hi-IN-MadhurNeural", "-3Hz", "+6%"),
}

# Each beat: (beat_id, pad_before_sec, pad_after_sec, hindi_text)
VALUE_SCRIPTS = {
    "monday": [
        (
            "hook", 0.30, 0.45,
            "सोमवार की भागदौड़ में मन बेचैन लगे? तो सुबह बस तीन शिव नियम अपनाएँ।"
        ),
        (
            "step1_breathe", 0.25, 1.35,
            "पहला, एक गहरी सांस लें और मन में बोलें, ॐ नमः शिवाय।"
        ),
        (
            "step2_ritual", 0.25, 0.95,
            "दूसरा, महादेव को जल अर्पित कर आज का सारा तनाव छोड़ दें।"
        ),
        (
            "step3_shankh", 0.25, 1.35,
            "तीसरा, दीपक और पावन शंखनाद से सकारात्मक दिन शुरू करें।"
        ),
        (
            "soft_bridge", 0.30, 0.70,
            "घर से दूर हों या व्यस्त सुबह, रोज़ की यह शांत पूजा पवित्र मंदिर ऐप पर भी निशुल्क और बिना विज्ञापन के करें। हर हर महादेव।"
        ),
    ],
    "tuesday": [
        (
            "hook", 0.30, 0.45,
            "मंगलवार को मन में डर या आलस्य लगे? तो सुबह बस तीन हनुमान नियम अपनाएँ।"
        ),
        (
            "step1_breathe", 0.25, 1.35,
            "पहला, एक गहरी सांस लें और दृढ़ मन से बोलें, जय बजरंगबली।"
        ),
        (
            "step2_ritual", 0.25, 0.95,
            "दूसरा, ताज़े पुष्प और घी का दीप जलाकर अपने हर डर को त्याग दें।"
        ),
        (
            "step3_shankh", 0.25, 1.35,
            "तीसरा, आरती और शंखनाद के साथ अटूट आत्मविश्वास से दिन शुरू करें।"
        ),
        (
            "soft_bridge", 0.30, 0.70,
            "व्यस्त सुबह या सफ़र में, बिना विज्ञापन के रोज़ हनुमान पूजा और चालीसा के लिए प्ले स्टोर पर सर्च करें पवित्र मंदिर। जय बजरंगबली।"
        ),
    ],
    "wednesday": [
        (
            "hook", 0.30, 0.45,
            "बुधवार को हर काम में स्पष्टता और सफलता चाहते हैं? तो सुबह ये तीन गणेश नियम अपनाएँ।"
        ),
        (
            "step1_breathe", 0.25, 1.35,
            "पहला, एक गहरी सांस लें और शांत मन से बोलें, ॐ गं गणपतये नमः।"
        ),
        (
            "step2_ritual", 0.25, 1.05,
            "दूसरा, कल के सूखे फूल और पुरानी उलझनें हटाकर ताज़े पुष्प अर्पित करें।"
        ),
        (
            "step3_shankh", 0.25, 1.35,
            "तीसरा, दीपक, मोदक भोग और पावन शंखनाद से मंगल आरंभ करें।"
        ),
        (
            "soft_bridge", 0.30, 0.70,
            "घर से दूर हों या सफ़र में, प्रातः मंदिर शुद्धि से आरती तक बिना विज्ञापन के रोज़ पूजा करें पवित्र मंदिर ऐप पर। गणपति बप्पा मोरया।"
        ),
    ],
    "thursday": [
        (
            "hook", 0.30, 0.45,
            "क्या दिन भर मन में विचार और तनाव घूमते रहते हैं? तो गुरुवार सुबह ये तीन नियम अपनाएँ।"
        ),
        (
            "step1_breathe", 0.25, 1.35,
            "पहला, एक गहरी सांस लें और प्रेम से बोलें, राधे राधे।"
        ),
        (
            "step2_ritual", 0.25, 0.95,
            "दूसरा, गुलाब पुष्प और धूप अर्पित कर हृदय में प्रेम और आभार जगाएँ।"
        ),
        (
            "step3_shankh", 0.25, 1.40,
            "तीसरा, पावन शंखनाद और मधुर बांसुरी से मन को तुरंत शांत करें।"
        ),
        (
            "soft_bridge", 0.30, 0.70,
            "रोज़ सुबह दो मिनट की यह शांत राधा-कृष्ण पूजा और मधुर भजन, बिना विज्ञापन के पवित्र मंदिर ऐप पर निशुल्क करें। राधे राधे।"
        ),
    ],
    "friday": [
        (
            "hook", 0.30, 0.45,
            "घर में सुख-शांति और सकारात्मक ऊर्जा चाहते हैं? तो शुक्रवार सुबह ये तीन छोटे नियम अपनाएँ।"
        ),
        (
            "step1_breathe", 0.25, 1.35,
            "पहला, एक शांत सांस लें और श्रद्धा से बोलें, जय माता दी।"
        ),
        (
            "step2_ritual", 0.25, 0.95,
            "दूसरा, घर के बड़ों और माता-पिता का आशीर्वाद लें और घी का दीपक जलाएँ।"
        ),
        (
            "step3_shankh", 0.25, 1.35,
            "तीसरा, महा-आरती और पावन शंखनाद से पूरे घर में शुभ ऊर्जा फैलाएँ।"
        ),
        (
            "soft_bridge", 0.30, 0.70,
            "अपने और माता-पिता के फ़ोन में बिना किसी विज्ञापन के शांत पूजा के लिए, प्ले स्टोर पर सर्च करें पवित्र मंदिर। जय माता दी।"
        ),
    ],
    "saturday": [
        (
            "hook", 0.30, 0.45,
            "क्या शाम होते-होते मन थका और भारी लगता है? तो शनिवार संध्या ये तीन नियम अपनाएँ।"
        ),
        (
            "step1_breathe", 0.25, 1.35,
            "पहला, दो मिनट रुककर गहरी सांस लें और मन में बोलें, जय शनिदेव।"
        ),
        (
            "step2_ritual", 0.25, 0.95,
            "दूसरा, संध्या दीप और लोबान धूप जलाकर दिन भर की थकान छोड़ दें।"
        ),
        (
            "step3_shankh", 0.25, 1.35,
            "तीसरा, नीले पुष्प, आरती और शंखनाद के साथ शांत रात्रि का स्वागत करें।"
        ),
        (
            "soft_bridge", 0.30, 0.70,
            "घर पर हों या सफ़र में, बिना विज्ञापन के रोज़ संध्या दीपदान और आरती के लिए प्ले स्टोर पर सर्च करें पवित्र मंदिर। जय शनिदेव।"
        ),
    ],
}


def measure_trimmed_duration(mp3_path: Path) -> float:
    with tempfile.TemporaryDirectory(prefix="vo_meas_") as tmp:
        wav_out = Path(tmp) / "trim.wav"
        trim_filter = (
            "aresample=44100,"
            "silenceremove=start_periods=1:start_duration=0.02:start_threshold=-38dB:"
            "stop_periods=-1:stop_duration=0.28:stop_threshold=-38dB,"
            "areverse,silenceremove=start_periods=1:start_duration=0.02:start_threshold=-38dB,areverse"
        )
        subprocess.run(
            [
                "/opt/homebrew/bin/ffmpeg", "-y", "-loglevel", "error",
                "-i", str(mp3_path), "-af", trim_filter,
                "-ar", "44100", "-ac", "1", str(wav_out),
            ],
            check=True,
        )
        out = subprocess.check_output(
            [
                "/opt/homebrew/bin/ffprobe", "-v", "error",
                "-show_entries", "format=duration",
                "-of", "default=noprint_wrappers=1:nokey=1",
                str(wav_out),
            ],
            text=True,
        ).strip()
        return float(out)


async def synth_day(day_key: str, voice_alias: str):
    voice_name, pitch, rate = VOICES[voice_alias]
    day_dir = VO_DIR / day_key
    day_dir.mkdir(parents=True, exist_ok=True)
    beats = VALUE_SCRIPTS[day_key]

    timeline_beats = []
    cursor = 0.0
    for idx, (beat_id, pad_before, pad_after, text) in enumerate(beats, start=1):
        out_mp3 = day_dir / f"beat_{idx}_{beat_id}.mp3"
        comm = edge_tts.Communicate(text=text, voice=voice_name, pitch=pitch, rate=rate)
        await comm.save(str(out_mp3))
        speech_dur = measure_trimmed_duration(out_mp3)

        beat_start = round(cursor, 3)
        vo_start = round(cursor + pad_before, 3)
        vo_end = round(vo_start + speech_dur, 3)
        beat_end = round(vo_end + pad_after, 3)
        cursor = beat_end

        timeline_beats.append({
            "index": idx,
            "id": beat_id,
            "file": out_mp3.name,
            "text": text,
            "beat_start": beat_start,
            "vo_start": vo_start,
            "speech_dur": round(speech_dur, 3),
            "vo_end": vo_end,
            "beat_end": beat_end,
        })
        print(
            f"  [VO {day_key} #{idx} {beat_id}] beat={beat_start:.2f}..{beat_end:.2f}s "
            f"(speech={speech_dur:.2f}s)"
        )

    total_dur = round(cursor, 2)
    meta = {
        "day": day_key,
        "voice": voice_name,
        "pitch": pitch,
        "rate": rate,
        "total_duration": total_dur,
        "beats": timeline_beats,
    }
    manifest_path = day_dir / "timeline.json"
    manifest_path.write_text(json.dumps(meta, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"[VALUE VO OK] {day_key}: total_duration = {total_dur:.2f}s ({voice_name})")


async def main():
    day_arg = sys.argv[1].lower() if len(sys.argv) > 1 else "tue-sat"
    voice_arg = sys.argv[2].lower() if len(sys.argv) > 2 else "swara"
    if voice_arg not in VOICES:
        raise SystemExit(f"Unknown voice '{voice_arg}'. Use: {list(VOICES.keys())}")

    if day_arg == "all":
        days = list(VALUE_SCRIPTS.keys())
    elif day_arg == "tue-sat":
        days = ["tuesday", "wednesday", "thursday", "friday", "saturday"]
    elif day_arg in VALUE_SCRIPTS:
        days = [day_arg]
    else:
        raise SystemExit(f"Unknown day '{day_arg}'. Use monday..saturday, tue-sat, or all.")

    for d in days:
        await synth_day(d, voice_arg)


if __name__ == "__main__":
    asyncio.run(main())
