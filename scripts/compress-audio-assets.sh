#!/usr/bin/env bash
set -Eeuo pipefail

RAW_DIR="app/src/main/res/raw"
if ! command -v ffmpeg >/dev/null 2>&1; then
  echo "ffmpeg is required to convert the game's PCM audio assets." >&2
  exit 1
fi
if [[ ! -d "$RAW_DIR" ]]; then
  echo "Android raw resource directory not found: $RAW_DIR" >&2
  exit 1
fi

shopt -s nullglob
wav_files=("$RAW_DIR"/*.wav)
if (( ${#wav_files[@]} == 0 )); then
  echo "Audio assets are already optimized (no WAV files found)."
  exit 0
fi

total_before=0
total_after=0
converted=0
for wav in "${wav_files[@]}"; do
  ogg="${wav%.wav}.ogg"
  temp="${ogg}.tmp.ogg"
  before=$(stat -c '%s' "$wav")

  # Quality 4 Vorbis keeps stereo ambience/music while greatly reducing PCM size.
  # Keep the original until ffmpeg has produced a valid replacement.
  ffmpeg -hide_banner -loglevel error -y -i "$wav" \
    -map_metadata -1 -vn -ac 2 -ar 44100 -c:a libvorbis -q:a 4 "$temp"

  if [[ ! -s "$temp" ]]; then
    rm -f "$temp"
    echo "Audio conversion produced an empty file: $wav" >&2
    exit 1
  fi

  mv "$temp" "$ogg"
  after=$(stat -c '%s' "$ogg")
  rm "$wav"

  total_before=$((total_before + before))
  total_after=$((total_after + after))
  converted=$((converted + 1))
  printf '%s: %s -> %s bytes\n' "$(basename "$wav")" "$before" "$after"
done

printf 'Converted %d WAV files: %d -> %d bytes (%.1f%% smaller)\n' \
  "$converted" "$total_before" "$total_after" \
  "$(awk -v b="$total_before" -v a="$total_after" 'BEGIN { if (b > 0) print (1-a/b)*100; else print 0 }')"
