#!/usr/bin/env python3
"""Audit every per-ayah MP3 URL for every configured Quran audio source.

This checks availability and basic MP3 framing only. It cannot judge tajwid,
pronunciation, or whether a valid MP3 contains the correct recitation.
"""
import concurrent.futures
import csv
import os
import re
import sys
import time
import urllib.error
import urllib.request
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SOURCE_FILE = ROOT / "app/src/main/java/com/ibadet/app/QuranAudioSources.kt"
QURAN_XML = ROOT / "app/src/main/assets/quran-data.xml"
OUTPUT = ROOT / "quran-audio-audit.csv"
FALLBACK_OUTPUT = ROOT / "mustafa-alafasy-fallback-audit.csv"
ALAFASY_FOLDER = "Alafasy_128kbps"
BASE = "https://everyayah.com/data"
WORKERS = 12
RANGE_BYTES = 4095

def load_reciters():
    text = SOURCE_FILE.read_text(encoding="utf-8")
    pairs = re.findall(r'QuranReciterOption\("([^"]+)",\s*"([^"]+)"\)', text)
    if not pairs:
        raise RuntimeError("No QuranReciterOption entries found")
    return pairs

def load_surahs():
    root = ET.parse(QURAN_XML).getroot()
    suras = root.find("./suras")
    if suras is None:
        raise RuntimeError("No sura metadata in quran-data.xml")
    items = []
    for node in suras.findall("sura"):
        items.append((int(node.attrib["index"]), int(node.attrib["ayas"]), node.attrib.get("tname", "")))
    if len(items) != 114 or sum(x[1] for x in items) != 6236:
        raise RuntimeError(f"Unexpected Quran metadata: {len(items)} surahs, {sum(x[1] for x in items)} ayahs")
    return items

def looks_like_mp3(data):
    if data.startswith(b"ID3"):
        return True
    return any(data[i] == 0xFF and (data[i + 1] & 0xE0) == 0xE0
               for i in range(max(0, len(data) - 1)))

def check_one(job):
    reciter, folder, surah, ayah, surah_name = job
    filename = f"{surah:03d}{ayah:03d}.mp3"
    url = f"{BASE}/{folder}/{filename}"
    last_error = ""
    for attempt in range(3):
        request = urllib.request.Request(
            url,
            headers={
                "Range": f"bytes=0-{RANGE_BYTES}",
                "User-Agent": "IBADET-Quran-Audio-Audit/1.0",
            },
        )
        try:
            with urllib.request.urlopen(request, timeout=22) as response:
                status = response.status
                content_type = response.headers.get("Content-Type", "")
                data = response.read(RANGE_BYTES + 1)
                if status not in (200, 206):
                    return (reciter, surah, surah_name, ayah, url, "HTTP_ERROR", status, content_type, len(data))
                if not data:
                    return (reciter, surah, surah_name, ayah, url, "EMPTY", status, content_type, 0)
                if "text/html" in content_type.lower() or data.lstrip().lower().startswith((b"<!doctype html", b"<html")):
                    return (reciter, surah, surah_name, ayah, url, "NOT_AUDIO_HTML", status, content_type, len(data))
                if not looks_like_mp3(data):
                    return (reciter, surah, surah_name, ayah, url, "NO_MP3_FRAME_IN_PREFIX", status, content_type, len(data))
                return (reciter, surah, surah_name, ayah, url, "AVAILABLE_MP3_PREFIX", status, content_type, len(data))
        except urllib.error.HTTPError as exc:
            last_error = f"HTTP_{exc.code}"
            if exc.code not in (408, 425, 429, 500, 502, 503, 504):
                break
        except Exception as exc:
            last_error = type(exc).__name__ + ": " + str(exc)[:160]
        if attempt < 2:
            time.sleep(0.5 * (attempt + 1))
    return (reciter, surah, surah_name, ayah, url, "REQUEST_FAILED", "", last_error, 0)

