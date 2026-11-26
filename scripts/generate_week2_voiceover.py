#!/usr/bin/env python3
"""
Synthesizes natural, warm, human-quality Hindi neural voiceover clips (Microsoft Neural
hi-IN-SwaraNeural or hi-IN-MadhurNeural via edge-tts) for Week 2 Pavitra Mandir Reels.

Each day has 6 crisp, naturally-paced Hindi phrases aligned word-for-word to the 18.0s
3-Act storyboard so every sentence fits smoothly without awkward speedup:
  1. Act 1  (0.25s - 3.25s): Opening hook
  2. Act 2A (3.40s - 5.85s): Interactive Tap 1 — Bell & Diya
  3. Act 2B (6.00s - 8.30s): Interactive Tap 2 — Pushparpan & Aarti (or Abhishek)
  4. Act 2C (8.45s - 10.35s): Interactive Tap 3 — Sacred Shankh Naad
  5. Act 2D (10.50s - 12.70s): 2-Phone App Proof — 9 Deities, Bhajans & Zero Ads
  6. Act 3  (12.90s - 17.55s): Built-In Google Play Download Ad + Devotional Greeting

Usage:
  /tmp/hindi_tts_venv/bin/python3 scripts/generate_week2_voiceover.py sunday
  /tmp/hindi_tts_venv/bin/python3 scripts/generate_week2_voiceover.py sunday madhur
  /tmp/hindi_tts_venv/bin/python3 scripts/generate_week2_voiceover.py all
"""

import asyncio
import json
import sys
from pathlib import Path
import edge_tts

ROOT = Path("/Users/bhuwanjoshi/work/worship")
VO_DIR = ROOT / "marketing/facebook_reels_week2/voiceover"

VOICES = {
    # Warm, sweet, serene Indian female Hindi voice (slightly lowered pitch, crisp natural cadence)
    "swara": ("hi-IN-SwaraNeural", "-4Hz", "+6%"),
    # Calm, deep, dignified Indian male Hindi voice
    "madhur": ("hi-IN-MadhurNeural", "-3Hz", "+5%"),
}

