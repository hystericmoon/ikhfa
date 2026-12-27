# Ikhfa Audio Superpack (Google Colab v2)

Generate offline word-by-word timing files (`version: 2`) for **all 15 curated reciters** (9 EveryAyah + 6 MP3Quran Haramain Imams):
- Exact 1-to-1 alignment to Ikhfa's `quran_ayat.json` (6,236 ayahs, 77,433 words)
- Madd-safe `endMs` acoustic refinement so sustained vowels are not clipped
- True breath-pause detection (`pauses`) for long-ayah phrase looping
- Automatic in-memory ayah slicing for the 6 MP3Quran full-surah streams (no need to host split MP3s!)

## 4-Step Guide

1. **Open the notebook in Google Colab**
   Upload [`ikhfa_audio_superpack.ipynb`](ikhfa_audio_superpack.ipynb) to [colab.research.google.com](https://colab.research.google.com) and switch runtime to **GPU (T4)**: `Runtime -> Change runtime type -> T4 GPU`.
2. **Pick your reciters**
   Edit `RECITERS_TO_RUN` in the Configuration cell. The default runs the 14 reciters not yet bundled (`alafasy` is already bundled as v1; add `"alafasy"` if you want to upgrade it to v2 with waveform breath pauses too).
3. **Provide `quran_ayat.json` and run all cells**
   Upload `app/src/main/assets/quran_ayat.json` when prompted (or point to it in Google Drive). Per-surah checkpoints save automatically so disconnects resume cleanly.
4. **Drop the output into Ikhfa**
   Place each downloaded `ikhfa-word-timings-<reciterId>.json.gz` into:
   ```
   app/src/main/assets/timings/
   ```
   No code changes needed. Ikhfa automatically detects the file and enables word highlighting, tap-to-hear single words, real-voice whisper hints, phrase looping, and the **Word sync** tag in Settings.

## All 15 Curated Reciters

| Group | Source | Reciters |
| :--- | :--- | :--- |
| **Hifz & Classic (4)** | EveryAyah | `alafasy`, `husary`, `husary_muallim`, `minshawi` |
| **Masjidil Haram (5)** | EveryAyah (3) + MP3Quran (2) | `sudais`, `maher_al_muaiqly`, `yasser_al_dosari`, `bandar_baleela`, `badr_al_turki` |
| **Masjid Nabawi (6)** | EveryAyah (2) + MP3Quran (4) | `hudhaify`, `salah_al_budair`, `abdullah_al_buayjaan`, `ahmad_talib_hameed`, `abdullah_al_qarafi`, `muhammad_barhaji` |

## Output Schema (v2)

```json
{
  "version": 2,
  "reciterId": "bandar_baleela",
  "everyAyahFolder": "mp3quran_bandar_baleela",
  "model": "jonatasgrosman/wav2vec2-large-xlsr-53-arabic",
  "generatedAt": "2026-12-27T10:00:00+00:00",
  "ayahCount": 6236,
  "meanConfidence": 0.92,
  "ayahs": {
    "1:1": [[120, 480], [600, 1220], [1380, 2410], [2530, 6060]]
  },
  "pauses": {
    "2:255": [6, 11, 18, 25, 36]
  }
}
```