def main():
    reciters = load_reciters()
    surahs = load_surahs()
    jobs = [
        (name, folder, surah, ayah, surah_name)
        for name, folder in reciters
        for surah, ayas, surah_name in surahs
        for ayah in range(1, ayas + 1)
    ]
    totals = {}
    bad = []
    fallback_jobs = []
    fallback_rows = []
    done = 0
    fields = ["reciter", "surah_number", "surah_name", "ayah_number", "url", "result", "http_status", "content_type_or_error", "prefix_bytes"]
    with OUTPUT.open("w", newline="", encoding="utf-8") as handle:
        writer = csv.writer(handle)
        writer.writerow(fields)
        with concurrent.futures.ThreadPoolExecutor(max_workers=WORKERS) as pool:
            for row in pool.map(check_one, jobs):
                writer.writerow(row)
                done += 1
                totals[row[5]] = totals.get(row[5], 0) + 1
                if row[5] != "AVAILABLE_MP3_PREFIX":
                    bad.append(row)
                    if row[0] == "Mustafa Ismail (kısmi kayıt)":
                        fallback_jobs.append((
                            "Mustafa Ismail -> Alafasy",
                            ALAFASY_FOLDER,
                            row[1],
                            row[3],
                            row[2],
                        ))
                if done % 1000 == 0:
                    print(f"Checked {done}/{len(jobs)} audio files", flush=True)
            if fallback_jobs:
                with FALLBACK_OUTPUT.open("w", newline="", encoding="utf-8") as fallback_handle:
                    fallback_writer = csv.writer(fallback_handle)
                    fallback_writer.writerow(fields)
                    for row in pool.map(check_one, fallback_jobs):
                        fallback_writer.writerow(row)
                        fallback_rows.append(row)
    fallback_ok = sum(row[5] == "AVAILABLE_MP3_PREFIX" for row in fallback_rows)
    fallback_failed = len(fallback_rows) - fallback_ok
    print(f"RECITERS={len(reciters)} SURAHS={len(surahs)} AYAH_PER_RECITER={sum(x[1] for x in surahs)} TOTAL_FILES={len(jobs)}")
    print(f"MUSTAFA_MISSING_FILES={len(fallback_jobs)}")
    print(f"MUSTAFA_ALAFASY_FALLBACK_AVAILABLE={fallback_ok}")
    print(f"MUSTAFA_ALAFASY_FALLBACK_FAILED={fallback_failed}")
    for key, value in sorted(totals.items()):
        print(f"{key}={value}")
    print(f"CSV={OUTPUT}")
    summary_path = os.environ.get("GITHUB_STEP_SUMMARY")
    if summary_path:
        with open(summary_path, "a", encoding="utf-8") as summary:
            summary.write("# Quran audio availability audit\n\n")
            summary.write(f"- Reciters/audio folders: **{len(reciters)}**\n- Surahs per source: **114**\n- Ayah files per source: **{sum(x[1] for x in surahs)}**\n- Total URLs checked: **{len(jobs)}**\n\n")
            summary.write("| Result | Count |\n|---|---:|\n")
            for key, value in sorted(totals.items()):
                summary.write(f"| {key} | {value} |\n")
            summary.write(f"\n## Mustafa Ismail -> Alafasy fallback\n\n- Mustafa missing files: **{len(fallback_jobs)}**\n- Alafasy fallback MP3 prefixes available: **{fallback_ok}**\n- Fallback failures: **{fallback_failed}**\n")
            summary.write("\nThis is a URL/MP3-prefix availability check, not a tajwid or correct-recitation assessment. Android instrumentation separately decodes and starts playback samples in every affected surah.\n")
    return 1 if fallback_failed else 0

def audit_mustafa_fallback_only():
    """Check every previously verified missing Mustafa verse against Alafasy."""
    surahs = load_surahs()
    surah_names = {number: name for number, ayas, name in surahs}
    jobs = [
        ("Mustafa Ismail -> Alafasy", ALAFASY_FOLDER, surah, ayah, surah_names[surah])
        for surah, ayas, _ in surahs
        for ayah in (range(1, ayas + 1) if 3 <= surah <= 45 else
                     (55, 56) if surah == 74 else
                     (5,) if surah == 78 else ())
    ]
    if len(jobs) != 4220:
        raise RuntimeError(f"Expected exactly 4,220 missing Mustafa verses, got {len(jobs)}")
    fields = ["reciter", "surah_number", "surah_name", "ayah_number", "url",
              "result", "http_status", "content_type_or_error", "prefix_bytes"]
    totals = {}
    with FALLBACK_OUTPUT.open("w", newline="", encoding="utf-8") as handle:
        writer = csv.writer(handle)
        writer.writerow(fields)
        with concurrent.futures.ThreadPoolExecutor(max_workers=WORKERS) as pool:
            for index, row in enumerate(pool.map(check_one, jobs), 1):
                writer.writerow(row)
                totals[row[5]] = totals.get(row[5], 0) + 1
                if index % 250 == 0:
                    print(f"Checked Alafasy fallback {index}/{len(jobs)}", flush=True)
    available = totals.get("AVAILABLE_MP3_PREFIX", 0)
    failed = len(jobs) - available
    print(f"MUSTAFA_MISSING_FILES={len(jobs)}")
    print(f"MUSTAFA_ALAFASY_FALLBACK_AVAILABLE={available}")
    print(f"MUSTAFA_ALAFASY_FALLBACK_FAILED={failed}")
    print(f"CSV={FALLBACK_OUTPUT}")
    summary_path = os.environ.get("GITHUB_STEP_SUMMARY")
    if summary_path:
        with open(summary_path, "a", encoding="utf-8") as summary:
            summary.write("# Mustafa Ismail -> Alafasy fallback audit\\n\\n")
            summary.write(f"- Mustafa missing verses checked: **{len(jobs)}**\\n")
            summary.write(f"- Alafasy MP3 prefixes available: **{available}**\\n")
            summary.write(f"- Fallback failures: **{failed}**\\n")
            summary.write("\\nThis checks URL availability and MP3 framing, not the correctness of the recitation content. Android instrumentation separately decodes and starts playback samples in all 45 affected surahs.\\n")
    return 1 if failed else 0

if __name__ == "__main__":
    if "--mustafa-fallback-only" in sys.argv:
        sys.exit(audit_mustafa_fallback_only())
    sys.exit(main())