# (start_sec, max_dur_sec, hindi_text)
SCRIPTS = {
    "sunday": [
        (0.25, 3.00, "अपने फ़ोन में सजाएँ अपना पवित्र मंदिर।"),
        (3.42, 2.42, "एक टच से घंटी बजाएँ और दीप जलाएँ।"),
        (5.98, 2.35, "ताज़े पुष्प चढ़ाएँ और लाइव आरती करें।"),
        (8.48, 1.88, "सुनें पावन शंखनाद की मधुर ध्वनि।"),
        (10.50, 2.22, "नौ देवता और भजन बिल्कुल बिना विज्ञापन के।"),
        (12.92, 4.55, "अभी प्ले स्टोर पर सर्च करें पवित्र मंदिर और फ्री डाउनलोड करें। जय श्री राम।"),
    ],
    "monday": [
        (0.25, 3.00, "अब फ़ोन पर करें भगवान शिव का अभिषेक।"),
        (3.42, 2.42, "एक टच से घंटी बजाएँ और दीप जलाएँ।"),
        (5.98, 2.35, "ताम्र कलश से जल चढ़ाएँ और आरती करें।"),
        (8.48, 1.88, "सुनें पावन शंखनाद की मधुर ध्वनि।"),
        (10.50, 2.22, "नौ देवता और भजन बिल्कुल बिना विज्ञापन के।"),
        (12.92, 4.55, "अभी प्ले स्टोर पर सर्च करें पवित्र मंदिर और फ्री डाउनलोड करें। हर हर महादेव।"),
    ],
    "tuesday": [
        (0.25, 3.00, "पूजा के बीच Ads से हमेशा के लिए मुक्ति।"),
        (3.42, 2.42, "एक टच से घंटी बजाएँ और दीप जलाएँ।"),
        (5.98, 2.35, "पुष्प चढ़ाएँ और हनुमान जी की आरती करें।"),
        (8.48, 1.88, "पावन शंखनाद और हनुमान चालीसा सुनें।"),
        (10.50, 2.22, "नौ देवता और भजन बिल्कुल बिना विज्ञापन के।"),
        (12.92, 4.55, "अभी प्ले स्टोर पर सर्च करें पवित्र मंदिर और फ्री डाउनलोड करें। जय बजरंगबली।"),
    ],
    "wednesday": [
        (0.25, 3.00, "सुबह की शुरुआत करें श्री गणेश पूजा से।"),
        (3.42, 2.42, "एक टच से घंटी बजाएँ और दीप जलाएँ।"),
        (5.98, 2.35, "ताज़े पुष्प मोदक भोग और आरती करें।"),
        (8.48, 1.88, "पावन शंखनाद से करें मंगल आरंभ।"),
        (10.50, 2.22, "नौ देवता और भजन बिल्कुल बिना विज्ञापन के।"),
        (12.92, 4.55, "अभी प्ले स्टोर पर सर्च करें पवित्र मंदिर और फ्री डाउनलोड करें। गणपति बप्पा मोरया।"),
    ],
    "thursday": [
        (0.25, 3.00, "फ़ोन में करें श्री राधा-कृष्ण के लाइव दर्शन।"),
        (3.42, 2.42, "एक टच से घंटी बजाएँ और दीप जलाएँ।"),
        (5.98, 2.35, "गुलाब पुष्प चढ़ाएँ और स्वर्ण आरती करें।"),
        (8.48, 1.88, "पावन शंखनाद से पाएँ अद्भुत शांति।"),
        (10.50, 2.22, "नौ देवता और भजन बिल्कुल बिना विज्ञापन के।"),
        (12.92, 4.55, "अभी प्ले स्टोर पर सर्च करें पवित्र मंदिर और फ्री डाउनलोड करें। राधे राधे।"),
    ],
    "friday": [
        (0.25, 3.00, "माता-पिता के लिए सबसे सुरक्षित पूजा ऐप।"),
        (3.42, 2.42, "बड़े स्पष्ट बटन से घंटी और दीप जलाएँ।"),
        (5.98, 2.35, "कमल पुष्प चढ़ाएँ और माँ की आरती करें।"),
        (8.48, 1.88, "सुनें पावन शंखनाद की मधुर ध्वनि।"),
        (10.50, 2.22, "नौ देवता और भजन बिल्कुल बिना विज्ञापन के।"),
        (12.92, 4.55, "अभी प्ले स्टोर पर सर्च करें पवित्र मंदिर और फ्री डाउनलोड करें। जय माता दी।"),
    ],
    "saturday": [
        (0.25, 3.00, "शनिवार संध्या दीपदान अब अपने फ़ोन पर करें।"),
        (3.42, 2.42, "एक टच से घंटी और पंचमुखी दीप जलाएँ।"),
        (5.98, 2.35, "नीले पुष्प चढ़ाएँ और शनिदेव आरती करें।"),
        (8.48, 1.88, "पावन शंखनाद से पाएँ आत्मिक शांति।"),
        (10.50, 2.22, "नौ देवता और भजन बिल्कुल बिना विज्ञापन के।"),
        (12.92, 4.55, "अभी प्ले स्टोर पर सर्च करें पवित्र मंदिर और फ्री डाउनलोड करें। जय शनिदेव।"),
    ],
}


async def synth_day(day_key: str, voice_alias: str):
    voice_name, pitch, rate = VOICES[voice_alias]
    day_dir = VO_DIR / day_key
    day_dir.mkdir(parents=True, exist_ok=True)
    segments = SCRIPTS[day_key]

    manifest = []
    for idx, (start_sec, max_dur, text) in enumerate(segments, start=1):
        out_mp3 = day_dir / f"seg_{idx}.mp3"
        comm = edge_tts.Communicate(text=text, voice=voice_name, pitch=pitch, rate=rate)
        await comm.save(str(out_mp3))
        manifest.append({
            "index": idx,
            "file": out_mp3.name,
            "start_sec": start_sec,
            "max_dur_sec": max_dur,
            "text": text,
        })
        print(f"  [VO {day_key} #{idx}] {out_mp3.name} ({out_mp3.stat().st_size / 1024:.1f} KB)")

    meta = {"day": day_key, "voice": voice_name, "pitch": pitch, "rate": rate, "segments": manifest}
    (day_dir / "manifest.json").write_text(json.dumps(meta, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"[VO OK] {day_dir / 'manifest.json'} ({voice_name})")


async def main():
    day_arg = sys.argv[1].lower() if len(sys.argv) > 1 else "sunday"
    voice_arg = sys.argv[2].lower() if len(sys.argv) > 2 else "swara"
    if voice_arg not in VOICES:
        raise SystemExit(f"Unknown voice '{voice_arg}'. Use: {list(VOICES.keys())}")

    days = list(SCRIPTS.keys()) if day_arg == "all" else [day_arg]
    for d in days:
        if d not in SCRIPTS:
            raise SystemExit(f"Unknown day '{d}'. Use sunday..saturday or all.")
        await synth_day(d, voice_arg)


if __name__ == "__main__":
    asyncio.run(main())
