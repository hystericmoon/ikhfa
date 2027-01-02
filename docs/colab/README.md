# Ikhfa Google Colab Pipelines

Two toggleable Colab notebooks power Ikhfa's offline packs with **zero new Android dependencies** and **zero server bills**:

1. **[`ikhfa_audio_superpack.ipynb`](ikhfa_audio_superpack.ipynb)** — Word-by-word CTC forced alignment (`version: 2`) for all 20 curated reciters -> `app/src/main/assets/timings/`.
2. **[`ikhfa_10x_factory.ipynb`](ikhfa_10x_factory.ipynb)** — Builds the 5 next-level offline packs -> `app/src/main/assets/packs/`:
   - `acoustic_contours/<reciterId>.json.gz` — Pitch (F0), energy & word durations for Visual Tajweed Mirror.
   - `word_meanings_roots.json.gz` — Word-by-word EN/ID glosses + 3-letter Arabic roots (verify source licence before release!).
   - `mutashabihat_traps.json.gz` — Neural v2 confusable-verse traps & ending swaps (replaces bundled v1 lexical pack).
   - `concept_search.json.gz` — Neural v2 EN/ID/AR feeling & topic search index (replaces bundled v1 IDF pack).
   - `quran_hadith_links.json.gz` — **Pointers only** (`[bookKey, hadithNumber, score]`, zero hadith text) linking ayahs to downloaded Six Books hadiths.
   - `accuracy_lab_report.json` — Local evaluation report to tune `RecitationAligner` thresholds.

## Quick Run (4 steps)

1. Open the notebook in [colab.research.google.com](https://colab.research.google.com) and switch runtime to **T4 GPU**.
2. Upload `app/src/main/assets/quran_ayat.json` (plus `english_rwwad.json`, `indonesian_kemenag.json`, and `timings/ikhfa-word-timings-*.json.gz` for Job 1) to `Drive/ikhfa_inputs/`.
3. Flip the `RUN_JOB_*` flags in Step 1 and run all cells. Checkpoints save to Drive automatically.
4. Copy the verified `.json.gz` files from `Drive/ikhfa_10x_packs/` into `app/src/main/assets/packs/`. Ikhfa picks them up automatically with no code changes.

## All 20 Curated Reciters (Audio Superpack)

| Group | Source | Reciters |
| :--- | :--- | :--- |
| **Hifz & Classic (7)** | EveryAyah (5) + MP3Quran (2) | `alafasy`, `husary`, `husary_muallim`, `minshawi`, `abdullah_al_matrood` *(pending Colab)*, `saad_al_ghamdi` *(pending Colab)*, `raad_al_kurdi` *(pending Colab)* |
| **Masjidil Haram (7)** | EveryAyah (4) + MP3Quran (3) | `sudais`, `maher_al_muaiqly`, `yasser_al_dosari`, `bandar_baleela`, `badr_al_turki`, `abdullah_al_juhany` *(pending Colab)*, `ali_jaber` *(pending Colab)* |
| **Masjid Nabawi (6)** | EveryAyah (2) + MP3Quran (4) | `hudhaify`, `salah_al_budair`, `abdullah_al_buayjaan`, `ahmad_talib_hameed`, `abdullah_al_qarafi`, `muhammad_barhaji` |
